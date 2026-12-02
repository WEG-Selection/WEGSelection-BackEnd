package com.example.WEG_Selection.aprendiz.service;

import com.example.WEG_Selection.aprendiz.dto.AprendizRequestDTO;
import com.example.WEG_Selection.aprendiz.dto.AprendizResponseDTO;
import com.example.WEG_Selection.aprendiz.mapper.AprendizMapper;
import com.example.WEG_Selection.aprendiz.model.Aprendiz;
import com.example.WEG_Selection.aprendiz.model.AreaInteresse;
import com.example.WEG_Selection.aprendiz.model.enums.StatusAprendiz;
import com.example.WEG_Selection.aprendiz.repository.AprendizRepository;
import com.example.WEG_Selection.aprendiz.repository.AreaInteresseRepository;
import com.example.WEG_Selection.compartilhado.escopo.service.EscopoService;
import com.example.WEG_Selection.compartilhado.exception.ConflitoException;
import com.example.WEG_Selection.compartilhado.exception.ForaDoEscopoException;
import com.example.WEG_Selection.compartilhado.exception.RequisicaoInvalidaException;
import com.example.WEG_Selection.turma.model.Turma;
import com.example.WEG_Selection.turma.model.enums.Status;
import com.example.WEG_Selection.turma.repository.TurmaRepository;
import com.example.WEG_Selection.usuario.model.Usuario;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Regras do cadastro manual de aprendiz (spec 001, RF03): campos mínimos, CPF válido e
 * normalizado, unicidade de CPF e matrícula, turma existente e aberta, escopo do usuário
 * e CPF mascarado na resposta (RF04-A2). Sem banco: repositórios e escopo são dublês.
 */
class AprendizServiceTest {

    private static final Long TURMA_ID = 1L;
    private static final String CPF_VALIDO = "12345678909";
    private static final String CPF_MASCARADO = "•••.•••.•••-••";

    private AprendizRepository aprendizRepository;
    private AreaInteresseRepository areaInteresseRepository;
    private TurmaRepository turmaRepository;
    private EscopoService escopoService;
    private AprendizService aprendizService;

    private Usuario coordenador;

    @BeforeEach
    void setUp() {
        aprendizRepository = mock(AprendizRepository.class);
        areaInteresseRepository = mock(AreaInteresseRepository.class);
        turmaRepository = mock(TurmaRepository.class);
        escopoService = mock(EscopoService.class);

        aprendizService = new AprendizService(
                aprendizRepository,
                areaInteresseRepository,
                turmaRepository,
                new AprendizMapper(),
                mock(ExcelImportService.class),
                escopoService,
                mock(LeitorPlanilhaRemota.class)
        );

        coordenador = new Usuario();
        coordenador.setId(3L);
        coordenador.setNome("Maria Souza");

        when(turmaRepository.findById(TURMA_ID)).thenReturn(Optional.of(turma(Status.ATIVA)));
        when(aprendizRepository.save(any(Aprendiz.class))).thenAnswer(invocacao -> {
            Aprendiz aprendiz = invocacao.getArgument(0);
            if (aprendiz.getId() == null) {
                aprendiz.setId(10L);
            }
            return aprendiz;
        });
    }

    private Turma turma(Status status) {
        return Turma.builder()
                .id(TURMA_ID)
                .codigo("MI-80")
                .status(status)
                .build();
    }

    private AprendizRequestDTO request(String cpf, String matricula, Set<Long> areasInteresseIds) {
        return new AprendizRequestDTO(
                "  Fulano de Teste  ", cpf, null, null, null, null,
                matricula, TURMA_ID, null, null, null, null, null, null, areasInteresseIds);
    }

    private AprendizRequestDTO request(String cpf) {
        return request(cpf, "20260001", null);
    }

    private Aprendiz aprendizSalvo() {
        ArgumentCaptor<Aprendiz> captor = ArgumentCaptor.forClass(Aprendiz.class);
        verify(aprendizRepository).save(captor.capture());
        return captor.getValue();
    }

    @Test
    void rf03_a1_cadastra_com_campos_minimos_ativo_e_nao_indicado() {
        AprendizResponseDTO resposta = aprendizService.create(request(null), coordenador);

        Aprendiz salvo = aprendizSalvo();
        assertEquals("Fulano de Teste", salvo.getNomeCompleto());
        assertEquals("20260001", salvo.getMatricula());
        assertEquals(TURMA_ID, salvo.getTurma().getId());
        assertEquals(StatusAprendiz.ATIVO, salvo.getStatus());
        assertFalse(salvo.getIndicado());
        assertEquals(10L, resposta.id());
        assertEquals(null, resposta.cpf());
    }

    @Test
    void rf03_a2_cpf_com_pontuacao_e_gravado_so_com_digitos() {
        aprendizService.create(request("123.456.789-09"), coordenador);

        assertEquals(CPF_VALIDO, aprendizSalvo().getCpf());
        verify(aprendizRepository).existsByCpf(CPF_VALIDO);
    }

    @Test
    void rf04_a2_resposta_do_cadastro_traz_cpf_mascarado() {
        AprendizResponseDTO resposta = aprendizService.create(request(CPF_VALIDO), coordenador);

        assertEquals(CPF_MASCARADO, resposta.cpf());
    }

    @Test
    void rf03_a2_cpf_invalido_retorna_400_e_nao_grava() {
        for (String cpfInvalido : List.of("12345678900", "111.111.111-11", "123", "abc.def.ghi-jk")) {
            assertThrows(RequisicaoInvalidaException.class,
                    () -> aprendizService.create(request(cpfInvalido), coordenador),
                    "CPF deveria ser recusado: " + cpfInvalido);
        }

        verify(aprendizRepository, never()).save(any());
    }

    @Test
    void rf03_a2_cpf_duplicado_retorna_409_sem_expor_o_cpf() {
        when(aprendizRepository.existsByCpf(CPF_VALIDO)).thenReturn(true);

        ConflitoException erro = assertThrows(ConflitoException.class,
                () -> aprendizService.create(request(CPF_VALIDO), coordenador));

        assertFalse(erro.getMessage().contains(CPF_VALIDO));
        verify(aprendizRepository, never()).save(any());
    }

    @Test
    void rf03_a2_matricula_duplicada_retorna_409() {
        when(aprendizRepository.existsByMatricula("20260001")).thenReturn(true);

        assertThrows(ConflitoException.class,
                () -> aprendizService.create(request(null, " 20260001 ", null), coordenador));

        verify(aprendizRepository, never()).save(any());
    }

    @Test
    void rf03_a3_turma_inexistente_retorna_400() {
        when(turmaRepository.findById(TURMA_ID)).thenReturn(Optional.empty());

        assertThrows(RequisicaoInvalidaException.class,
                () -> aprendizService.create(request(null), coordenador));

        verify(aprendizRepository, never()).save(any());
    }

    @Test
    void rf03_a3_turma_cancelada_ou_finalizada_retorna_409() {
        for (Status fechada : List.of(Status.CANCELADA, Status.FINALIZADA)) {
            when(turmaRepository.findById(TURMA_ID)).thenReturn(Optional.of(turma(fechada)));

            assertThrows(ConflitoException.class,
                    () -> aprendizService.create(request(null), coordenador),
                    "Turma " + fechada + " não deveria aceitar cadastro");
        }

        verify(aprendizRepository, never()).save(any());
    }

    @Test
    void rf03_a3_turma_planejada_aceita_cadastro() {
        when(turmaRepository.findById(TURMA_ID)).thenReturn(Optional.of(turma(Status.PLANEJADA)));

        aprendizService.create(request(null), coordenador);

        verify(aprendizRepository).save(any(Aprendiz.class));
    }

    @Test
    void rf03_a4_turma_fora_do_escopo_retorna_403_e_nao_grava() {
        doThrow(new ForaDoEscopoException())
                .when(escopoService).exigirTurmaNoEscopo(any(), any());

        assertThrows(ForaDoEscopoException.class,
                () -> aprendizService.create(request(null), coordenador));

        verify(aprendizRepository, never()).save(any());
    }

    @Test
    void rf03_a4_escopo_e_conferido_com_o_usuario_logado() {
        aprendizService.create(request(null), coordenador);

        ArgumentCaptor<Turma> turmaCaptor = ArgumentCaptor.forClass(Turma.class);
        verify(escopoService).exigirTurmaNoEscopo(eq(coordenador), turmaCaptor.capture());
        assertEquals(TURMA_ID, turmaCaptor.getValue().getId());
    }

    @Test
    void rf03_a1_area_de_interesse_inexistente_retorna_400() {
        AreaInteresse existente = new AreaInteresse();
        existente.setId(1L);
        when(areaInteresseRepository.findAllById(Set.of(1L, 99L))).thenReturn(List.of(existente));

        assertThrows(RequisicaoInvalidaException.class,
                () -> aprendizService.create(request(null, "20260001", Set.of(1L, 99L)), coordenador));

        verify(aprendizRepository, never()).save(any());
    }

    @Test
    void rf04_a2_atualizacao_sem_cpf_mantem_o_cpf_atual() {
        Aprendiz existente = Aprendiz.builder()
                .id(10L)
                .nomeCompleto("Fulano de Teste")
                .cpf("98765432100")
                .matricula("20260001")
                .turma(turma(Status.ATIVA))
                .build();
        when(aprendizRepository.findById(10L)).thenReturn(Optional.of(existente));

        aprendizService.update(10L, request(null));

        assertEquals("98765432100", aprendizSalvo().getCpf());
    }

    @Test
    void rf03_a2_atualizacao_com_matricula_de_outro_aprendiz_retorna_409() {
        Aprendiz existente = Aprendiz.builder().id(10L).nomeCompleto("Fulano de Teste").build();
        when(aprendizRepository.findById(10L)).thenReturn(Optional.of(existente));
        when(aprendizRepository.existsByMatriculaAndIdNot("20260002", 10L)).thenReturn(true);

        assertThrows(ConflitoException.class,
                () -> aprendizService.update(10L, request(null, "20260002", null)));

        verify(aprendizRepository, never()).save(any());
    }
}
