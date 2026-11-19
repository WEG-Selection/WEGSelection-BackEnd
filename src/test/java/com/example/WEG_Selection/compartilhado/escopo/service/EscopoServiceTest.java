package com.example.WEG_Selection.compartilhado.escopo.service;

import com.example.WEG_Selection.aprendiz.model.Aprendiz;
import com.example.WEG_Selection.aprendiz.repository.AprendizRepository;
import com.example.WEG_Selection.compartilhado.exception.ForaDoEscopoException;
import com.example.WEG_Selection.compartilhado.exception.RecursoNaoEncontradoException;
import com.example.WEG_Selection.turma.model.Turma;
import com.example.WEG_Selection.turma.repository.TurmaRepository;
import com.example.WEG_Selection.usuario.model.Usuario;
import com.example.WEG_Selection.usuario.model.enums.Role;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Testa a regra única de escopo (constituição, regra 2): o acesso ao aprendiz
 * depende de o usuário coordenar a turma dele; fora do escopo a resposta é
 * {@code 403} e o recurso inexistente é {@code 404}.
 *
 * <p>Teste de regra puro, sem Spring nem banco: dublês dos repositórios
 * (constituição, regra 5).</p>
 */
class EscopoServiceTest {

    private static final Long APRENDIZ_ID = 7L;

    private AprendizRepository aprendizRepository;
    private TurmaRepository turmaRepository;
    private EscopoService escopoService;

    private Usuario coordenador;
    private Usuario gestor;

    @BeforeEach
    void setUp() {
        aprendizRepository = mock(AprendizRepository.class);
        turmaRepository = mock(TurmaRepository.class);
        escopoService = new EscopoService(aprendizRepository, turmaRepository);

        coordenador = new Usuario();
        coordenador.setId(3L);
        coordenador.setNome("Maria Souza");
        coordenador.setRole(Role.COORDENADOR);

        gestor = new Usuario();
        gestor.setId(4L);
        gestor.setNome("Gestor CTW");
        gestor.setRole(Role.GESTAO_CTW);
    }

    private Usuario outroCoordenador() {
        Usuario outro = new Usuario();
        outro.setId(9L);
        outro.setNome("João Souza");
        outro.setRole(Role.COORDENADOR);
        return outro;
    }

    private Aprendiz aprendizCoordenadoPor(Usuario coordenadorDaTurma) {
        Turma turma = Turma.builder().id(100L).codigo("MI80").ano(2026).build();
        turma.setCoordenador(coordenadorDaTurma);

        return Aprendiz.builder().id(APRENDIZ_ID).nomeCompleto("Fulano de Teste").turma(turma).build();
    }

    @Test
    void rf05_a4_coordenador_da_turma_acessa_o_aprendiz() {
        when(aprendizRepository.findComTurmaECoordenador(APRENDIZ_ID))
                .thenReturn(Optional.of(aprendizCoordenadoPor(coordenador)));

        Aprendiz aprendiz = assertDoesNotThrow(
                () -> escopoService.exigirAprendizNoEscopo(coordenador, APRENDIZ_ID));

        assertEquals(APRENDIZ_ID, aprendiz.getId());
    }

    @Test
    void rf05_a4_fora_do_escopo_retorna_403() {
        when(aprendizRepository.findComTurmaECoordenador(APRENDIZ_ID))
                .thenReturn(Optional.of(aprendizCoordenadoPor(outroCoordenador())));

        assertThrows(ForaDoEscopoException.class,
                () -> escopoService.exigirAprendizNoEscopo(coordenador, APRENDIZ_ID));
    }

    @Test
    void rf21_a4_gestor_ctw_acessa_aprendiz_de_turma_gerida() {
        Turma turma = Turma.builder().id(100L).codigo("MI80").ano(2026)
                .coordenador(outroCoordenador()).gestor(gestor).build();
        Aprendiz aprendiz = Aprendiz.builder().id(APRENDIZ_ID).nomeCompleto("Aprendiz fictício")
                .turma(turma).build();
        when(aprendizRepository.findComTurmaECoordenador(APRENDIZ_ID)).thenReturn(Optional.of(aprendiz));

        Aprendiz resultado = escopoService.exigirAprendizNoEscopo(gestor, APRENDIZ_ID);

        assertEquals(APRENDIZ_ID, resultado.getId());
    }

    @Test
    void rf21_a4_gestor_ctw_nao_acessa_aprendiz_de_turma_de_outro_gestor() {
        Usuario outroGestor = new Usuario();
        outroGestor.setId(11L);
        outroGestor.setRole(Role.GESTAO_CTW);
        Turma turma = Turma.builder().id(100L).codigo("MI80").ano(2026)
                .gestor(outroGestor).build();
        Aprendiz aprendiz = Aprendiz.builder().id(APRENDIZ_ID).nomeCompleto("Aprendiz fictício")
                .turma(turma).build();
        when(aprendizRepository.findComTurmaECoordenador(APRENDIZ_ID)).thenReturn(Optional.of(aprendiz));

        assertThrows(ForaDoEscopoException.class,
                () -> escopoService.exigirAprendizNoEscopo(gestor, APRENDIZ_ID));
    }

    @Test
    void rf05_a4_administrador_acessa_a_aprendiz_de_outra_turma() {
        Usuario administrador = new Usuario();
        administrador.setId(1L);
        administrador.setRole(Role.ADMINISTRADOR);

        when(aprendizRepository.findComTurmaECoordenador(APRENDIZ_ID))
                .thenReturn(Optional.of(aprendizCoordenadoPor(outroCoordenador())));

        assertDoesNotThrow(() -> escopoService.exigirAprendizNoEscopo(administrador, APRENDIZ_ID));
    }

    @Test
    void rf05_a4_aprendiz_inexistente_retorna_404() {
        when(aprendizRepository.findComTurmaECoordenador(APRENDIZ_ID)).thenReturn(Optional.empty());

        assertThrows(RecursoNaoEncontradoException.class,
                () -> escopoService.exigirAprendizNoEscopo(coordenador, APRENDIZ_ID));
    }

    @Test
    void rf06_a3_turmas_no_escopo_sao_as_coordenadas_pelo_usuario() {
        Turma turma1 = Turma.builder().id(100L).codigo("MI80").ano(2026).build();
        Turma turma2 = Turma.builder().id(200L).codigo("MI81").ano(2026).build();

        when(turmaRepository.findAllByCoordenadorId(3L)).thenReturn(List.of(turma2, turma1));

        List<Long> turmas = escopoService.turmaIdsNoEscopo(coordenador);

        assertEquals(List.of(100L, 200L), turmas);
        verify(turmaRepository).findAllByCoordenadorId(3L);
    }

    @Test
    void rf21_a4_escopo_do_gestor_inclui_suas_turmas_geridas() {
        Turma turmaGerida = Turma.builder().id(300L).codigo("MI82").ano(2026).build();
        when(turmaRepository.findAllByGestorId(gestor.getId())).thenReturn(List.of(turmaGerida));

        assertEquals(List.of(300L), escopoService.turmaIdsNoEscopo(gestor));
        verify(turmaRepository).findAllByGestorId(gestor.getId());
    }

    @Test
    void rf06_a3_administrador_tem_escopo_com_todas_as_turmas() {
        Usuario administrador = new Usuario();
        administrador.setId(1L);
        administrador.setRole(Role.ADMINISTRADOR);

        when(turmaRepository.findAll()).thenReturn(List.of(Turma.builder().id(100L).build()));

        assertEquals(List.of(100L), escopoService.turmaIdsNoEscopo(administrador));
        assertTrue(escopoService.acessoTotal(administrador));
    }
}
