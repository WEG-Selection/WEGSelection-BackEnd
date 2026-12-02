package com.example.WEG_Selection.auth.event;

import com.example.WEG_Selection.notificacao.service.EmailService;
import com.example.WEG_Selection.usuario.model.Usuario;
import com.example.WEG_Selection.usuario.repository.UsuarioRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Envio do código de recuperação de senha por e-mail (RF03-A2). Sem SMTP real: o
 * {@link EmailService} é um dublê.
 */
class CodigoRecuperacaoSenhaListenerTest {

    private EmailService emailService;
    private UsuarioRepository usuarioRepository;
    private CodigoRecuperacaoSenhaListener listener;

    @BeforeEach
    void setUp() {
        emailService = mock(EmailService.class);
        usuarioRepository = mock(UsuarioRepository.class);
        listener = new CodigoRecuperacaoSenhaListener(emailService, usuarioRepository);
    }

    @Test
    @DisplayName("RF03-A2: o código é enviado ao e-mail da conta com nome, código e validade")
    @SuppressWarnings("unchecked")
    void envia_codigo_para_o_email_da_conta() throws Exception {
        // Dado
        Usuario usuario = new Usuario();
        usuario.setNome("Pessoa Fictícia");
        when(usuarioRepository.findByEmailIgnoreCase("pessoa@exemplo.test")).thenReturn(Optional.of(usuario));

        // Quando
        listener.aoEmitirCodigo(new CodigoRecuperacaoSenhaEvent(" pessoa@exemplo.test ", "482951"));

        // Então
        ArgumentCaptor<Map<String, ?>> variaveis = ArgumentCaptor.forClass(Map.class);
        verify(emailService).enviarEmailHtml(
                eq(List.of("pessoa@exemplo.test")), eq(List.of()),
                eq(CodigoRecuperacaoSenhaListener.ASSUNTO), eq(CodigoRecuperacaoSenhaListener.TEMPLATE),
                variaveis.capture());
        assertEquals("Pessoa Fictícia", variaveis.getValue().get("nomeDestinatario"));
        assertEquals("482951", variaveis.getValue().get("codigo"));
        assertEquals("15", variaveis.getValue().get("validadeMinutos"));
    }

    @Test
    @DisplayName("RF03-A2: falha no envio não propaga erro para quem pediu o código")
    void falha_no_envio_nao_propaga() throws Exception {
        // Dado
        when(usuarioRepository.findByEmailIgnoreCase(anyString())).thenReturn(Optional.empty());
        doThrow(new RuntimeException("SMTP indisponível"))
                .when(emailService).enviarEmailHtml(anyList(), anyList(), anyString(), anyString(), anyMap());

        // Quando / Então
        assertDoesNotThrow(() ->
                listener.aoEmitirCodigo(new CodigoRecuperacaoSenhaEvent("pessoa@exemplo.test", "123456")));
    }

    @Test
    @DisplayName("RF03-A2: evento sem e-mail não tenta enviar")
    void evento_sem_email_nao_envia() throws Exception {
        listener.aoEmitirCodigo(new CodigoRecuperacaoSenhaEvent("  ", "123456"));

        verify(emailService, never()).enviarEmailHtml(any(), any(), any(), any(), any());
    }
}
