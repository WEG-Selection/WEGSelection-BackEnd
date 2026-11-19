package com.example.WEG_Selection.turma.service;

import com.example.WEG_Selection.aprendiz.model.Aprendiz;
import com.example.WEG_Selection.compartilhado.escopo.service.EscopoService;
import com.example.WEG_Selection.compartilhado.exception.ForaDoEscopoException;
import com.example.WEG_Selection.compartilhado.exception.RegraDeNegocioException;
import com.example.WEG_Selection.compartilhado.exception.RequisicaoInvalidaException;
import com.example.WEG_Selection.curso.model.Curso;
import com.example.WEG_Selection.curso.repository.CursoRepository;
import com.example.WEG_Selection.turma.dto.TurmaUpdateRequestDTO;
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

import java.time.LocalDate;
import java.util.HashSet;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Regras da edição parcial de turma ({@code PATCH /turmas/{id}}): só os campos
 * informados mudam (N-03), período válido (RF04-A5) e troca de responsáveis com perfil e
 * situação corretos (RF04-A7). Sem banco: repositórios e escopo são dublês.
 */
@DisplayName("Turmas · regras da edição parcial (PATCH)")
class TurmaServiceEdicaoTest {

    private static final LocalDate INICIO = LocalDate.of(2026, 2, 2);
    private static final LocalDate FIM = LocalDate.of(2027, 12, 18);

    private TurmaRepository turmaRepository;
    private EscopoService escopoService;
    private UsuarioRepository usuarioRepository;
    private TurmaService turmaService;
    private Usuario administrador;
    private Usuario coordenadorAtual;
    private Turma turma;

    @BeforeEach
    void setUp() {
        turmaRepository = mock(TurmaRepository.class);
        escopoService = mock(EscopoService.class);
        usuarioRepository = mock(UsuarioRepository.class);
        turmaService = new TurmaService(turmaRepository, new TurmaMapper(), escopoService,
                mock(CursoRepository.class), mock(UnidadeRepository.class), usuarioRepository);

        administrador = usuario(1L, Role.ADMINISTRADOR, true);
        coordenadorAtual = usuario(3L, Role.COORDENADOR, true);
        when(escopoService.acessoTotal(administrador)).thenReturn(true);

        Aprendiz aprendiz = new Aprendiz();
        aprendiz.setId(70L);
        turma = Turma.builder()
                .id(10L)
                .codigo("MI-80")
                .curso(Curso.builder().id(1L).nome("Curso Fictício").build())
                .unidade(Unidade.builder().id(2L).nome("Unidade Fictícia").build())
                .coordenador(coordenadorAtual)
                .dataInicio(INICIO)
                .dataFim(FIM)
                .status(Status.ATIVA)
                .aprendizes(new HashSet<>(Set.of(aprendiz)))
                .build();
        when(turmaRepository.findById(10L)).thenReturn(Optional.of(turma));
        when(turmaRepository.save(any(Turma.class))).thenAnswer(invocacao -> invocacao.getArgument(0));
    }

    private static Usuario usuario(Long id, Role perfil, boolean ativo) {
        Usuario usuario = new Usuario();
        usuario.setId(id);
        usuario.setNome("Usuário Fictício " + id);
        usuario.setRole(perfil);
        usuario.setAtivo(ativo);
        return usuario;
    }

    @Test
    @DisplayName("CT-TUR-20 · PATCH só com status muda o status e preserva código, curso, unidade, datas e aprendizes (N-03)")
    void rf04_a5_patch_parcial_preserva_os_campos_ausentes() {
        // Quando
        turmaService.partialUpdate(administrador, 10L, new TurmaUpdateRequestDTO(null, null, Status.FINALIZADA, null, null));

        // Então
        assertThat(turma.getStatus()).isEqualTo(Status.FINALIZADA);
        assertThat(turma.getCodigo()).isEqualTo("MI-80");
        assertThat(turma.getCurso()).isNotNull();
        assertThat(turma.getUnidade()).isNotNull();
        assertThat(turma.getDataInicio()).isEqualTo(INICIO);
        assertThat(turma.getDataFim()).isEqualTo(FIM);
        assertThat(turma.getCoordenador()).isSameAs(coordenadorAtual);
        assertThat(turma.getAprendizes()).extracting(Aprendiz::getId).containsExactly(70L);
    }

    @Test
    @DisplayName("CT-TUR-21 · data de fim antes do início (contando a data já gravada) → 400, nada gravado (RF04-A5)")
    void rf04_a5_data_fim_antes_do_inicio_retorna_400() {
        assertThatThrownBy(() -> turmaService.partialUpdate(administrador, 10L,
                new TurmaUpdateRequestDTO(null, INICIO.minusDays(1), null, null, null)))
                .isInstanceOf(RequisicaoInvalidaException.class);
        verify(turmaRepository, never()).save(any(Turma.class));
    }

    @Test
    @DisplayName("CT-TUR-22 · troca coordenador e gestor por usuários ativos com o perfil certo (RF04-A7)")
    void rf04_a7_troca_coordenador_e_gestor() {
        Usuario novoCoordenador = usuario(4L, Role.COORDENADOR, true);
        Usuario gestor = usuario(6L, Role.GESTAO_CTW, true);
        when(usuarioRepository.findById(4L)).thenReturn(Optional.of(novoCoordenador));
        when(usuarioRepository.findById(6L)).thenReturn(Optional.of(gestor));

        turmaService.partialUpdate(administrador, 10L, new TurmaUpdateRequestDTO(null, null, null, 4L, 6L));

        assertThat(turma.getCoordenador()).isSameAs(novoCoordenador);
        assertThat(turma.getGestor()).isSameAs(gestor);
    }

    @Test
    @DisplayName("CT-TUR-23 · gestor com perfil errado ou inativo → 422 (RF04-A7)")
    void rf04_a7_responsavel_com_perfil_errado_ou_inativo_retorna_422() {
        when(usuarioRepository.findById(5L)).thenReturn(Optional.of(usuario(5L, Role.COORDENADOR, true)));
        when(usuarioRepository.findById(8L)).thenReturn(Optional.of(usuario(8L, Role.GESTAO_CTW, false)));

        assertThatThrownBy(() -> turmaService.partialUpdate(administrador, 10L,
                new TurmaUpdateRequestDTO(null, null, null, null, 5L)))
                .isInstanceOf(RegraDeNegocioException.class);
        assertThatThrownBy(() -> turmaService.partialUpdate(administrador, 10L,
                new TurmaUpdateRequestDTO(null, null, null, null, 8L)))
                .isInstanceOf(RegraDeNegocioException.class);
    }

    @Test
    @DisplayName("CT-TUR-24 · coordenador sem acesso total não passa a turma para outro coordenador → 403 [CONFIRMAR]")
    void rf04_a7_coordenador_nao_entrega_turma_a_outro() {
        assertThatThrownBy(() -> turmaService.partialUpdate(coordenadorAtual, 10L,
                new TurmaUpdateRequestDTO(null, null, null, 4L, null)))
                .isInstanceOf(ForaDoEscopoException.class);
        assertThat(turma.getCoordenador()).isSameAs(coordenadorAtual);
    }
}
