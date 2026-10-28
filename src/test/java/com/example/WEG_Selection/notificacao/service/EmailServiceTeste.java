package com.example.WEG_Selection.notificacao.service;

import jakarta.mail.MessagingException;
import org.junit.jupiter.api.Test;
import org.springframework.mail.javamail.JavaMailSenderImpl;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Properties;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

class EmailServiceTeste {

    @Test
    void deveEnviarEmailComCopiaQuandoCredenciaisDeTesteEstiveremConfiguradas()
            throws MessagingException {

        String usuario = System.getenv("MAIL_USERNAME");
        String senha = System.getenv("MAIL_PASSWORD");
        String destinatario = System.getenv("MAIL_TEST_TO");
        String emailCopia = System.getenv("MAIL_TEST_CC");

        exigirVariavel(usuario, "MAIL_USERNAME");
        exigirVariavel(senha, "MAIL_PASSWORD");
        exigirVariavel(destinatario, "MAIL_TEST_TO");
        exigirVariavel(emailCopia, "MAIL_TEST_CC");

        EmailService emailService = criarEmailService(usuario, senha);

        emailService.enviarEmailHtml(
                List.of(destinatario),
                List.of(emailCopia),
                "Teste SMTP - WEG Selection",
                "entrevista-agendada.html",
                Map.of(
                        "nomeAprendiz", "Matheus",
                        "dataEntrevista", "26/10/2026 às 14h00",
                        "localEntrevista", "CentroWEG - Sala de entrevistas",
                        "enderecoEntrevista", "Consulte a recepção",
                        "entrevistador", "Equipe CentroWEG",
                        "observacoes", "Chegue com 10 minutos de antecedência.",
                        "emailContato", "wegselection@weg.net"
                )
        );
    }

    /**
     * Envia o e-mail de apresentação do WEG Selection.
     *
     * Variáveis de ambiente:
     *  - MAIL_USERNAME / MAIL_PASSWORD: credenciais SMTP (obrigatórias)
     *  - MAIL_TEST_TO: um ou mais destinatários separados por vírgula (obrigatória)
     *  - MAIL_TEST_CC: cópia, também separada por vírgula (opcional)
     */
    @Test
    void deveEnviarEmailDeApresentacaoDoWegSelection()
            throws MessagingException {

        String usuario = System.getenv("MAIL_USERNAME");
        String senha = System.getenv("MAIL_PASSWORD");
        String destinatarios = System.getenv("MAIL_TEST_TO");
        String copias = System.getenv("MAIL_TEST_CC");

        exigirVariavel(usuario, "MAIL_USERNAME");
        exigirVariavel(senha, "MAIL_PASSWORD");
        exigirVariavel(destinatarios, "MAIL_TEST_TO");

        EmailService emailService = criarEmailService(usuario, senha);

        emailService.enviarEmailHtml(
                separarEmails(destinatarios),
                separarEmails(copias),
                "Conheça o WEG Selection",
                "apresentacao-weg-selection.html",
                Map.of(
                        "nomeDestinatario", "pessoal",
                        "emailContato", "wegselection@weg.net"
                )
        );
    }

    @Test
    void deveRenderizarApresentacaoSemMarcadoresPendentes() {

        EmailTemplateService templateService = new EmailTemplateService();

        String html = templateService.renderizar(
                "apresentacao-weg-selection.html",
                Map.of(
                        "nomeDestinatario", "pessoal",
                        "emailContato", "wegselection@weg.net"
                )
        );

        assertTrue(
                html.contains("Olá, <span"),
                "A saudação deve estar presente no HTML renderizado."
        );

        assertTrue(
                html.contains("pessoal"),
                "O nome do destinatário deve ser substituído."
        );

        assertTrue(
                html.contains("centroweg@weg.net"),
                "O e-mail de contato deve ser substituído."
        );

        assertFalse(
                html.contains("{{"),
                "Não devem sobrar marcadores sem substituição no HTML."
        );
    }

    @Test
    void deveSubstituirMarcadoresSemInterpretarHtmlFornecidoNosDados() {

        EmailTemplateService templateService = new EmailTemplateService();

        String html = templateService.renderizar(
                "entrevista-agendada.html",
                Map.of(
                        "nomeAprendiz", "<script>alert('x')</script>",
                        "dataEntrevista", "26/10/2026 às 14h00",
                        "localEntrevista", "CentroWEG",
                        "enderecoEntrevista", "Recepção",
                        "entrevistador", "Equipe CentroWEG",
                        "observacoes", "Nenhuma",
                        "emailContato", "wegselection@weg.net"
                )
        );

        assertTrue(
                html.contains("&lt;script&gt;"),
                "O HTML fornecido nos dados deve ser escapado."
        );

        assertFalse(
                html.contains("<script>alert"),
                "O conteúdo fornecido não deve ser interpretado como uma tag script."
        );

        assertFalse(
                html.contains("th:text"),
                "O template não deve depender de atributos do Thymeleaf."
        );
    }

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

    private static EmailService criarEmailService(String usuario, String senha) {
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

        ReflectionTestUtils.setField(
                emailService,
                "remetente",
                usuario
        );

        return emailService;
    }

    @Test
    void deveEnviarEmailDeAprendizAprovado() throws MessagingException {
        String usuario = System.getenv("MAIL_USERNAME");
        String senha = System.getenv("MAIL_PASSWORD");
        String destinatarios = System.getenv("MAIL_TEST_TO");
        String copias = System.getenv("MAIL_TEST_CC");


        exigirVariavel(usuario, "MAIL_USERNAME");
        exigirVariavel(senha, "MAIL_PASSWORD");
        exigirVariavel(destinatarios, "MAIL_TEST_TO");


        EmailService emailService = criarEmailService(usuario, senha);


        emailService.enviarEmailHtml(
                separarEmails(destinatarios),
                separarEmails(copias),
                "Sua vaga foi aprovada | WEG Selection",
                "aprendiz-aprovado.html",
                Map.ofEntries(
                        Map.entry("nomeAprendiz", "Matheus"),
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


    @Test
    void deveRenderizarAprendizAprovadoSemMarcadoresPendentes() {
        EmailTemplateService templateService = new EmailTemplateService();


        String html = templateService.renderizar(
                "aprendiz-aprovado.html",
                Map.ofEntries(
                        Map.entry("nomeAprendiz", "Matheus"),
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


        assertTrue(html.contains("Matheus"));
        assertTrue(html.contains("123456"));
        assertTrue(html.contains("03/11/2026"));
        assertTrue(html.contains("centroweg@weg.net"));
        assertFalse(html.contains("{{"),
                "Não devem sobrar marcadores sem substituição no HTML.");
    }


    @Test
    void deveEnviarEmailDeNovaOportunidade() throws MessagingException {
        String usuario = System.getenv("MAIL_USERNAME");
        String senha = System.getenv("MAIL_PASSWORD");
        String destinatarios = System.getenv("MAIL_TEST_TO");
        String copias = System.getenv("MAIL_TEST_CC");


        exigirVariavel(usuario, "MAIL_USERNAME");
        exigirVariavel(senha, "MAIL_PASSWORD");
        exigirVariavel(destinatarios, "MAIL_TEST_TO");


        EmailService emailService = criarEmailService(usuario, senha);


        emailService.enviarEmailHtml(
                separarEmails(destinatarios),
                separarEmails(copias),
                "Nova oportunidade | WEG Selection",
                "nova-oportunidade.html",
                Map.of(
                        "nomeAprendiz", "Matheus",
                        "vaga", "Desenvolvedor de Software",
                        "turno", "Matutino",
                        "local", "Jaraguá do Sul",
                        "gestorArea", "Equipe de Tecnologia",
                        "emailContato", "wegselection@weg.net"
                )
        );
    }


    @Test
    void deveRenderizarNovaOportunidadeSemMarcadoresPendentes() {
        EmailTemplateService templateService = new EmailTemplateService();


        String html = templateService.renderizar(
                "nova-oportunidade.html",
                Map.of(
                        "nomeAprendiz", "Matheus",
                        "vaga", "Desenvolvedor de Software",
                        "turno", "Matutino",
                        "local", "Jaraguá do Sul",
                        "gestorArea", "Equipe de Tecnologia",
                        "emailContato", "wegselection@weg.net"
                )
        );


        assertTrue(html.contains("Matheus"));
        assertTrue(html.contains("Desenvolvedor de Software"));
        assertTrue(html.contains("Matutino"));
        assertTrue(html.contains("Jaraguá do Sul"));
        assertTrue(html.contains("centroweg@weg.net"));
        assertFalse(html.contains("{{"),
                "Não devem sobrar marcadores sem substituição no HTML.");
    }
}