package com.example.WEG_Selection.usuario.service;

import com.example.WEG_Selection.notificacao.service.NotificacaoService;
import com.example.WEG_Selection.compartilhado.exception.RecursoNaoEncontradoException;
import com.example.WEG_Selection.unidade.dto.UnidadeResponseDTO;
import com.example.WEG_Selection.unidade.model.Unidade;
import com.example.WEG_Selection.unidade.repository.UnidadeRepository;
import com.example.WEG_Selection.usuario.dto.UsuarioRequestDTO;
import com.example.WEG_Selection.usuario.dto.UsuarioResponseDTO;
import com.example.WEG_Selection.usuario.dto.UsuarioUpdateRequestDTO;
import com.example.WEG_Selection.usuario.mapper.UsuarioMapper;
import com.example.WEG_Selection.usuario.model.Usuario;
import com.example.WEG_Selection.usuario.model.enums.Role;
import com.example.WEG_Selection.usuario.repository.UsuarioRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Regras de consulta, atualização parcial, atualização completa e vínculo com unidade de
 * {@link UsuarioService} (RF02).
 */
@DisplayName("UsuarioService · consulta e atualização")
class UsuarioServiceRegrasTest {

    private static final UnidadeResponseDTO UNIDADE_INFORMADA = UnidadeResponseDTO.builder().id(9L).build();

    private UsuarioRepository usuarioRepository;
    private UnidadeRepository unidadeRepository;
    private UsuarioMapper usuarioMapper;
    private PasswordEncoder passwordEncoder;
    private UsuarioService usuarioService;
    private Usuario usuario;

    @BeforeEach
    void prepararServico() {
        usuarioRepository = mock(UsuarioRepository.class);
        unidadeRepository = mock(UnidadeRepository.class);
        usuarioMapper = mock(UsuarioMapper.class);
        passwordEncoder = mock(PasswordEncoder.class);
        usuarioService = new UsuarioService(usuarioRepository, unidadeRepository, usuarioMapper, passwordEncoder,
                mock(NotificacaoService.class));

        usuario = new Usuario();
        usuario.setId(1L);
        usuario.setNome("Nome Original");
        usuario.setEmail("original@ficticio.test");
        usuario.setMatricula("FIC-ORIGINAL");
        usuario.setRole(Role.COORDENADOR);
        usuario.setAtivo(true);

        when(usuarioRepository.findById(1L)).thenReturn(Optional.of(usuario));
        when(usuarioRepository.findById(999L)).thenReturn(Optional.empty());
        when(usuarioRepository.save(any(Usuario.class))).thenAnswer(chamada -> chamada.getArgument(0));
        when(usuarioMapper.toResponse(any(Usuario.class))).thenReturn(UsuarioResponseDTO.builder().id(1L).build());
    }

    private static UsuarioUpdateRequestDTO atualizacao(String nome, Role perfil, Boolean ativo,
                                                       UnidadeResponseDTO unidade) {
        return new UsuarioUpdateRequestDTO(nome, null, null, ativo, perfil, null, null, unidade);
    }

    @Test
    @DisplayName("CT-SVC-04 · consulta de usuário inexistente gera RecursoNaoEncontradoException")
    void deveLancarExcecaoQuandoUsuarioNaoExistir() {
        assertThatThrownBy(() -> usuarioService.findById(999L))
                .isInstanceOf(RecursoNaoEncontradoException.class);
    }

    @Test
    @DisplayName("CT-SVC-04 · consulta de permissões de usuário inexistente gera RecursoNaoEncontradoException")
    void deveLancarExcecaoQuandoConsultarPermissoesDeUsuarioInexistente() {
        assertThatThrownBy(() -> usuarioService.findPermissoesByUsuarioId(999L))
                .isInstanceOf(RecursoNaoEncontradoException.class);
    }

    @Test
    @DisplayName("CT-SVC-04 · cadastro com unidade inexistente não grava nada")
    void naoDeveGravarQuandoUnidadeNaoExistirNoCadastro() {
        // Dado
        UsuarioRequestDTO request = new UsuarioRequestDTO(
                "Usuário Fictício", "novo@ficticio.test", "senha-ficticia", "FIC-NOVO",
                "47 90000-0000", true, Role.COORDENADOR, UNIDADE_INFORMADA);
        when(usuarioMapper.toEntity(request)).thenReturn(new Usuario());
        when(unidadeRepository.findById(9L)).thenReturn(Optional.empty());

        // Quando / Então
        assertThatThrownBy(() -> usuarioService.create(request))
                .isInstanceOf(RecursoNaoEncontradoException.class);
        verify(usuarioRepository, never()).save(any(Usuario.class));
    }

    @Test
    @DisplayName("CT-SVC-04 · atualização parcial altera só os campos informados")
    void deveAlterarSomenteCamposInformadosNaAtualizacaoParcial() {
        // Quando
        usuarioService.partialUpdate(1L, atualizacao("Nome Novo", null, null, null));

        // Então
        assertThat(usuario.getNome()).isEqualTo("Nome Novo");
        assertThat(usuario.getEmail()).isEqualTo("original@ficticio.test");
        assertThat(usuario.getRole()).isEqualTo(Role.COORDENADOR);
        assertThat(usuario.getAtivo()).isTrue();
    }

    @Test
    @DisplayName("CT-SVC-04 · atualização parcial vincula a unidade informada")
    void deveVincularUnidadeNaAtualizacaoParcial() {
        Unidade unidade = new Unidade();
        when(unidadeRepository.findById(9L)).thenReturn(Optional.of(unidade));

        usuarioService.partialUpdate(1L, atualizacao(null, null, null, UNIDADE_INFORMADA));

        assertThat(usuario.getUnidade()).isSameAs(unidade);
    }

    @Test
    @DisplayName("CT-SVC-04 · atualização parcial de usuário inexistente não grava nada")
    void naoDeveGravarQuandoAtualizarParcialmenteUsuarioInexistente() {
        UsuarioUpdateRequestDTO dados = atualizacao("Nome Novo", null, null, null);

        assertThatThrownBy(() -> usuarioService.partialUpdate(999L, dados))
                .isInstanceOf(RecursoNaoEncontradoException.class);
        verify(usuarioRepository, never()).save(any(Usuario.class));
    }

    @Test
    @DisplayName("CT-SVC-04 · atualização completa substitui os campos e remove a unidade ausente")
    void deveSubstituirCamposNaAtualizacaoCompleta() {
        // Dado
        usuario.setUnidade(new Unidade());

        // Quando
        usuarioService.fullUpdate(1L, atualizacao("Nome Completo", Role.GESTAO_CTW, false, null));

        // Então
        assertThat(usuario.getNome()).isEqualTo("Nome Completo");
        assertThat(usuario.getRole()).isEqualTo(Role.GESTAO_CTW);
        assertThat(usuario.getAtivo()).isFalse();
        assertThat(usuario.getUnidade()).isNull();
    }

    @Test
    @DisplayName("CT-SVC-04 · exclusão de usuário inexistente gera RecursoNaoEncontradoException")
    void deveLancarExcecaoQuandoExcluirUsuarioInexistente() {
        assertThatThrownBy(() -> usuarioService.delete(999L))
                .isInstanceOf(RecursoNaoEncontradoException.class);
        verify(usuarioRepository, never()).delete(any(Usuario.class));
    }
}
