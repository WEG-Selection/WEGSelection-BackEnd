
package com.example.WEG_Selection.notificacao.service;

import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class EmailTemplateService {

    private static final Pattern VARIAVEL =
            Pattern.compile("\\{\\{\\s*([a-zA-Z0-9_]+)\\s*}}");

    public String renderizar(
            String nomeTemplate,
            Map<String, ?> variaveis
    ) {
        try {
            ClassPathResource resource =
                    new ClassPathResource("emails/" + nomeTemplate);

            String html = new String(
                    resource.getInputStream().readAllBytes(),
                    StandardCharsets.UTF_8
            );

            Matcher matcher = VARIAVEL.matcher(html);
            StringBuffer resultado = new StringBuffer();

            while (matcher.find()) {
                String chave = matcher.group(1);
                Object valor = variaveis.get(chave);

                String substituicao = valor == null
                        ? ""
                        : escaparHtml(valor.toString());

                matcher.appendReplacement(
                        resultado,
                        Matcher.quoteReplacement(substituicao)
                );
            }

            matcher.appendTail(resultado);
            return resultado.toString();

        } catch (IOException exception) {
            throw new IllegalStateException(
                    "Não foi possível carregar o template: " + nomeTemplate,
                    exception
            );
        }
    }

    private String escaparHtml(String valor) {
        return valor
                .replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&#39;");
    }
}
