package com.example.WEG_Selection.notificacao.service;

import jakarta.mail.Message;
import jakarta.mail.MessagingException;
import jakarta.mail.Session;
import jakarta.mail.internet.MimeMessage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Montagem e envio de e-mails por {@link EmailService}, com {@link JavaMailSender} dublê.
 * Nenhuma mensagem real é enviada, ao contrário do teste manual {@code EmailServiceTeste}.
 */
@DisplayName("EmailService · envio com SMTP simulado")
class EmailServiceTest {

    private static final String TEMPLATE = "modelo-ficticio.html";

    private JavaMailSender mailSender;
    private EmailTemplateService templateService;
    private EmailService emailService;

    @BeforeEach
    void prepararServico() {
        mailSender = mock(JavaMailSender.class);
        templateService = mock(EmailTemplateService.class);
        emailService = new EmailService(mailSender, templateService);
        ReflectionTestUtils.setField(emailService, "remetente", "nao-responda@ficticio.test");

        when(mailSender.createMimeMessage()).thenReturn(new MimeMessage((Session) null));
        when(templateService.renderizar(eq(TEMPLATE), anyMap())).thenReturn("<p>Mensagem fictícia</p>");
    }

    @Test
    @DisplayName("CT-EML-01 · envia a mensagem com destinatário, cópia e assunto informados")
    void deveEnviarMensagemComDestinatariosEAssunto() throws MessagingException {
        // Quando
        emailService.enviarEmailHtml(
                List.of("aprendiz@ficticio.test"),
                List.of("coordenador@ficticio.test"),
                "Assunto fictício",
                TEMPLATE,
                Map.of("nome", "Aprendiz Fictício"));

        // Então
        ArgumentCaptor<MimeMessage> enviada = ArgumentCaptor.forClass(MimeMessage.class);
        verify(mailSender).send(enviada.capture());
        MimeMessage mensagem = enviada.getValue();
        assertThat(mensagem.getSubject()).isEqualTo("Assunto fictício");
        assertThat(mensagem.getRecipients(Message.RecipientType.TO)[0].toString())
                .isEqualTo("aprendiz@ficticio.test");
        assertThat(mensagem.getRecipients(Message.RecipientType.CC)[0].toString())
                .isEqualTo("coordenador@ficticio.test");
    }

    @Test
    @DisplayName("CT-EML-01 · sem cópias, a mensagem é enviada sem destinatário CC")
    void deveEnviarMensagemSemCopiaQuandoListaEstiverVazia() throws MessagingException {
        emailService.enviarEmailHtml(
                List.of("aprendiz@ficticio.test"), List.of(), "Assunto fictício", TEMPLATE, Map.of());

        ArgumentCaptor<MimeMessage> enviada = ArgumentCaptor.forClass(MimeMessage.class);
        verify(mailSender).send(enviada.capture());
        assertThat(enviada.getValue().getRecipients(Message.RecipientType.CC)).isNull();
    }

    @Test
    @DisplayName("CT-EML-01 · falha ao renderizar o modelo impede o envio")
    void naoDeveEnviarMensagemQuandoModeloForInvalido() {
        // Dado
        when(templateService.renderizar(eq("inexistente.html"), anyMap()))
                .thenThrow(new IllegalArgumentException("Template de e-mail não encontrado"));

        // Quando / Então
        assertThatThrownBy(() -> emailService.enviarEmailHtml(
                List.of("aprendiz@ficticio.test"), List.of(), "Assunto fictício", "inexistente.html", Map.of()))
                .isInstanceOf(IllegalArgumentException.class);
        verify(mailSender, never()).send(any(MimeMessage.class));
    }

    @Test
    @DisplayName("CT-ADM-03 · falha de envio fica registrada para o dashboard e a exceção continua subindo")
    void falhaDeEnvioFicaRegistrada() {
        // Dado
        RegistroFalhasEmail registro = new RegistroFalhasEmail();
        emailService.setRegistroFalhas(registro);
        org.mockito.Mockito.doThrow(new org.springframework.mail.MailSendException("SMTP fora do ar"))
                .when(mailSender).send(any(MimeMessage.class));

        // Quando / Então
        org.assertj.core.api.Assertions.assertThatThrownBy(() -> emailService.enviarEmailHtml(
                        List.of("aprendiz@ficticio.test"), List.of(), "Assunto fictício", TEMPLATE, Map.of()))
                .isInstanceOf(org.springframework.mail.MailSendException.class);
        assertThat(registro.listar()).singleElement()
                .satisfies(f -> {
                    assertThat(f.destinatarios()).containsExactly("aprendiz@ficticio.test");
                    assertThat(f.template()).isEqualTo(TEMPLATE);
                });
    }
}
