package com.example.WEG_Selection.notificacao.service;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ClassPathResource;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Envia e-mails HTML usando os templates renderizados pelo {@link EmailTemplateService} e
 * incorpora as imagens referenciadas por {@code cid:} como recursos inline.
 *
 * <p>Apoia as notificações de aprovação e de entrevista agendada
 * (specs/005-indicacoes-entrevistas-alocacao).</p>
 */
@Service
@RequiredArgsConstructor
public class EmailService {

    private final JavaMailSender mailSender;
    private final EmailTemplateService templateService;

    @Value("${spring.mail.username}")
    private String remetente;

    private static final Map<String, String> IMAGENS_INLINE = Map.ofEntries(
            Map.entry("banner_apresentacao", "emails/images/banners/banner-apresentacao.png"),
            Map.entry("banner_vaga_aprovada", "emails/images/banners/banner_vaga_aprovada.png"),
            Map.entry("banner_nova_oportunidade", "emails/images/banners/banner_nova_oportunidade.png"),
            Map.entry("banner_entrevista_agendada", "emails/images/banners/banner_entrevista_agendada.png"),
            Map.entry("logo_rodape", "emails/images/rodape/logo-weg-selection-rodape.png"),
            Map.entry("logo_weg_selection", "emails/images/rodape/logo-weg-selection-rodape.png"),
            Map.entry("icon_file_text", "emails/images/icons-white/file-text.png"),
            Map.entry("icon_user_round", "emails/images/icons-white/user-round.png"),
            Map.entry("icon_user", "emails/images/icons-white/user-round.png"),
            Map.entry("icon_clock", "emails/images/icons-white/clock.png"),
            Map.entry("icon_briefcase", "emails/images/icons-white/briefcase-business.png"),
            Map.entry("icon_map_pin", "emails/images/icons-white/map-pin-braco.png"),
            Map.entry("icon_map_pin_blue", "emails/images/icons-blue/map-pin.svg"),
            Map.entry("icon_calendar_days", "emails/images/icons-blue/calendar-days.svg"),
            Map.entry("icon_calendar_no_days", "emails/images/icons-blue/calendar_noDays.svg"),
            Map.entry("icon_clock_blue", "emails/images/icons-blue/clockBlue.svg"),
            Map.entry("icon_shirt", "emails/images/icons-blue/shirt.svg"),
            Map.entry("icon_mail", "emails/images/icons-blue/mail.svg"),
            Map.entry("icon_eye", "emails/images/icons-blue/eye.svg"),
            Map.entry("icon_user_blue", "emails/images/icons-blue/user-round_blue.svg")
    );

    /**
     * Renderiza o template e envia o e-mail HTML para os destinatários, com cópias opcionais.
     *
     * @param destinatarios e-mails dos destinatários principais
     * @param copias        e-mails em cópia (pode ser {@code null} ou vazio)
     * @param assunto       assunto da mensagem
     * @param template      nome do arquivo de template em {@code emails/}
     * @param variaveis     valores usados na substituição dos marcadores
     * @throws MessagingException se a montagem ou o envio da mensagem falhar
     */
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

        helper.setFrom(remetente);
        helper.setTo(destinatarios.toArray(new String[0]));

        if (copias != null && !copias.isEmpty()) {
            helper.setCc(copias.toArray(new String[0]));
        }

        helper.setSubject(assunto);
        helper.setText(html, true);

        // Adiciona apenas as imagens inline realmente utilizadas no HTML
        adicionarImagensInlineUtilizadas(helper, html);

        mailSender.send(mensagem);
    }

    /**
     * Adiciona ao e-mail apenas as imagens referenciadas por {@code cid:} no HTML.
     *
     * @param helper auxiliar de montagem da mensagem
     * @param html   conteúdo renderizado
     */
    private void adicionarImagensInlineUtilizadas(MimeMessageHelper helper, String html) {
        if (html == null) {
            return;
        }

        Pattern pattern = Pattern.compile("cid:([a-zA-Z0-9_-]+)");
        Matcher matcher = pattern.matcher(html);

        while (matcher.find()) {
            String contentId = matcher.group(1);
            String path = IMAGENS_INLINE.get(contentId);
            if (path != null) {
                adicionarImagemInlineSeExistir(helper, contentId, path);
            }
        }
    }

    /**
     * Incorpora uma imagem inline quando o recurso existir no classpath.
     *
     * @param helper    auxiliar de montagem da mensagem
     * @param contentId identificador {@code cid} usado no HTML
     * @param path      caminho da imagem no classpath
     */
    private void adicionarImagemInlineSeExistir(MimeMessageHelper helper, String contentId, String path) {
        try {
            ClassPathResource imagem = new ClassPathResource(path);
            if (imagem.exists()) {
                String contentType = obterContentType(path);
                if (contentType != null) {
                    helper.addInline(contentId, imagem, contentType);
                } else {
                    helper.addInline(contentId, imagem);
                }
            }
        } catch (Exception ignored) {
            // Ignora falha de imagem caso a mesma não esteja presente no caminho informado
        }
    }

    /**
     * Infere o content type da imagem pela extensão do arquivo.
     *
     * @param path caminho da imagem
     * @return content type correspondente ou {@code null} quando desconhecido
     */
    private String obterContentType(String path) {
        if (path == null) {
            return null;
        }
        String lower = path.toLowerCase();
        if (lower.endsWith(".png")) {
            return "image/png";
        }
        if (lower.endsWith(".jpg") || lower.endsWith(".jpeg")) {
            return "image/jpeg";
        }
        if (lower.endsWith(".gif")) {
            return "image/gif";
        }
        if (lower.endsWith(".svg")) {
            return "image/svg+xml";
        }
        if (lower.endsWith(".webp")) {
            return "image/webp";
        }
        return null;
    }
}