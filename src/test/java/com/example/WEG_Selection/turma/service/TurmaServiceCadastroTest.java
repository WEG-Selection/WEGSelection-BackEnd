package com.example.WEG_Selection.turma.service;

import com.example.WEG_Selection.compartilhado.escopo.service.EscopoService;
import com.example.WEG_Selection.compartilhado.exception.ConflitoException;
import com.example.WEG_Selection.compartilhado.exception.ForaDoEscopoException;
import com.example.WEG_Selection.compartilhado.exception.RegraDeNegocioException;
import com.example.WEG_Selection.compartilhado.exception.RequisicaoInvalidaException;
import com.example.WEG_Selection.curso.model.Curso;
import com.example.WEG_Selection.curso.repository.CursoRepository;
import com.example.WEG_Selection.turma.dto.TurmaRequestDTO;
import com.example.WEG_Selection.turma.dto.TurmaResumo;
import com.example.WEG_Selection.turma.mapper.TurmaMapper;
import com.example.WEG_Selection.turma.model.Turma;
import com.example.WEG_Selection.turma.model.enums.Status;
import com.example.WEG_Selection.turma.repository.TurmaRepository;
import com.example.WEG_Selection.unidade.model.Unidade;
import com.example.WEG_Selection.unidade.repository.UnidadeRepository;
import com.example.WEG_Selection.usuario.model.Usuario;
import com.example.WEG_Selection.usuario.model.enums.Role;
import com.example.WEG_Selection.usuario.repository.UsuarioRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.time.LocalDate;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Regras do cadastro manual de turma: período válido (RF04-A5), código único, curso e
 * unidade existentes, perfis e situação dos responsáveis (RF04-A6), responsáveis opcionais
 * (RF04-A8) e escopo do coordenador (constituição, regra 2). Sem banco: repositórios e
 * escopo são dublês; o {@link TurmaMapper} é o real.
 */
@DisplayName("Turmas · regras do cadastro manual")
class TurmaServiceCadastroTest {

    private static final Long CURSO_ID = 1L;
    private static final Long UNIDADE_ID = 2L;

    private TurmaRepository turmaRepository;
    private EscopoService escopoService;
    private CursoRepository cursoRepository;
    private UnidadeRepository unidadeRepository;
    private UsuarioRepository usuarioRepository;
    private TurmaService turmaService;

    private Usuario administrador;
    private Usuario coordenadorLogado;

    @BeforeEach
    void setUp() {
        turmaRepository = mock(TurmaRepository.class);
        escopoService = mock(EscopoService.class);
        cursoRepository = mock(CursoRepository.class);
        unidadeRepository = mock(UnidadeRepository.class);
        usuarioRepository = mock(UsuarioRepository.class);

        turmaService = new TurmaService(turmaRepository, new TurmaMapper(), escopoService,
                cursoRepository, unidadeRepository, usuarioRepository);

        administrador = usuario(1L, Role.ADMINISTRADOR, true);
        coordenadorLogado = usuario(3L, Role.COORDENADOR, true);

        when(escopoService.acessoTotal(administrador)).thenReturn(true);
        when(cursoRepository.findById(CURSO_ID)).thenReturn(Optional.of(
                Curso.builder().id(CURSO_ID).nome("Desenvolvimento de Sistemas").build()));
        when(unidadeRepository.findById(UNIDADE_ID)).thenReturn(Optional.of(
                Unidade.builder().id(UNIDADE_ID).nome("Unidade Fictícia").build()));
        when(usuarioRepository.findById(3L)).thenReturn(Optional.of(coordenadorLogado));
        when(turmaRepository.save(any(Turma.class))).thenAnswer(invocacao -> {
            Turma turma = invocacao.getArgument(0);
            turma.setId(7L);
            return turma;
        });
    }

    private static Usuario usuario(Long id, Role perfil, boolean ativo) {
        Usuario usuario = new Usuario();
        usuario.setId(id);
        usuario.setNome("Usuário Fictício " + id);
        usuario.setRole(perfil);
        usuario.setAtivo(ativo);
        return usuario;
    }

    private static TurmaRequestDTO request(String codigo, LocalDate inicio, LocalDate fim,
                                           Long coordenadorId, Long gestorId) {
        return new TurmaRequestDTO(codigo, 2026, CURSO_ID, UNIDADE_ID, inicio, fim,
                null, null, null, coordenadorId, gestorId);
    }

    private static TurmaRequestDTO request(Long coordenadorId, Long gestorId) {
        return request(" MI-80 ", null, null, coordenadorId, gestorId);
    }

    private Turma turmaSalva() {
        ArgumentCaptor<Turma> captor = ArgumentCaptor.forClass(Turma.class);
        verify(turmaRepository).save(captor.capture());
        return captor.getValue();
    }

    @Test
    @DisplayName("CT-TUR-15 · admin cadastra turma PLANEJADA com curso e unidade, sem responsáveis")
    void rf04_a8_admin_cadastra_turma_planejada_sem_responsaveis() {
        // Quando
        TurmaResumo resposta = turmaService.create(administrador, request(null, null));

        // Então
        Turma salva = turmaSalva();
        assertEquals("MI-80", salva.getCodigo());
        assertEquals(CURSO_ID, salva.getCurso().getId());
        assertEquals(UNIDADE_ID, salva.getUnidade().getId());
        assertEquals(Status.PLANEJADA, salva.getStatus());
        assertNull(salva.getCoordenador());
        assertNull(salva.getGestor());
        assertEquals(7L, resposta.id());
        assertEquals("Desenvolvimento de Sistemas", resposta.curso().nome());
    }

    @Test
    @DisplayName("CT-TUR-16 · admin define coordenador e gestor ativos com os perfis certos")
    void rf04_a6_admin_define_coordenador_e_gestor() {
        // Dado
        when(usuarioRepository.findById(4L)).thenReturn(Optional.of(usuario(4L, Role.COORDENADOR, true)));
        when(usuarioRepository.findById(5L)).thenReturn(Optional.of(usuario(5L, Role.GESTAO_CTW, true)));

        // Quando
        TurmaResumo resposta = turmaService.create(administrador, request(4L, 5L));

        // Então
        assertEquals(4L, resposta.coordenador().id());
        assertEquals(5L, resposta.gestor().id());
    }

    @Test
    @DisplayName("CT-TUR-17 · coordenador que não informa coordenadorId vira o coordenador da turma")
    void rf04_a8_coordenador_sem_coordenador_id_assume_a_turma() {
        // Quando
        turmaService.create(coordenadorLogado, request(null, null));

        // Então
        assertEquals(3L, turmaSalva().getCoordenador().getId());
    }

    @Test
    @DisplayName("CT-TUR-18 · coordenador não cadastra turma de outro coordenador → 403")
    void rf04_a8_coordenador_nao_cadastra_turma_de_outro_coordenador() {
        // Quando / Então
        assertThrows(ForaDoEscopoException.class,
                () -> turmaService.create(coordenadorLogado, request(4L, null)));

        verify(usuarioRepository, never()).findById(4L);
        verify(turmaRepository, never()).save(any());
    }

    @Test
    @DisplayName("CT-TUR-19 · data de fim anterior à de início → 400")
    void rf04_a5_data_fim_antes_do_inicio_retorna_400() {
        // Dado
        TurmaRequestDTO invertida = request("MI-80", LocalDate.of(2026, 12, 1), LocalDate.of(2026, 2, 1), null, null);

        // Quando / Então
        assertThrows(RequisicaoInvalidaException.class, () -> turmaService.create(administrador, invertida));

        verify(turmaRepository, never()).save(any());
    }

    @Test
    @DisplayName("CT-TUR-20 · código já usado (sem diferenciar maiúsculas) → 409")
    void rf04_a5_codigo_duplicado_retorna_409() {
        // Dado
        when(turmaRepository.existsByCodigoIgnoreCase("mi-80")).thenReturn(true);

        // Quando / Então
        assertThrows(ConflitoException.class,
                () -> turmaService.create(administrador, request(" mi-80 ", null, null, null, null)));

        verify(turmaRepository, never()).save(any());
    }

    @Test
    @DisplayName("CT-TUR-21 · curso ou unidade inexistente → 400")
    void rf04_a5_curso_ou_unidade_inexistente_retorna_400() {
        // Dado
        when(cursoRepository.findById(CURSO_ID)).thenReturn(Optional.empty());

        // Quando / Então
        assertThrows(RequisicaoInvalidaException.class, () -> turmaService.create(administrador, request(null, null)));

        // Dado
        when(cursoRepository.findById(CURSO_ID)).thenReturn(Optional.of(Curso.builder().id(CURSO_ID).build()));
        when(unidadeRepository.findById(UNIDADE_ID)).thenReturn(Optional.empty());

        // Quando / Então
        assertThrows(RequisicaoInvalidaException.class, () -> turmaService.create(administrador, request(null, null)));
        verify(turmaRepository, never()).save(any());
    }

    @Test
    @DisplayName("CT-TUR-22 · coordenador com perfil errado ou inativo → 422")
    void rf04_a6_coordenador_com_perfil_errado_ou_inativo_retorna_422() {
        // Dado
        when(usuarioRepository.findById(9L)).thenReturn(Optional.of(usuario(9L, Role.AUTOR_PROCESSO, true)));
        when(usuarioRepository.findById(10L)).thenReturn(Optional.of(usuario(10L, Role.COORDENADOR, false)));

        // Quando / Então
        assertThrows(RegraDeNegocioException.class, () -> turmaService.create(administrador, request(9L, null)));
        assertThrows(RegraDeNegocioException.class, () -> turmaService.create(administrador, request(10L, null)));
        verify(turmaRepository, never()).save(any());
    }

    @Test
    @DisplayName("CT-TUR-23 · gestor que não é GESTAO_CTW ativo → 422")
    void rf04_a6_gestor_com_perfil_errado_retorna_422() {
        // Quando / Então
        assertThrows(RegraDeNegocioException.class, () -> turmaService.create(administrador, request(null, 3L)));

        verify(turmaRepository, never()).save(any());
    }

    @Test
    @DisplayName("CT-TUR-24 · responsável inexistente → 400")
    void rf04_a6_responsavel_inexistente_retorna_400() {
        // Dado
        when(usuarioRepository.findById(anyLong())).thenReturn(Optional.empty());

        // Quando / Então
        assertThrows(RequisicaoInvalidaException.class, () -> turmaService.create(administrador, request(99L, null)));

        verify(turmaRepository, never()).save(any());
    }
}
