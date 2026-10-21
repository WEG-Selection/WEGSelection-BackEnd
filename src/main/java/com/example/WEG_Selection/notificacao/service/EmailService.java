
package com.example.WEG_Selection.notificacao.service;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;
import org.thymeleaf.TemplateEngine;
import org.thymeleaf.context.Context;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

@Service
public class EmailService {

    private final JavaMailSender mailSender;
    private final TemplateEngine templateEngine;

    @Value("${spring.mail.username}")
    private String remetente;

    public EmailService(
            JavaMailSender mailSender,
            TemplateEngine templateEngine
    ) {
        this.mailSender = mailSender;
        this.templateEngine = templateEngine;
    }

    public void enviarEmailHtml(
            List<String> destinatarios,
            List<String> copias,
            String assunto,
            String template,
            Map<String, Object> variaveis
    ) throws MessagingException {

        Context contexto = new Context();
        contexto.setVariables(variaveis);

        String html = templateEngine.process(
                "notificacao/" + template,
                contexto
        );

        MimeMessage mensagem = mailSender.createMimeMessage();

        MimeMessageHelper helper = new MimeMessageHelper(
                mensagem,
                true,
                StandardCharsets.UTF_8.name()
        );

        helper.setFrom(remetente);
        helper.setTo(destinatarios.toArray(new String[0]));

        if (copias != null && !copias.isEmpty()) {
            helper.setCc(copias.toArray(new String[0]));
        }

        helper.setSubject(assunto);
        helper.setText(html, true);

        mailSender.send(mensagem);
    }
}
