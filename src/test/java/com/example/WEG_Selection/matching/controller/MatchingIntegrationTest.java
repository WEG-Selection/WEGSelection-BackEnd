package com.example.WEG_Selection.matching.controller;

import com.example.WEG_Selection.alocacao.repository.AlocacaoRepository;
import com.example.WEG_Selection.aprendiz.model.Aprendiz;
import com.example.WEG_Selection.aprendiz.model.NotaMateria;
import com.example.WEG_Selection.aprendiz.model.enums.Materia;
import com.example.WEG_Selection.aprendiz.model.enums.StatusAprendiz;
import com.example.WEG_Selection.aprendiz.repository.AprendizRepository;
import com.example.WEG_Selection.curso.model.Curso;
import com.example.WEG_Selection.curso.repository.CursoRepository;
import com.example.WEG_Selection.disciplina.model.Disciplina;
import com.example.WEG_Selection.disciplina.repository.DisciplinaRepository;
import com.example.WEG_Selection.indicacao.model.enums.StatusIndicacao;
import com.example.WEG_Selection.indicacao.repository.IndicacaoRepository;
import com.example.WEG_Selection.matching.model.enums.PerfilPesos;
import com.example.WEG_Selection.oportunidade.model.Oportunidade;
import com.example.WEG_Selection.oportunidade.model.OportunidadeRequisito;
import com.example.WEG_Selection.oportunidade.model.enums.StatusOportunidade;
import com.example.WEG_Selection.oportunidade.model.enums.TipoRequisito;
import com.example.WEG_Selection.oportunidade.repository.OportunidadeRepository;
import com.example.WEG_Selection.turma.model.Turma;
import com.example.WEG_Selection.turma.repository.TurmaRepository;
import com.example.WEG_Selection.unidade.model.Unidade;
import com.example.WEG_Selection.unidade.repository.UnidadeRepository;
import com.example.WEG_Selection.usuario.model.Usuario;
import com.example.WEG_Selection.usuario.model.enums.Role;
import com.example.WEG_Selection.usuario.repository.UsuarioRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static com.example.WEG_Selection.compartilhado.MassaDeDadosFicticia.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Integração do matching (spec 004) com o H2 do perfil {@code test}: filtros de
 * candidatos, escopo, eliminação, ordenação, simulação de perfil e ranking técnico.
 * Massa de dados 100% fictícia.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@DisplayName("Matching · candidatos da oportunidade e ranking técnico (spec 004)")
class MatchingIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private TransactionTemplate transacao;
    @Autowired private UnidadeRepository unidadeRepository;
    @Autowired private CursoRepository cursoRepository;
    @Autowired private UsuarioRepository usuarioRepository;
    @Autowired private TurmaRepository turmaRepository;
    @Autowired private AprendizRepository aprendizRepository;
    @Autowired private DisciplinaRepository disciplinaRepository;
    @Autowired private OportunidadeRepository oportunidadeRepository;
    @Autowired private IndicacaoRepository indicacaoRepository;
    @Autowired private AlocacaoRepository alocacaoRepository;

    private Usuario coordenador;
    private Usuario outroCoordenador;
    private Turma turma;
    private Turma turmaDeOutro;
    private Disciplina backEnd;

    @BeforeEach
    void prepararMassaFicticia() {
        Unidade unidade = unidadeRepository.save(unidade());
        Curso curso = cursoRepository.save(curso());
        coordenador = usuarioRepository.save(usuario("coord-mat", Role.COORDENADOR, unidade));
        outroCoordenador = usuarioRepository.save(usuario("coord-outro", Role.COORDENADOR, unidade));
        turma = turmaRepository.save(turma("MAT-2026", curso, unidade, coordenador));
        turmaDeOutro = turmaRepository.save(turma("MAT-OUTRA", curso, unidade, outroCoordenador));
        backEnd = disciplinaRepository.save(Disciplina.builder().nome("Programação Back-End").curso(curso).build());
    }

    @AfterEach
    void limparBanco() {
        alocacaoRepository.deleteAllInBatch();
        indicacaoRepository.deleteAllInBatch();
        transacao.executeWithoutResult(s -> oportunidadeRepository.deleteAll());
        transacao.executeWithoutResult(s -> aprendizRepository.deleteAll());
        disciplinaRepository.deleteAllInBatch();
        turmaRepository.deleteAllInBatch();
        usuarioRepository.deleteAllInBatch();
        cursoRepository.deleteAllInBatch();
        unidadeRepository.deleteAllInBatch();
    }

    // ------------------------------------------------------------------ massa

    private Aprendiz aprendiz(String matricula, String nome, Turma daTurma, StatusAprendiz status,
                              String mediaGlobal, String notaBackEnd) {
        Aprendiz a = aprendizElegivel(matricula, daTurma);
        a.setNomeCompleto(nome);
        a.setStatus(status);
        a.setMediaGlobal(mediaGlobal == null ? null : new BigDecimal(mediaGlobal));
        List<NotaMateria> notas = new ArrayList<>();
        if (notaBackEnd != null) {
            notas.add(new NotaMateria(Materia.PROGRAMACAO_BACK_END, new BigDecimal(notaBackEnd)));
        }
        a.setNotas(notas);
        return aprendizRepository.save(a);
    }

    private Oportunidade oportunidadeComBackEndObrigatorio(StatusOportunidade status, Usuario... coordenadores) {
        Oportunidade oportunidade = oportunidadeAberta();
        oportunidade.setStatusOportunidade(status);
        oportunidade.setCoordenadores(new HashSet<>(Arrays.asList(coordenadores)));
        OportunidadeRequisito requisito = OportunidadeRequisito.builder()
                .oportunidade(oportunidade)
                .descricao("Programação Back-End")
                .tipo(TipoRequisito.TECNICO.name())
                .obrigatorio(true)
                .notaMinima(new BigDecimal("7.00"))
                .disciplinas(new HashSet<>(Set.of(backEnd)))
                .build();
        oportunidade.getRequisitos().add(requisito);
        return oportunidadeRepository.save(oportunidade);
    }

    private RequestPostProcessor como(Usuario usuario, String... permissoes) {
        return authentication(new UsernamePasswordAuthenticationToken(usuario, null,
                Arrays.stream(permissoes).map(SimpleGrantedAuthority::new).toList()));
    }

    // ------------------------------------------------------------------ RF12

    @Test
    @DisplayName("CT-MAT-11 · lista só ATIVO, da turma do coordenador e não indicado; ordena e elimina (RF12-A2/A3/A6)")
    void rf12_a2_lista_so_candidatos_elegiveis_no_escopo() throws Exception {
        Oportunidade oportunidade = oportunidadeComBackEndObrigatorio(StatusOportunidade.ABERTA, coordenador);
        aprendiz("MAT-01", "Bia Fictícia", turma, StatusAprendiz.ATIVO, "8.00", "9.00");
        aprendiz("MAT-02", "Ana Fictícia", turma, StatusAprendiz.ATIVO, "8.00", "9.00");
        aprendiz("MAT-03", "Caio Fictício", turma, StatusAprendiz.ATIVO, "9.50", "10.00");
        aprendiz("MAT-04", "Inativo Fictício", turma, StatusAprendiz.INATIVO, "9.90", "10.00");
        aprendiz("MAT-05", "Outra Turma Fictícia", turmaDeOutro, StatusAprendiz.ATIVO, "9.90", "10.00");
        aprendiz("MAT-06", "Abaixo Do Mínimo", turma, StatusAprendiz.ATIVO, "9.00", "5.00");
        Aprendiz indicado = aprendiz("MAT-07", "Já Indicado", turma, StatusAprendiz.ATIVO, "9.90", "10.00");
        indicacaoRepository.save(indicacao(oportunidade.getId(), indicado, coordenador, StatusIndicacao.INDICADA));

        mockMvc.perform(get("/api/v1/oportunidades/{id}/candidatos", oportunidade.getId())
                        .with(como(coordenador, "CANDIDATOS_VISUALIZAR")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.resultado").value("RANQUEADO"))
                .andExpect(jsonPath("$.perfilPesos").value("EQUILIBRADO"))
                .andExpect(jsonPath("$.totalEliminados").value(1))
                .andExpect(jsonPath("$.candidatos[*].nome").value(contains("Caio Fictício", "Ana Fictícia", "Bia Fictícia")))
                .andExpect(jsonPath("$.candidatos[*].posicao").value(contains(1, 2, 3)))
                .andExpect(jsonPath("$.candidatos[*].destaque").value(contains(true, false, false)))
                .andExpect(jsonPath("$.candidatos[0].requisitos[0].status").value("ATENDE"))
                .andExpect(jsonPath("$.candidatos[0].composicao.obrigatorios.maximo").value(30))
                .andExpect(jsonPath("$.candidatos[0].cpf").doesNotExist());
    }

    @Test
    @DisplayName("CT-MAT-12 · oportunidade indisponível → SOMENTE_VISUALIZACAO, sem ranking (RF12-A1)")
    void rf12_a1_oportunidade_indisponivel_so_visualiza() throws Exception {
        Oportunidade finalizada = oportunidadeComBackEndObrigatorio(StatusOportunidade.FINALIZADA, coordenador);
        aprendiz("MAT-10", "Ana Fictícia", turma, StatusAprendiz.ATIVO, "8.00", "9.00");

        mockMvc.perform(get("/api/v1/oportunidades/{id}/candidatos", finalizada.getId())
                        .with(como(coordenador, "CANDIDATOS_VISUALIZAR")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.resultado").value("SOMENTE_VISUALIZACAO"))
                .andExpect(jsonPath("$.candidatos", hasSize(0)));
    }

    @Test
    @DisplayName("CT-MAT-13 · sem candidatos → NENHUMA_INDICACAO com \"Aguardando nova oportunidade\" (RF12-A4)")
    void rf12_a4_sem_candidatos_aguarda_nova_oportunidade() throws Exception {
        Oportunidade oportunidade = oportunidadeComBackEndObrigatorio(StatusOportunidade.ABERTA, coordenador);

        mockMvc.perform(get("/api/v1/oportunidades/{id}/candidatos", oportunidade.getId())
                        .with(como(coordenador, "CANDIDATOS_VISUALIZAR")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.resultado").value("NENHUMA_INDICACAO"))
                .andExpect(jsonPath("$.mensagem").value("Aguardando nova oportunidade"));
    }

    @Test
    @DisplayName("CT-MAT-14 · oportunidade inexistente → 404; coordenador não atribuído → 403 (RF12-A5)")
    void rf12_a5_inexistente_404_e_fora_do_escopo_403() throws Exception {
        Oportunidade deOutro = oportunidadeComBackEndObrigatorio(StatusOportunidade.ABERTA, outroCoordenador);

        mockMvc.perform(get("/api/v1/oportunidades/{id}/candidatos", 987_654L)
                        .with(como(coordenador, "CANDIDATOS_VISUALIZAR")))
                .andExpect(status().isNotFound());
        mockMvc.perform(get("/api/v1/oportunidades/{id}/candidatos", deOutro.getId())
                        .with(como(coordenador, "CANDIDATOS_VISUALIZAR")))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("CT-MAT-15 · sem CANDIDATOS_VISUALIZAR → 403 (constituição regra 3)")
    void rf12_a5_sem_permissao_retorna_403() throws Exception {
        Oportunidade oportunidade = oportunidadeComBackEndObrigatorio(StatusOportunidade.ABERTA, coordenador);

        mockMvc.perform(get("/api/v1/oportunidades/{id}/candidatos", oportunidade.getId())
                        .with(como(coordenador, "APRENDIZ_VISUALIZAR")))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("CT-MAT-16 · perfilPesos simula outro perfil sem salvar e sem criar indicação (RF12-A8/A11)")
    void rf12_a8_simulacao_de_perfil_nao_altera_estado() throws Exception {
        Oportunidade oportunidade = oportunidadeComBackEndObrigatorio(StatusOportunidade.ABERTA, coordenador);
        aprendiz("MAT-20", "Ana Fictícia", turma, StatusAprendiz.ATIVO, "8.00", "9.00");

        mockMvc.perform(get("/api/v1/oportunidades/{id}/candidatos", oportunidade.getId())
                        .param("perfilPesos", "FOCO_DESEMPENHO")
                        .with(como(coordenador, "CANDIDATOS_VISUALIZAR")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.perfilPesos").value("FOCO_DESEMPENHO"))
                .andExpect(jsonPath("$.simulacao").value(true))
                .andExpect(jsonPath("$.candidatos[0].composicao.mediaRelevante.maximo").value(50));

        assertThat(oportunidadeRepository.findById(oportunidade.getId()).orElseThrow().getPerfilPesos())
                .isEqualTo(PerfilPesos.EQUILIBRADO.name());
        assertThat(indicacaoRepository.count()).isZero();
    }

    @Test
    @DisplayName("CT-MAT-17 · frequenciaMin tira quem está abaixo da frequência (RF12-A2)")
    void rf12_a2_filtra_por_frequencia_minima() throws Exception {
        Oportunidade oportunidade = oportunidadeComBackEndObrigatorio(StatusOportunidade.ABERTA, coordenador);
        Aprendiz faltoso = aprendiz("MAT-30", "Faltoso Fictício", turma, StatusAprendiz.ATIVO, "8.00", "9.00");
        faltoso.setFrequenciaPercentual(new BigDecimal("60.00"));
        aprendizRepository.save(faltoso);
        aprendiz("MAT-31", "Presente Fictícia", turma, StatusAprendiz.ATIVO, "8.00", "9.00");

        mockMvc.perform(get("/api/v1/oportunidades/{id}/candidatos", oportunidade.getId())
                        .param("frequenciaMin", "75")
                        .with(como(coordenador, "CANDIDATOS_VISUALIZAR")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.candidatos[*].nome").value(contains("Presente Fictícia")));
    }

    // ------------------------------------------------------------------ RF13

    @Test
    @DisplayName("CT-MAT-18 · ranking da turma: só ATIVO, média decrescente, sem média por último, nome A–Z (RF13-A1)")
    void rf13_a1_ranking_da_turma_por_media_global() throws Exception {
        aprendiz("MAT-40", "Bruno Fictício", turma, StatusAprendiz.ATIVO, "8.00", null);
        aprendiz("MAT-41", "Ana Fictícia", turma, StatusAprendiz.ATIVO, "8.00", null);
        aprendiz("MAT-42", "Sem Média", turma, StatusAprendiz.ATIVO, null, null);
        aprendiz("MAT-43", "Topo Fictício", turma, StatusAprendiz.ATIVO, "9.50", null);
        aprendiz("MAT-44", "Inativo Fictício", turma, StatusAprendiz.INATIVO, "10.00", null);

        mockMvc.perform(get("/api/v1/turmas/{id}/ranking", turma.getId())
                        .with(como(coordenador, "RANKING_VISUALIZAR")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(4))
                .andExpect(jsonPath("$.itens[*].nome")
                        .value(contains("Topo Fictício", "Ana Fictícia", "Bruno Fictício", "Sem Média")))
                .andExpect(jsonPath("$.itens[*].posicao").value(contains(1, 2, 3, 4)));
    }

    @Test
    @DisplayName("CT-MAT-19 · posição do aprendiz na turma (RF13-A2)")
    void rf13_a2_posicao_do_aprendiz_na_turma() throws Exception {
        aprendiz("MAT-50", "Topo Fictício", turma, StatusAprendiz.ATIVO, "9.50", null);
        Aprendiz segundo = aprendiz("MAT-51", "Segundo Fictício", turma, StatusAprendiz.ATIVO, "8.00", null);

        mockMvc.perform(get("/api/v1/aprendizes/{id}/ranking", segundo.getId())
                        .with(como(coordenador, "RANKING_VISUALIZAR")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.posicao").value(2))
                .andExpect(jsonPath("$.totalTurma").value(2))
                .andExpect(jsonPath("$.turma").value("MAT-2026"));
    }

    @Test
    @DisplayName("CT-MAT-20 · ranking de turma de outro coordenador → 403 (RF13-A4)")
    void rf13_a4_turma_fora_do_escopo_retorna_403() throws Exception {
        mockMvc.perform(get("/api/v1/turmas/{id}/ranking", turmaDeOutro.getId())
                        .with(como(coordenador, "RANKING_VISUALIZAR")))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("CT-MAT-21 · perfis de pesos prontos (seção 3)")
    void rf12_a8_lista_perfis_de_pesos() throws Exception {
        mockMvc.perform(get("/api/v1/perfis-pesos").with(como(coordenador)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].codigo").value(contains("EQUILIBRADO", "FOCO_DESEMPENHO")))
                .andExpect(jsonPath("$[0].padrao").value(true));
    }
}
