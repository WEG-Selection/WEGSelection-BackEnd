
package com.example.WEG_Selection.notificacao.service;

import jakarta.mail.MessagingException;

import org.junit.jupiter.api.Test;
import org.springframework.mail.javamail.JavaMailSenderImpl;
import org.springframework.test.util.ReflectionTestUtils;
import org.thymeleaf.spring6.SpringTemplateEngine;
import org.thymeleaf.templateresolver.ClassLoaderTemplateResolver;

import java.util.List;
import java.util.Map;
import java.util.Properties;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertFalse;

class EmailServiceTeste {

    @Test
    void deveEnviarEmailComCopia() throws MessagingException {

        String usuario = System.getenv("MAIL_USERNAME");
        String senha = System.getenv("MAIL_PASSWORD");
        String destinatario = System.getenv("MAIL_TEST_TO");
        String emailCopia = System.getenv("MAIL_TEST_CC");

        assertNotNull(usuario, "Configure MAIL_USERNAME.");
        assertNotNull(senha, "Configure MAIL_PASSWORD.");
        assertNotNull(destinatario, "Configure MAIL_TEST_TO.");
        assertNotNull(emailCopia, "Configure MAIL_TEST_CC.");

        assertFalse(usuario.isBlank(), "MAIL_USERNAME não pode estar vazia.");
        assertFalse(senha.isBlank(), "MAIL_PASSWORD não pode estar vazia.");
        assertFalse(destinatario.isBlank(), "MAIL_TEST_TO não pode estar vazia.");
        assertFalse(emailCopia.isBlank(), "MAIL_TEST_CC não pode estar vazia.");

        // Configuração SMTP do Gmail
        JavaMailSenderImpl mailSender = new JavaMailSenderImpl();
        mailSender.setHost("smtp.gmail.com");
        mailSender.setPort(587);
        mailSender.setUsername(usuario);
        mailSender.setPassword(senha);
        mailSender.setProtocol("smtp");

        Properties propriedades = mailSender.getJavaMailProperties();
        propriedades.put("mail.smtp.auth", "true");
        propriedades.put("mail.smtp.starttls.enable", "true");

        // Carrega os templates HTML de src/main/resources/templates/
        ClassLoaderTemplateResolver resolver =
                new ClassLoaderTemplateResolver();

        resolver.setPrefix("templates/");
        resolver.setSuffix(".html");
        resolver.setTemplateMode("HTML");
        resolver.setCharacterEncoding("UTF-8");

        SpringTemplateEngine templateEngine = new SpringTemplateEngine();
        templateEngine.setTemplateResolver(resolver);

        // Instancia o serviço sem inicializar a aplicação inteira
        EmailService emailService =
                new EmailService(mailSender, templateEngine);

        ReflectionTestUtils.setField(
                emailService,
                "remetente",
                usuario
        );

        Map<String, Object> dados = Map.of(
                "nomeAprendiz", "Matheus",
                "dataEntrevista", "26/10/2026 às 14h",
                "localEntrevista", "CentroWEG - Sala de entrevistas"
        );

        emailService.enviarEmailHtml(
                List.of(destinatario),
                List.of(emailCopia),
                "Entrevista Agendada - WEG Selection",
                "entrevista-agendada.html",
                dados
        );
    }
}
