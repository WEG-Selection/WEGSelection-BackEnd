package com.example.WEG_Selection.auth.service;

import com.example.WEG_Selection.acesso.service.MatrizPermissoes;
import com.example.WEG_Selection.auth.dto.LoginRequest;
import com.example.WEG_Selection.auth.dto.LoginResponse;
import com.example.WEG_Selection.compartilhado.escopo.service.EscopoService;
import com.example.WEG_Selection.compartilhado.exception.CredenciaisInvalidasException;
import com.example.WEG_Selection.compartilhado.exception.MuitasTentativasException;
import com.example.WEG_Selection.usuario.model.Usuario;
import com.example.WEG_Selection.usuario.model.enums.Role;
import com.example.WEG_Selection.usuario.repository.UsuarioRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;
import java.time.Duration;
import java.time.Clock;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.when;

/**
 * Testa a regra de login do {@link AuthService}: sucesso, os três motivos de falha com a mesma
 * mensagem genérica e a garantia de que a senha não vaza na resposta (spec 000, RF01-A1,
 * RF01-A2 e RF01-A5).
 *
 * <p>Teste de regra puro, sem Spring nem banco: usa dublês para o repositório e implementações
 * reais de BCrypt, JWT e matriz de permissões (constituição, regra 5).</p>
 */
class AuthServiceTest {

    private static final String SEGREDO = "segredo-de-teste-com-no-minimo-32-caracteres";
    private static final String EMAIL = "maria.souza@weg.net";
    private static final String SENHA = "Senha@123";

    private UsuarioRepository usuarioRepository;
    private PasswordEncoder passwordEncoder;
    private AuthService authService;
    private LimiteTentativasLogin limite;

    @BeforeEach
    void setUp() {
        usuarioRepository = mock(UsuarioRepository.class);
        passwordEncoder = new BCryptPasswordEncoder();
        JwtService jwtService = new JwtService(SEGREDO, 60);
        EscopoService escopoService = mock(EscopoService.class);
        limite = new LimiteTentativasLogin(3, Duration.ofMinutes(15), Clock.systemUTC());
        authService = new AuthService(
                usuarioRepository, passwordEncoder, jwtService, new MatrizPermissoes(), escopoService, limite);
    }

    private Usuario usuario(String senha, boolean ativo) {
        Usuario usuario = new Usuario();
        usuario.setId(1L);
        usuario.setNome("Maria Souza");
        usuario.setEmail(EMAIL);
        usuario.setMatricula("12345");
        usuario.setSenhaHash(passwordEncoder.encode(senha));
        usuario.setRole(Role.COORDENADOR);
        usuario.setAtivo(ativo);
        return usuario;
    }

    private LoginRequest credenciais(String senha) {
        return new LoginRequest(EMAIL, senha);
    }

    @Test
    void rf01_a1_credenciais_validas_de_usuario_ativo_devolvem_token_perfil_e_permissoes() {
        when(usuarioRepository.findByEmail(EMAIL)).thenReturn(Optional.of(usuario(SENHA, true)));

        LoginResponse resposta = authService.autenticar(credenciais(SENHA));

        assertNotNull(resposta.token());
        assertEquals("Bearer", resposta.tipo());
        assertNotNull(resposta.expiraEm());
        assertEquals(1L, resposta.usuario().id());
        assertEquals("Maria Souza", resposta.usuario().nome());
        assertEquals(Role.COORDENADOR, resposta.usuario().perfil());
        assertTrue(resposta.usuario().permissoes().contains("APRENDIZ_VISUALIZAR"));
    }

    @Test
    void rf01_a2_senha_errada_falha_com_mensagem_generica() {
        when(usuarioRepository.findByEmail(EMAIL)).thenReturn(Optional.of(usuario(SENHA, true)));

        assertThrows(CredenciaisInvalidasException.class, () -> authService.autenticar(credenciais("senha-errada")));
    }

    @Test
    void rf01_a2_email_inexistente_falha_com_mensagem_generica() {
        when(usuarioRepository.findByEmail(EMAIL)).thenReturn(Optional.empty());

        assertThrows(CredenciaisInvalidasException.class, () -> authService.autenticar(credenciais(SENHA)));
    }

    @Test
    void rf01_a2_usuario_inativo_falha_com_mensagem_generica() {
        when(usuarioRepository.findByEmail(EMAIL)).thenReturn(Optional.of(usuario(SENHA, false)));

        assertThrows(CredenciaisInvalidasException.class, () -> authService.autenticar(credenciais(SENHA)));
    }

    @Test
    void rf01_a2_os_tres_motivos_de_falha_tem_a_mesma_mensagem() {
        String mensagemSenhaErrada = mensagemDeFalha(usuario(SENHA, true), "senha-errada");
        String mensagemEmailInexistente = mensagemDeFalha(null, SENHA);
        String mensagemUsuarioInativo = mensagemDeFalha(usuario(SENHA, false), SENHA);

        assertEquals(mensagemSenhaErrada, mensagemEmailInexistente);
        assertEquals(mensagemSenhaErrada, mensagemUsuarioInativo);
    }

    @Test
    void rf01_a5_senha_nunca_aparece_na_resposta() {
        when(usuarioRepository.findByEmail(EMAIL)).thenReturn(Optional.of(usuario(SENHA, true)));

        LoginResponse resposta = authService.autenticar(credenciais(SENHA));

        assertFalse(resposta.toString().contains(SENHA));
        assertFalse(resposta.token().contains(SENHA));
        assertFalse(resposta.usuario().toString().contains(SENHA));
    }

    private String mensagemDeFalha(Usuario usuario, String senha) {
        if (usuario == null) {
            when(usuarioRepository.findByEmail(EMAIL)).thenReturn(Optional.empty());
        } else {
            when(usuarioRepository.findByEmail(EMAIL)).thenReturn(Optional.of(usuario));
        }

        CredenciaisInvalidasException excecao = assertThrows(
                CredenciaisInvalidasException.class, () -> authService.autenticar(credenciais(senha)));
        return excecao.getMessage();
    }

    @Test
    @DisplayName("CT-AUT-30 · e-mail inexistente também passa pelo BCrypt, para não revelar quais e-mails existem (N-12)")
    void emailInexistenteTambemComparaSenhaNoBcrypt() {
        // Dado
        PasswordEncoder espiao = spy(new BCryptPasswordEncoder());
        AuthService servico = new AuthService(usuarioRepository, espiao, new JwtService(SEGREDO, 60),
                new MatrizPermissoes(), mock(EscopoService.class), new LimiteTentativasLogin(5, Duration.ofMinutes(15), Clock.systemUTC()));
        when(usuarioRepository.findByEmail(EMAIL)).thenReturn(Optional.empty());

        // Quando
        assertThrows(CredenciaisInvalidasException.class, () -> servico.autenticar(credenciais(SENHA)));

        // Então
        verify(espiao).matches(eq(SENHA), anyString());
    }

    @Test
    @DisplayName("CT-AUT-31 · após 3 falhas, a 4ª tentativa é barrada com 429 mesmo com a senha certa (NC-19)")
    void bloqueiaDepoisDoLimiteDeFalhas() {
        // Dado
        when(usuarioRepository.findByEmail(EMAIL)).thenReturn(Optional.of(usuario(SENHA, true)));
        for (int i = 0; i < 3; i++) {
            assertThrows(CredenciaisInvalidasException.class, () -> authService.autenticar(credenciais("senha-errada")));
        }

        // Quando / Então
        assertThrows(MuitasTentativasException.class, () -> authService.autenticar(credenciais(SENHA)));
    }

    @Test
    @DisplayName("CT-AUT-32 · login com sucesso zera o contador de falhas (NC-19)")
    void sucessoZeraContador() {
        // Dado
        when(usuarioRepository.findByEmail(EMAIL)).thenReturn(Optional.of(usuario(SENHA, true)));
        assertThrows(CredenciaisInvalidasException.class, () -> authService.autenticar(credenciais("senha-errada")));
        assertThrows(CredenciaisInvalidasException.class, () -> authService.autenticar(credenciais("senha-errada")));
        assertNotNull(authService.autenticar(credenciais(SENHA)));

        // Quando / Então: mais 2 falhas não bloqueiam, porque o contador recomeçou
        assertThrows(CredenciaisInvalidasException.class, () -> authService.autenticar(credenciais("senha-errada")));
        assertThrows(CredenciaisInvalidasException.class, () -> authService.autenticar(credenciais("senha-errada")));
        assertNotNull(authService.autenticar(credenciais(SENHA)));
    }
}
