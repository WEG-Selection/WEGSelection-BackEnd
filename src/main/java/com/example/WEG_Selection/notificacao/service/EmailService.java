
package com.example.WEG_Selection.notificacao.service;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ClassPathResource;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class EmailService {

    private final JavaMailSender mailSender;
    private final EmailTemplateService templateService;

    @Value("${spring.mail.username}")
    private String remetente;

    public void enviarEmailHtml(
            List<String> destinatarios,
            List<String> copias,
            String assunto,
            String template,
            Map<String, ?> variaveis
    ) throws MessagingException {

        String html = templateService.renderizar(template, variaveis);

        MimeMessage mensagem = mailSender.createMimeMessage();

        MimeMessageHelper helper = new MimeMessageHelper(mensagem, MimeMessageHelper.MULTIPART_MODE_RELATED, "UTF-8");
        helper.setText(html, true);
        helper.addInline("banner", new ClassPathResource("emails/images/banner-apresentacao.png"));
        helper.addInline("logoRodape", new ClassPathResource("emails/images/logo-weg-selection-rodape.png"));

        helper.setFrom(remetente);
        helper.setTo(destinatarios.toArray(new String[0]));

        if (copias != null && !copias.isEmpty()) {
            helper.setCc(copias.toArray(new String[0]));
        }

        helper.setSubject(assunto);
        helper.setText(html, true);

        // Incorpora a ilustração somente quando o template a utiliza.
        if (html.contains("cid:entrevista-header")) {
            ClassPathResource imagem = new ClassPathResource(
                    "emails/images/entrevista-header.png"
            );

            helper.addInline("entrevista-header", imagem);
        }

        mailSender.send(mensagem);
    }
}
