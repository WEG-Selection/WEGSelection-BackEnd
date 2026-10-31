package com.example.WEG_Selection.notificacao.service;

import jakarta.mail.MessagingException;
import org.junit.jupiter.api.Test;
import org.springframework.mail.javamail.JavaMailSenderImpl;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Properties;

import static org.junit.jupiter.api.Assumptions.assumeTrue;

class EmailServiceTeste {

    private static void exigirVariavel(String valor, String nome) {
        assumeTrue(
                valor != null && !valor.isBlank(),
                "Configure " + nome + " para executar o teste SMTP."
        );
    }

    private static List<String> separarEmails(String valores) {
        if (valores == null || valores.isBlank()) {
            return List.of();
        }
        return Arrays.stream(valores.split(","))
                .map(String::trim)
                .filter(email -> !email.isEmpty())
                .toList();
    }

    private static EmailService criarEmailServiceReal(String usuario, String senha) {
        JavaMailSenderImpl mailSender = new JavaMailSenderImpl();
        mailSender.setHost("smtp.gmail.com");
        mailSender.setPort(587);
        mailSender.setUsername(usuario);
        mailSender.setPassword(senha);
        mailSender.setProtocol("smtp");

        Properties propriedades = mailSender.getJavaMailProperties();
        propriedades.put("mail.smtp.auth", "true");
        propriedades.put("mail.smtp.starttls.enable", "true");

        EmailService emailService = new EmailService(
                mailSender,
                new EmailTemplateService()
        );

        ReflectionTestUtils.setField(emailService, "remetente", usuario);
        return emailService;
    }

    // 1. E-mail de Apresentação
    @Test
    void deveEnviarEmailDeApresentacaoReal() throws MessagingException {
        String usuario = System.getenv("MAIL_USERNAME");
        String senha = System.getenv("MAIL_PASSWORD");
        String destinatarios = System.getenv("MAIL_TEST_TO");

        exigirVariavel(usuario, "MAIL_USERNAME");
        exigirVariavel(senha, "MAIL_PASSWORD");
        exigirVariavel(destinatarios, "MAIL_TEST_TO");

        EmailService emailService = criarEmailServiceReal(usuario, senha);

        emailService.enviarEmailHtml(
                separarEmails(destinatarios),
                List.of(),
                "1. Conheça o WEG Selection",
                "apresentacao-weg-selection.html",
                Map.of(
                        "nomeDestinatario", "Adriel",
                        "emailContato", "wegselection@weg.net"
                )
        );
    }

    // 2. E-mail de Aprendiz Aprovado
    @Test
    void deveEnviarEmailDeAprendizAprovadoReal() throws MessagingException {
        String usuario = System.getenv("MAIL_USERNAME");
        String senha = System.getenv("MAIL_PASSWORD");
        String destinatarios = System.getenv("MAIL_TEST_TO");

        exigirVariavel(usuario, "MAIL_USERNAME");
        exigirVariavel(senha, "MAIL_PASSWORD");
        exigirVariavel(destinatarios, "MAIL_TEST_TO");

        EmailService emailService = criarEmailServiceReal(usuario, senha);

        emailService.enviarEmailHtml(
                separarEmails(destinatarios),
                List.of(),
                "2. Parabéns! Você foi Aprovado | WEG Selection",
                "aprendiz-aprovado.html",
                Map.ofEntries(
                        Map.entry("nomeAprendiz", "Adriel"),
                        Map.entry("numeroCadastro", "123456"),
                        Map.entry("turno", "Matutino"),
                        Map.entry("gestorArea", "Equipe CentroWEG"),
                        Map.entry("dataInicio", "03/11/2026"),
                        Map.entry("predio", "Prédio 1"),
                        Map.entry("secao", "Seção de Tecnologia"),
                        Map.entry("fabrica", "Jaraguá do Sul"),
                        Map.entry("horario", "07h30 às 11h30"),
                        Map.entry("orientacoesVestimenta", "Utilize roupas adequadas ao ambiente de trabalho."),
                        Map.entry("emailContato", "wegselection@weg.net")
                )
        );
    }

    // 3. E-mail de Nova Oportunidade
    @Test
    void deveEnviarEmailDeNovaOportunidadeReal() throws MessagingException {
        String usuario = System.getenv("MAIL_USERNAME");
        String senha = System.getenv("MAIL_PASSWORD");
        String destinatarios = System.getenv("MAIL_TEST_TO");

        exigirVariavel(usuario, "MAIL_USERNAME");
        exigirVariavel(senha, "MAIL_PASSWORD");
        exigirVariavel(destinatarios, "MAIL_TEST_TO");

        EmailService emailService = criarEmailServiceReal(usuario, senha);

        emailService.enviarEmailHtml(
                separarEmails(destinatarios),
                List.of(),
                "3. Nova Oportunidade Disponível | WEG Selection",
                "nova-oportunidade.html",
                Map.of(
                        "nomeAprendiz", "Adriel",
                        "vaga", "Desenvolvedor Java Backend",
                        "turno", "Matutino",
                        "local", "Jaraguá do Sul",
                        "gestorArea", "Equipe de Tecnologia",
                        "emailContato", "wegselection@weg.net"
                )
        );
    }

    // 4. E-mail de Entrevista Agendada
    @Test
    void deveEnviarEmailDeEntrevistaAgendadaReal() throws MessagingException {
        String usuario = System.getenv("MAIL_USERNAME");
        String senha = System.getenv("MAIL_PASSWORD");
        String destinatarios = System.getenv("MAIL_TEST_TO");

        exigirVariavel(usuario, "MAIL_USERNAME");
        exigirVariavel(senha, "MAIL_PASSWORD");
        exigirVariavel(destinatarios, "MAIL_TEST_TO");

        EmailService emailService = criarEmailServiceReal(usuario, senha);

        emailService.enviarEmailHtml(
                separarEmails(destinatarios),
                List.of(),
                "4. Entrevista Agendada | WEG Selection",
                "entrevista-agendada.html",
                Map.of(
                        "nomeAprendiz", "Adriel",
                        "dataEntrevista", "29/10/2026 às 14h00",
                        "localEntrevista", "CentroWEG - Sala de Entrevistas",
                        "enderecoEntrevista", "Consulte a recepção principal",
                        "entrevistador", "Equipe do CentroWEG",
                        "observacoes", "Chegue com 10 minutos de antecedência.",
                        "emailContato", "wegselection@weg.net"
                )
        );
    }
}