package com.example.WEG_Selection.notificacao.service;

import com.example.WEG_Selection.usuario.model.Usuario;
import com.example.WEG_Selection.usuario.repository.UsuarioRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * E-mail de apresentação para novos usuários, com login, senha pré-cadastrada e links
 * para a tela de login e para a página de boas-vindas. Dados fictícios no domínio {@code .test}.
 */
@DisplayName("NotificacaoUsuarioService · apresentação do WEG Selection")
class NotificacaoUsuarioServiceTest {

    private UsuarioRepository usuarioRepository;
    private EmailService emailService;
    private NotificacaoUsuarioService servico;

    @BeforeEach
    void prepararServico() {
        usuarioRepository = mock(UsuarioRepository.class);
        emailService = mock(EmailService.class);
        servico = new NotificacaoUsuarioService(usuarioRepository, emailService);
        ReflectionTestUtils.setField(servico, "emailContato", "contato@ficticio.test");
        ReflectionTestUtils.setField(servico, "frontendUrl", "http://frontend.ficticio.test/");
    }

    @Test
    @DisplayName("CT-NOT-40 · envia login, link do login e da página de boas-vindas, sem a senha (N-17)")
    @SuppressWarnings("unchecked")
    void enviaDadosDeAcesso() throws Exception {
        // Dado
        when(usuarioRepository.findById(1L)).thenReturn(Optional.of(
                Usuario.builder().id(1L).nome("Usuária Fictícia").email("usuaria@ficticio.test").build()));

        // Quando
        servico.notificarUsuarioCadastrado(1L);

        // Então
        ArgumentCaptor<Map<String, Object>> variaveis = ArgumentCaptor.forClass(Map.class);
        verify(emailService).enviarEmailHtml(eq(List.of("usuaria@ficticio.test")), eq(List.of()),
                anyString(), eq("apresentacao-weg-selection.html"), variaveis.capture());
        assertThat(variaveis.getValue())
                .containsEntry("nomeDestinatario", "Usuária Fictícia")
                .containsEntry("emailLogin", "usuaria@ficticio.test")
                .doesNotContainKey("senhaInicial")
                .containsEntry("urlLogin", "http://frontend.ficticio.test/login")
                .containsEntry("urlBoasVindas", "http://frontend.ficticio.test/bem-vindo");

        String html = new EmailTemplateService().renderizar("apresentacao-weg-selection.html", variaveis.getValue());
        assertThat(html)
                .doesNotContain("Senha@Ficticia1")
                .doesNotContain("Senha pré-cadastrada")
                .contains("Esqueci minha senha")
                .contains("http://frontend.ficticio.test/login")
                .contains("href=\"http://frontend.ficticio.test/bem-vindo\"")
                .doesNotContain("github.com/WEG-Selection")
                .doesNotContain("{{");
    }
}
