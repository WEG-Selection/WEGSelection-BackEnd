package com.example.WEG_Selection.aprendiz.service;

import com.example.WEG_Selection.aprendiz.dto.processo.AprendizProcessoDTO;
import com.example.WEG_Selection.aprendiz.model.Aprendiz;
import com.example.WEG_Selection.aprendiz.model.AreaInteresse;
import com.example.WEG_Selection.aprendiz.model.enums.SituacaoProcessoAprendiz;
import com.example.WEG_Selection.aprendiz.repository.AprendizRepository;
import com.example.WEG_Selection.compartilhado.escopo.service.EscopoService;
import com.example.WEG_Selection.conversa.model.Conversa;
import com.example.WEG_Selection.conversa.repository.ConversaRepository;
import com.example.WEG_Selection.curso.model.Curso;
import com.example.WEG_Selection.entrevista.model.Entrevista;
import com.example.WEG_Selection.entrevista.model.enums.StatusEntrevista;
import com.example.WEG_Selection.entrevista.repository.EntrevistaRepository;
import com.example.WEG_Selection.indicacao.model.Indicacao;
import com.example.WEG_Selection.indicacao.model.enums.StatusIndicacao;
import com.example.WEG_Selection.indicacao.repository.IndicacaoRepository;
import com.example.WEG_Selection.oportunidade.model.Oportunidade;
import com.example.WEG_Selection.oportunidade.repository.OportunidadeRepository;
import com.example.WEG_Selection.turma.model.Turma;
import com.example.WEG_Selection.usuario.model.Usuario;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Visão do autor do processo sobre os aprendizes próximos da formatura (RF22, specs/008).
 * Teste de regra puro, com dublês.
 */
class AprendizProcessoServiceTest {

    private AprendizRepository aprendizRepository;
    private IndicacaoRepository indicacaoRepository;
    private EntrevistaRepository entrevistaRepository;
    private OportunidadeRepository oportunidadeRepository;
    private ConversaRepository conversaRepository;
    private EscopoService escopoService;
    private AprendizProcessoService service;
    private final Usuario autor = new Usuario();

    private Curso ds;
    private Curso eletro;

    @BeforeEach
    void setUp() {
        aprendizRepository = mock(AprendizRepository.class);
        indicacaoRepository = mock(IndicacaoRepository.class);
        entrevistaRepository = mock(EntrevistaRepository.class);
        oportunidadeRepository = mock(OportunidadeRepository.class);
        conversaRepository = mock(ConversaRepository.class);
        escopoService = mock(EscopoService.class);
        service = new AprendizProcessoService(aprendizRepository, indicacaoRepository, entrevistaRepository,
                oportunidadeRepository, conversaRepository, escopoService);

        autor.setId(1L);
        ds = new Curso();
        ds.setId(1L);
        ds.setNome("Desenvolvimento de Sistemas");
        eletro = new Curso();
        eletro.setId(2L);
        eletro.setNome("Eletrotécnica");
        when(escopoService.leTodosOsAprendizes(autor)).thenReturn(true);
    }

    private Aprendiz aprendiz(Long id, String nome, Curso curso, int diasParaFormatura, String... areas) {
        Turma turma = new Turma();
        turma.setCodigo("T" + id);
        turma.setCurso(curso);
        Set<AreaInteresse> interesses = new HashSet<>();
        for (String area : areas) {
            AreaInteresse ai = new AreaInteresse();
            ai.setNome(area);
            ai.setAtivo(true);
            interesses.add(ai);
        }
        return Aprendiz.builder().id(id).nomeCompleto(nome).matricula("M" + id).turma(turma)
                .dataFimCurso(LocalDate.now().plusDays(diasParaFormatura)).areasInteresse(interesses).build();
    }

    @Test
    @DisplayName("RF22-A1: ordena pela formatura mais próxima e calcula os dias que faltam")
    void rf22_a1_ordena_pela_formatura_mais_proxima() {
        when(aprendizRepository.findAtivosComFormaturaEntre(any(), any())).thenReturn(List.of(
                aprendiz(1L, "Bruno", ds, 50), aprendiz(2L, "Ana", eletro, 10)));
        when(indicacaoRepository.findByAprendizIdIn(any())).thenReturn(List.of());
        when(conversaRepository.contarCompetenciasPorAprendiz(any())).thenReturn(List.of());

        List<AprendizProcessoDTO> lista = service.listar(autor);

        assertEquals(List.of("Ana", "Bruno"), lista.stream().map(AprendizProcessoDTO::nome).toList());
        assertEquals(10, lista.get(0).diasParaFormatura());
        assertEquals("Eletrotécnica", lista.get(0).curso());
        assertEquals(SituacaoProcessoAprendiz.DISPONIVEL, lista.get(0).situacao());
    }

    @Test
    @DisplayName("RF22-A2/A4: situação, entrevistas pendentes e histórico com a oportunidade")
    void rf22_a2_a4_situacao_e_historico() {
        Aprendiz ana = aprendiz(1L, "Ana", ds, 20);
        when(aprendizRepository.findAtivosComFormaturaEntre(any(), any())).thenReturn(List.of(ana));

        Indicacao emEntrevista = Indicacao.builder().id(10L).oportunidadeId(100L).aprendiz(ana)
                .status(StatusIndicacao.EM_ENTREVISTA).criadaEm(OffsetDateTime.now()).build();
        Indicacao reprovada = Indicacao.builder().id(11L).oportunidadeId(101L).aprendiz(ana)
                .status(StatusIndicacao.REPROVADA).criadaEm(OffsetDateTime.now().minusDays(5)).build();
        when(indicacaoRepository.findByAprendizIdIn(any())).thenReturn(List.of(emEntrevista, reprovada));
        when(entrevistaRepository.findByIndicacaoIdIn(any())).thenReturn(List.of(
                Entrevista.builder().id(20L).indicacao(emEntrevista).status(StatusEntrevista.AGENDADA).build(),
                Entrevista.builder().id(21L).indicacao(reprovada).status(StatusEntrevista.REPROVADO).build()));
        when(oportunidadeRepository.findAllById(any())).thenReturn(List.of(
                Oportunidade.builder().id(100L).titulo("Dev Back-end").area("TI").build(),
                Oportunidade.builder().id(101L).titulo("Dev Front-end").area("TI").build()));
        when(conversaRepository.contarCompetenciasPorAprendiz(any())).thenReturn(List.of());

        AprendizProcessoDTO dto = service.listar(autor).get(0);

        assertEquals(SituacaoProcessoAprendiz.EM_ENTREVISTA, dto.situacao());
        assertEquals(1, dto.entrevistasPendentes());
        assertEquals(2, dto.historico().size());
        assertEquals("Dev Back-end", dto.historico().get(0).oportunidade());
        assertEquals(StatusEntrevista.AGENDADA, dto.historico().get(0).entrevistaStatus());
    }

    @Test
    @DisplayName("RF22-A3: competências com contagem, da mais marcada para a menos marcada")
    void rf22_a3_competencias_com_contagem() {
        when(aprendizRepository.findAtivosComFormaturaEntre(any(), any()))
                .thenReturn(List.of(aprendiz(1L, "Ana", ds, 20, "dados", "back-end")));
        when(indicacaoRepository.findByAprendizIdIn(any())).thenReturn(List.of());
        List<Object[]> linhas = new ArrayList<>();
        linhas.add(new Object[]{1L, "Trabalho em equipe", 2L});
        linhas.add(new Object[]{1L, "Comunicativo", 3L});
        when(conversaRepository.contarCompetenciasPorAprendiz(any())).thenReturn(linhas);

        AprendizProcessoDTO dto = service.listar(autor).get(0);

        assertEquals("Comunicativo", dto.competencias().get(0).nome());
        assertEquals(3L, dto.competencias().get(0).quantidade());
        assertEquals(List.of("back-end", "dados"), dto.areasInteresse());
    }

    @Test
    @DisplayName("RF22-A6: traz a conversa 'Vagas de interesse' mais recente; sem ela, null")
    void rf22_a6_conversa_vagas_de_interesse_mais_recente() {
        Aprendiz ana = aprendiz(1L, "Ana", ds, 20);
        Aprendiz bruno = aprendiz(2L, "Bruno", ds, 30);
        when(aprendizRepository.findAtivosComFormaturaEntre(any(), any())).thenReturn(List.of(ana, bruno));
        when(indicacaoRepository.findByAprendizIdIn(any())).thenReturn(List.of());
        when(conversaRepository.contarCompetenciasPorAprendiz(any())).thenReturn(List.of());
        Conversa recente = Conversa.builder().aprendiz(ana).assunto("Vagas de interesse")
                .conteudo("<p>Gosta de APIs</p>").dataConversa(OffsetDateTime.now()).build();
        Conversa antiga = Conversa.builder().aprendiz(ana).assunto("Vagas Interesse ")
                .conteudo("<p>Antiga</p>").dataConversa(OffsetDateTime.now().minusDays(30)).build();
        when(conversaRepository.buscarPorAssuntos(any(), org.mockito.ArgumentMatchers.eq(AprendizProcessoService.ASSUNTOS_VAGAS_INTERESSE)))
                .thenReturn(List.of(recente, antiga));

        List<AprendizProcessoDTO> lista = service.listar(autor);

        assertEquals("<p>Gosta de APIs</p>", lista.get(0).conversaVagasInteresse().conteudo());
        assertEquals(null, lista.get(1).conversaVagasInteresse());
    }

    @Test
    @DisplayName("RF22-A5: coordenador recebe só os cursos do escopo dele")
    void rf22_a5_coordenador_ve_so_cursos_do_escopo() {
        Usuario coordenador = new Usuario();
        coordenador.setId(2L);
        when(escopoService.leTodosOsAprendizes(coordenador)).thenReturn(false);
        when(escopoService.cursoIdsNoEscopo(coordenador)).thenReturn(Set.of(1L));
        when(aprendizRepository.findAtivosComFormaturaEntre(any(), any())).thenReturn(List.of(
                aprendiz(1L, "Ana", ds, 20), aprendiz(2L, "Bruno", eletro, 20)));
        when(indicacaoRepository.findByAprendizIdIn(any())).thenReturn(List.of());
        when(conversaRepository.contarCompetenciasPorAprendiz(any())).thenReturn(List.of());

        List<AprendizProcessoDTO> lista = service.listar(coordenador);

        assertEquals(1, lista.size());
        assertEquals("Ana", lista.get(0).nome());
    }

    @Test
    @DisplayName("RF22-A1: sem aprendizes no período, devolve lista vazia sem outras consultas")
    void rf22_a1_sem_aprendizes_lista_vazia() {
        when(aprendizRepository.findAtivosComFormaturaEntre(any(), any())).thenReturn(List.of());
        assertTrue(service.listar(autor).isEmpty());
    }
}
