package com.example.WEG_Selection.notificacao.service;


import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.Resource;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;


import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;


/**
 * Monta e envia mensagens HTML com as imagens incorporadas à própria mensagem.
 * Os caminhos relativos dos templates (por exemplo, images/banners/banner.png)
 * são convertidos para Content-ID (CID), pois o destinatário não tem acesso aos
 * arquivos que estão dentro do classpath da aplicação.
 */
@Service
@RequiredArgsConstructor
public class EmailService {


    private static final Pattern SRC_IMAGEM = Pattern.compile(
            "(?is)(<img\\b[^>]?\\bsrc\\s=\\s*)(['\"])(.*?)\\2"
    );
    private static final String PREFIXO_IMAGENS = "images/";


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


        List<String> destinatariosValidos = filtrarEmails(destinatarios);
        if (destinatariosValidos.isEmpty()) {
            throw new IllegalArgumentException(
                    "É necessário informar pelo menos um destinatário válido."
            );
        }


        String html = templateService.renderizar(template, variaveis);
        Map<String, ImagemInline> imagens = new LinkedHashMap<>();
        String htmlComImagens = incorporarImagens(html, imagens);


        MimeMessage mensagem = mailSender.createMimeMessage();
        MimeMessageHelper helper = new MimeMessageHelper(
                mensagem,
                MimeMessageHelper.MULTIPART_MODE_RELATED,
                StandardCharsets.UTF_8.name()
        );


        helper.setFrom(remetente);
        helper.setTo(destinatariosValidos.toArray(new String[0]));


        List<String> copiasValidas = filtrarEmails(copias);
        if (!copiasValidas.isEmpty()) {
            helper.setCc(copiasValidas.toArray(new String[0]));
        }


        helper.setSubject(assunto == null ? "" : assunto);
        // O HTML deve ser definido antes de adicionar as partes inline.
        helper.setText(htmlComImagens, true);


        for (ImagemInline imagem : imagens.values()) {
            helper.addInline(imagem.contentId(), imagem.resource(), imagem.contentType());
        }


        mailSender.send(mensagem);
    }


    /**
     * Troca todas as referências locais dos elementos img por CID e coleta os
     * recursos para anexá-los como imagens inline da mensagem MIME.
     */
    private String incorporarImagens(
            String html,
            Map<String, ImagemInline> imagens
    ) {
        Matcher matcher = SRC_IMAGEM.matcher(html);
        StringBuilder resultado = new StringBuilder();


        while (matcher.find()) {
            String caminhoHtml = matcher.group(3).trim();


            // Referências externas ou CIDs já existentes não são caminhos do classpath.
            if (!caminhoHtml.startsWith(PREFIXO_IMAGENS)) {
                matcher.appendReplacement(
                        resultado,
                        Matcher.quoteReplacement(matcher.group())
                );
                continue;
            }


            ImagemInline imagem = carregarImagem(caminhoHtml);
            imagens.putIfAbsent(imagem.contentId(), imagem);


            String substituicao = matcher.group(1)
                    + matcher.group(2)
                    + "cid:" + imagem.contentId()
                    + matcher.group(2);
            matcher.appendReplacement(resultado, Matcher.quoteReplacement(substituicao));
        }


        matcher.appendTail(resultado);
        return resultado.toString();
    }


    private ImagemInline carregarImagem(String caminhoHtml) {
        String caminhoNormalizado = Path.of(caminhoHtml)
                .normalize()
                .toString()
                .replace('\\', '/');


        if (caminhoNormalizado.startsWith("../")
                || caminhoNormalizado.startsWith("/")
                || !caminhoNormalizado.startsWith(PREFIXO_IMAGENS)) {
            throw new IllegalArgumentException(
                    "Caminho de imagem inválido no template de e-mail: " + caminhoHtml
            );
        }


        String caminhoClasspath = "emails/" + caminhoNormalizado;
        String contentType;


        // Mesmo quando o template antigo aponta para SVG, prioriza a versão PNG
        // gerada para compatibilidade com clientes de e-mail que não exibem SVG.
        if (caminhoClasspath.toLowerCase().endsWith(".svg")) {
            String caminhoPng = caminhoClasspath.substring(
                    0, caminhoClasspath.length() - ".svg".length()
            ) + ".png";
            ClassPathResource png = new ClassPathResource(caminhoPng);
            if (png.exists()) {
                caminhoClasspath = caminhoPng;
                contentType = "image/png";
            } else {
                contentType = "image/svg+xml";
            }
        } else {
            contentType = tipoConteudo(caminhoClasspath);
        }


        ClassPathResource resource = new ClassPathResource(caminhoClasspath);
        if (!resource.exists()) {
            throw new IllegalStateException(
                    "A imagem referenciada pelo template não foi encontrada: " + caminhoClasspath
            );
        }


        String contentId = "weg-img-" + Base64.getUrlEncoder()
                .withoutPadding()
                .encodeToString(caminhoClasspath.getBytes(StandardCharsets.UTF_8));


        return new ImagemInline(contentId, resource, contentType);
    }


    private String tipoConteudo(String caminhoClasspath) {
        String caminho = caminhoClasspath.toLowerCase();
        if (caminho.endsWith(".png")) return "image/png";
        if (caminho.endsWith(".jpg") || caminho.endsWith(".jpeg")) return "image/jpeg";
        if (caminho.endsWith(".gif")) return "image/gif";
        if (caminho.endsWith(".webp")) return "image/webp";
        if (caminho.endsWith(".svg")) return "image/svg+xml";
        throw new IllegalArgumentException(
                "Formato de imagem não suportado no template de e-mail: " + caminhoClasspath
        );
    }


    private List<String> filtrarEmails(List<String> emails) {
        if (emails == null || emails.isEmpty()) {
            return List.of();
        }


        List<String> filtrados = new ArrayList<>();
        for (String email : emails) {
            if (email != null && !email.isBlank()) {
                filtrados.add(email.trim());
            }
        }
        return filtrados;
    }


    private record ImagemInline(
            String contentId,
            Resource resource,
            String contentType
    ) {}
}