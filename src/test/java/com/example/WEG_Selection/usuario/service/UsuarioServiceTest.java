package com.example.WEG_Selection.usuario.service;

import com.example.WEG_Selection.notificacao.service.NotificacaoService;
import com.example.WEG_Selection.compartilhado.NaoConformidade;
import com.example.WEG_Selection.compartilhado.exception.RegraDeNegocioException;
import com.example.WEG_Selection.unidade.mapper.UnidadeMapper;
import com.example.WEG_Selection.unidade.repository.UnidadeRepository;
import com.example.WEG_Selection.usuario.dto.UsuarioRequestDTO;
import com.example.WEG_Selection.usuario.dto.UsuarioResponseDTO;
import com.example.WEG_Selection.usuario.mapper.UsuarioMapper;
import com.example.WEG_Selection.usuario.model.Usuario;
import com.example.WEG_Selection.usuario.model.enums.Role;
import com.example.WEG_Selection.usuario.repository.UsuarioRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.Optional;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Testa o cadastro de colaboradores (RF02) no que diz respeito à senha: ela deve ser
 * persistida apenas como hash BCrypt, para que qualquer perfil consiga autenticar
 * (spec 000, RF01-A5 e RF02-A2).
 *
 * <p>Teste de regra puro, sem Spring nem banco: usa dublês para os repositórios, o
 * {@link UsuarioMapper} real e um {@link BCryptPasswordEncoder} real (constituição, regra 5).</p>
 */
class UsuarioServiceTest {

    private static final String SENHA = "Senha@123";

    private UsuarioRepository usuarioRepository;
    private UnidadeRepository unidadeRepository;
    private PasswordEncoder passwordEncoder;
    private UsuarioService usuarioService;

    @BeforeEach
    void setUp() {
        usuarioRepository = mock(UsuarioRepository.class);
        unidadeRepository = mock(UnidadeRepository.class);
        passwordEncoder = new BCryptPasswordEncoder();
        usuarioService = new UsuarioService(
                usuarioRepository, unidadeRepository, new UsuarioMapper(new UnidadeMapper()), passwordEncoder,
                mock(NotificacaoService.class));
    }

    private UsuarioRequestDTO request(Role role) {
        return new UsuarioRequestDTO("Maria Souza", "maria.souza@weg.net", SENHA, "12345","31231231212", true, role, null);
    }

    @Test
    void rf01_a5_cadastro_guarda_senha_como_hash_bcrypt() {
        when(usuarioRepository.save(any(Usuario.class))).thenAnswer(invocacao -> invocacao.getArgument(0));

        usuarioService.create(request(Role.COORDENADOR));

        ArgumentCaptor<Usuario> captor = ArgumentCaptor.forClass(Usuario.class);
        verify(usuarioRepository).save(captor.capture());
        Usuario salvo = captor.getValue();

        assertNotEquals(SENHA, salvo.getSenhaHash());
        assertFalse(salvo.getSenhaHash().contains(SENHA));
        assertTrue(passwordEncoder.matches(SENHA, salvo.getSenhaHash()));
    }

    @Test
    void rf02_a2_cadastro_de_cada_perfil_pode_autenticar_com_a_senha() {
        when(usuarioRepository.save(any(Usuario.class))).thenAnswer(invocacao -> invocacao.getArgument(0));

        for (Role role : new Role[]{Role.COORDENADOR, Role.AUTOR_PROCESSO, Role.GESTAO_CTW, Role.ADMINISTRADOR}) {
            UsuarioResponseDTO resposta = usuarioService.create(request(role));
            assertEquals(role, resposta.role());
        }

        ArgumentCaptor<Usuario> captor = ArgumentCaptor.forClass(Usuario.class);
        verify(usuarioRepository, org.mockito.Mockito.atLeastOnce()).save(captor.capture());

        assertTrue(captor.getAllValues().stream()
                .allMatch(u -> passwordEncoder.matches(SENHA, u.getSenhaHash())));
    }

    @Test
    void rf02_a2_cadastro_sem_unidade_nao_falha() {
        when(usuarioRepository.save(any(Usuario.class))).thenAnswer(invocacao -> invocacao.getArgument(0));

        UsuarioResponseDTO resposta = usuarioService.create(request(Role.GESTAO_CTW));

        assertEquals("maria.souza@weg.net", resposta.email());
    }

    private Usuario usuarioAtivo(long id, Role role) {
        Usuario usuario = new Usuario();
        usuario.setId(id);
        usuario.setNome("Usuário Fictício");
        usuario.setEmail("usuario" + id + "@ficticio.test");
        usuario.setRole(role);
        usuario.setAtivo(true);
        return usuario;
    }

    @Test
    @NaoConformidade("NC-17")
    @DisplayName("CT-USU-15 · [NC-17] DELETE /usuarios/{id} do último ADMINISTRADOR ativo é recusado → 422 (RF02-A7)")
    void rf02_a7_nao_exclui_o_ultimo_administrador_ativo() {
        Usuario unicoAdministrador = usuarioAtivo(1L, Role.ADMINISTRADOR);
        when(usuarioRepository.findById(1L)).thenReturn(Optional.of(unicoAdministrador));

        assertThrows(RegraDeNegocioException.class, () -> usuarioService.delete(1L));
        verify(usuarioRepository, never()).delete(any(Usuario.class));
    }

    @Test
    @NaoConformidade("NC-17")
    @DisplayName("CT-USU-16 · [NC-17] DELETE /usuarios/{id} desativa o colaborador em vez de apagá-lo (RF02-A3)")
    void rf02_a3_exclusao_desativa_em_vez_de_apagar() {
        Usuario coordenador = usuarioAtivo(2L, Role.COORDENADOR);
        when(usuarioRepository.findById(2L)).thenReturn(Optional.of(coordenador));

        usuarioService.delete(2L);

        verify(usuarioRepository, never()).delete(any(Usuario.class));
        assertFalse(coordenador.getAtivo(), "o colaborador deve ficar inativo, preservando o histórico");
    }
}
