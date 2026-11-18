package com.example.WEG_Selection.compartilhado;

import com.example.WEG_Selection.alocacao.model.Alocacao;
import com.example.WEG_Selection.alocacao.model.enums.StatusAlocacao;
import com.example.WEG_Selection.aprendiz.model.Aprendiz;
import com.example.WEG_Selection.oportunidade.model.Oportunidade;
import com.example.WEG_Selection.oportunidade.model.enums.StatusOportunidade;
import com.example.WEG_Selection.oportunidade.model.enums.TurnoOportunidade;
import com.example.WEG_Selection.aprendiz.model.enums.StatusAprendiz;
import com.example.WEG_Selection.curso.model.Curso;
import com.example.WEG_Selection.indicacao.model.Indicacao;
import com.example.WEG_Selection.indicacao.model.enums.StatusIndicacao;
import com.example.WEG_Selection.turma.model.Turma;
import com.example.WEG_Selection.turma.model.enums.Status;
import com.example.WEG_Selection.turma.model.enums.Turno;
import com.example.WEG_Selection.unidade.model.Unidade;
import com.example.WEG_Selection.usuario.model.Usuario;
import com.example.WEG_Selection.usuario.model.enums.Role;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Fábrica de entidades FICTÍCIAS para os testes de persistência e integração.
 *
 * <p>Nenhum dado real: nomes inventados, e-mails no domínio reservado {@code .test}
 * (RFC 2606) e senhas apenas como texto de hash fictício. Os métodos devolvem entidades
 * ainda não salvas; cada teste decide o que persistir.</p>
 */
public final class MassaDeDadosFicticia {

    private MassaDeDadosFicticia() {
    }

    public static Unidade unidade() {
        return Unidade.builder()
                .nome("Unidade Fictícia Norte")
                .sigla("UFN")
                .ativo(true)
                .build();
    }

    public static Curso curso() {
        return Curso.builder()
                .nome("Técnico Fictício em Mecatrônica")
                .cargaHorariaHoras(1600)
                .ativo(true)
                .build();
    }

    public static Usuario usuario(String apelido, Role perfil, Unidade unidade) {
        return Usuario.builder()
                .nome("Usuário " + apelido)
                .email(apelido.toLowerCase() + "@ficticio.test")
                .matricula("FIC-" + apelido.toUpperCase())
                .senhaHash("hash-ficticio-nao-usado")
                .role(perfil)
                .unidade(unidade)
                .ativo(true)
                .build();
    }

    public static Turma turma(String codigo, Curso curso, Unidade unidade, Usuario coordenador) {
        return Turma.builder()
                .codigo(codigo)
                .ano(2026)
                .curso(curso)
                .unidade(unidade)
                .coordenador(coordenador)
                .dataInicio(LocalDate.now().minusMonths(10))
                .dataFim(LocalDate.now().plusDays(30))
                .status(Status.ATIVA)
                .turno(Turno.PRIMEIRO_TURNO)
                .build();
    }

    /**
     * Aprendiz ativo, com conclusão do curso dentro da janela de 120 dias exigida para
     * indicação (regra de elegibilidade do {@code IndicacaoService}).
     */
    public static Aprendiz aprendizElegivel(String matricula, Turma turma) {
        return Aprendiz.builder()
                .nomeCompleto("Aprendiz Fictício " + matricula)
                .matricula(matricula)
                .turma(turma)
                .mediaGlobal(new BigDecimal("8.50"))
                .frequenciaPercentual(new BigDecimal("95.00"))
                .status(StatusAprendiz.ATIVO)
                .dataInicioCurso(LocalDate.now().minusMonths(10))
                .dataFimCurso(LocalDate.now().plusDays(30))
                .build();
    }

    public static Oportunidade oportunidadeAberta() {
        return Oportunidade.builder()
                .titulo("Vaga Fictícia de Manutenção")
                .quantidadeVagas(1)
                .area("Manutenção")
                .localTrabalho("Parque Fabril Fictício")
                .turno(TurnoOportunidade.PRIMEIRO_TURNO)
                .statusOportunidade(StatusOportunidade.ABERTA)
                .dataRecebimento(LocalDate.now())
                .prazoIndicacao(LocalDate.now().plusDays(15))
                .build();
    }

    public static Alocacao alocacao(Indicacao indicacao) {
        return Alocacao.builder()
                .indicacao(indicacao)
                .areaDestino("Manutenção Elétrica")
                .dataAlocacao(LocalDate.now().plusDays(10))
                .status(StatusAlocacao.ATIVA)
                .build();
    }

    public static Indicacao indicacao(Long oportunidadeId, Aprendiz aprendiz, Usuario coordenador,
                                      StatusIndicacao status) {
        return Indicacao.builder()
                .oportunidadeId(oportunidadeId)
                .aprendiz(aprendiz)
                .coordenador(coordenador)
                .status(status)
                .rankingScore(aprendiz.getMediaGlobal())
                .build();
    }
}
