package com.example.WEG_Selection.matching.service;

import com.example.WEG_Selection.matching.dto.CandidatoRanqueadoDTO;
import com.example.WEG_Selection.matching.model.CandidatoMatching;
import com.example.WEG_Selection.matching.model.RequisitoMatching;
import com.example.WEG_Selection.matching.model.TextoNormalizado;
import com.example.WEG_Selection.matching.model.enums.PerfilPesos;
import com.example.WEG_Selection.matching.model.enums.StatusRequisito;
import com.example.WEG_Selection.oportunidade.model.enums.TipoRequisito;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Regras do cálculo do matching (spec 004, seção 4 e RF12): lógica pura, sem banco nem
 * rede (constituição, "Como trabalhamos", regra 5). Massa de dados fictícia.
 */
@DisplayName("CalculadoraMatching · score, status dos requisitos e ordenação")
class CalculadoraMatchingTest {

    private static final RequisitoMatching BACK_END_OBRIGATORIO = new RequisitoMatching(
            1L, "Programação Back-End", TipoRequisito.TECNICO, true, new BigDecimal("7.0"), List.of("Programação Back-End"));
    private static final RequisitoMatching BANCO_DESEJAVEL = new RequisitoMatching(
            2L, "Banco de dados", TipoRequisito.TECNICO, false, new BigDecimal("7.0"), List.of("Implantação de Banco de Dados"));
    private static final RequisitoMatching TRABALHO_EM_EQUIPE = new RequisitoMatching(
            3L, "Trabalho em equipe", TipoRequisito.COMPORTAMENTAL, false, null, List.of());

    private CalculadoraMatching calculadora;

    @BeforeEach
    void prepararCalculadora() {
        calculadora = new CalculadoraMatching();
    }

    private static CandidatoMatching candidato(long id, String nome, String mediaGlobal, Map<String, String> notas,
                                               Map<Long, Integer> evidencias) {
        Map<String, BigDecimal> notasNormalizadas = new HashMap<>();
        notas.forEach((disciplina, nota) -> notasNormalizadas.put(TextoNormalizado.de(disciplina), new BigDecimal(nota)));
        return new CandidatoMatching(id, nome, "FIC-" + id, "TURMA-FIC",
                mediaGlobal == null ? null : new BigDecimal(mediaGlobal), notasNormalizadas, evidencias, Map.of());
    }

    @Test
    @DisplayName("CT-MAT-01 · perfil EQUILIBRADO soma 40/30/20/10 e arredonda o score ao inteiro (seção 4)")
    void rf12_a7_score_soma_os_quatro_criterios_do_perfil() {
        // Dado: Back-End 9,0 (obrigatório atendido), Banco 8,0 (desejável atendido), média global 8,0
        CandidatoMatching ana = candidato(1, "Ana Fictícia", "8.0",
                Map.of("Programação Back-End", "9.0", "Implantação de Banco de Dados", "8.0"), Map.of());

        // Quando
        var avaliacao = calculadora.avaliar(ana, List.of(BACK_END_OBRIGATORIO, BANCO_DESEJAVEL), PerfilPesos.EQUILIBRADO);

        // Então: 40×0,85 + 30×1 + 20×1 + 10×0,8 = 34 + 30 + 20 + 8 = 92
        assertThat(avaliacao.score()).isEqualTo(92);
        assertThat(avaliacao.composicao().mediaRelevante().pontos()).isEqualByComparingTo("34.0");
        assertThat(avaliacao.composicao().obrigatorios().maximo()).isEqualTo(30);
        assertThat(avaliacao.mediaRelevante()).isEqualByComparingTo("8.50");
        assertThat(avaliacao.requisitos()).extracting(r -> r.status())
                .containsExactly(StatusRequisito.ATENDE, StatusRequisito.ATENDE);
        assertThat(avaliacao.requisitos().get(0).detalhe()).isEqualTo("Programação Back-End 9,0 · mínimo 7,0");
    }

    @Test
    @DisplayName("CT-MAT-02 · FOCO_DESEMPENHO usa os pesos 50/25/10/15 (seção 3)")
    void rf12_a8_perfil_foco_desempenho_muda_os_pesos() {
        CandidatoMatching ana = candidato(1, "Ana Fictícia", "8.0",
                Map.of("Programação Back-End", "9.0", "Implantação de Banco de Dados", "8.0"), Map.of());

        var avaliacao = calculadora.avaliar(ana, List.of(BACK_END_OBRIGATORIO, BANCO_DESEJAVEL), PerfilPesos.FOCO_DESEMPENHO);

        // 50×0,85 + 25 + 10 + 15×0,8 = 42,5 + 25 + 10 + 12 = 89,5 → 90
        assertThat(avaliacao.score()).isEqualTo(90);
        assertThat(avaliacao.composicao().mediaRelevante().maximo()).isEqualTo(50);
    }

    @Test
    @DisplayName("CT-MAT-03 · obrigatório abaixo da nota mínima elimina o aprendiz (RF12-A3)")
    void rf12_a3_obrigatorio_nao_atendido_elimina() {
        CandidatoMatching bruno = candidato(2, "Bruno Fictício", "9.0", Map.of("Programação Back-End", "6.5"), Map.of());

        var ranking = calculadora.ranquear(List.of(bruno), List.of(BACK_END_OBRIGATORIO), PerfilPesos.EQUILIBRADO);

        assertThat(ranking.candidatos()).isEmpty();
        assertThat(ranking.eliminados()).isEqualTo(1);
    }

    @Test
    @DisplayName("CT-MAT-04 · disciplina sem nota não elimina, não pontua e gera alerta SEM_NOTA (RF12-A3)")
    void rf12_a3_sem_nota_nao_elimina_e_gera_alerta() {
        CandidatoMatching carla = candidato(3, "Carla Fictícia", "8.0", Map.of(), Map.of());

        var avaliacao = calculadora.avaliar(carla, List.of(BACK_END_OBRIGATORIO), PerfilPesos.EQUILIBRADO);

        assertThat(avaliacao.eliminado()).isFalse();
        assertThat(avaliacao.requisitos().get(0).status()).isEqualTo(StatusRequisito.SEM_NOTA);
        assertThat(avaliacao.composicao().obrigatorios().pontos()).isEqualByComparingTo("0.0");
        assertThat(avaliacao.alertas()).contains("SEM_NOTA: Programação Back-End", "USOU_MEDIA_GLOBAL");
    }

    @Test
    @DisplayName("CT-MAT-05 · sem nota nas disciplinas da vaga, a média relevante usa a média global (seção 4)")
    void rf12_a7_sem_nota_na_vaga_usa_media_global() {
        CandidatoMatching davi = candidato(4, "Davi Fictício", "7.0", Map.of(), Map.of());

        var avaliacao = calculadora.avaliar(davi, List.of(BANCO_DESEJAVEL), PerfilPesos.EQUILIBRADO);

        assertThat(avaliacao.mediaRelevante()).isEqualByComparingTo("7.00");
        assertThat(avaliacao.composicao().mediaRelevante().pontos()).isEqualByComparingTo("28.0");
    }

    @Test
    @DisplayName("CT-MAT-06 · comportamental sem evidência é SEM_REGISTRO; com evidência, ATENDE (seção 4)")
    void rf12_a3_comportamental_sem_registro_nao_elimina() {
        CandidatoMatching semRegistro = candidato(5, "Eva Fictícia", "8.0", Map.of(), Map.of());
        CandidatoMatching comRegistro = candidato(6, "Fábio Fictício", "8.0", Map.of(), Map.of(3L, 2));

        var semEvidencia = calculadora.avaliar(semRegistro, List.of(TRABALHO_EM_EQUIPE), PerfilPesos.EQUILIBRADO);
        var comEvidencia = calculadora.avaliar(comRegistro, List.of(TRABALHO_EM_EQUIPE), PerfilPesos.EQUILIBRADO);

        assertThat(semEvidencia.requisitos().get(0).status()).isEqualTo(StatusRequisito.SEM_REGISTRO);
        assertThat(semEvidencia.eliminado()).isFalse();
        assertThat(semEvidencia.alertas()).contains("SEM_REGISTRO: Trabalho em equipe");
        assertThat(comEvidencia.requisitos().get(0).status()).isEqualTo(StatusRequisito.ATENDE);
        assertThat(comEvidencia.requisitos().get(0).evidencias()).isEqualTo(2);
        assertThat(comEvidencia.score()).isGreaterThan(semEvidencia.score());
    }

    @Test
    @DisplayName("CT-MAT-07 · vaga sem requisitos de um tipo dá a fatia integral a todos (seção 4)")
    void rf12_a7_sem_requisitos_a_fatia_sai_integral() {
        CandidatoMatching gabi = candidato(7, "Gabi Fictícia", "10.0", Map.of(), Map.of());

        var avaliacao = calculadora.avaliar(gabi, List.of(), PerfilPesos.EQUILIBRADO);

        assertThat(avaliacao.score()).isEqualTo(100);
        assertThat(avaliacao.alertas()).isEmpty();
    }

    @Test
    @DisplayName("CT-MAT-08 · score decrescente; no empate, nome A–Z; posições sequenciais e só o 1º em destaque (RF12-A6)")
    void rf12_a6_empate_desempata_por_nome() {
        CandidatoMatching zeca = candidato(10, "Zeca Fictício", "8.0", Map.of("Programação Back-End", "9.0"), Map.of());
        CandidatoMatching alice = candidato(11, "Álice Fictícia", "8.0", Map.of("Programação Back-End", "9.0"), Map.of());
        CandidatoMatching topo = candidato(12, "Mário Fictício", "10.0", Map.of("Programação Back-End", "10.0"), Map.of());

        var ranking = calculadora.ranquear(List.of(zeca, alice, topo), List.of(BACK_END_OBRIGATORIO), PerfilPesos.EQUILIBRADO);

        assertThat(ranking.candidatos()).extracting(CandidatoRanqueadoDTO::nome)
                .containsExactly("Mário Fictício", "Álice Fictícia", "Zeca Fictício");
        assertThat(ranking.candidatos()).extracting(CandidatoRanqueadoDTO::posicao).containsExactly(1, 2, 3);
        assertThat(ranking.candidatos()).extracting(CandidatoRanqueadoDTO::destaque).containsExactly(true, false, false);
    }

    @Test
    @DisplayName("CT-MAT-09 · mesma entrada, mesma saída (cálculo determinístico, sem IA)")
    void rf12_a11_calculo_e_deterministico() {
        CandidatoMatching ana = candidato(1, "Ana Fictícia", "8.0",
                Map.of("Programação Back-End", "9.0", "Implantação de Banco de Dados", "8.0"), Map.of());
        List<RequisitoMatching> requisitos = List.of(BACK_END_OBRIGATORIO, BANCO_DESEJAVEL, TRABALHO_EM_EQUIPE);

        var primeira = calculadora.ranquear(List.of(ana), requisitos, PerfilPesos.EQUILIBRADO);
        var segunda = calculadora.ranquear(List.of(ana), requisitos, PerfilPesos.EQUILIBRADO);

        assertThat(primeira).isEqualTo(segunda);
    }

    @Test
    @DisplayName("CT-MAT-10 · nome da disciplina liga à nota sem diferenciar acento e maiúsculas")
    void rf12_a7_disciplina_liga_a_nota_pelo_nome_normalizado() {
        CandidatoMatching hugo = candidato(8, "Hugo Fictício", "8.0", Map.of("PROGRAMACAO back-end", "9.0"), Map.of());

        var avaliacao = calculadora.avaliar(hugo, List.of(BACK_END_OBRIGATORIO), PerfilPesos.EQUILIBRADO);

        assertThat(avaliacao.requisitos().get(0).status()).isEqualTo(StatusRequisito.ATENDE);
    }
}
