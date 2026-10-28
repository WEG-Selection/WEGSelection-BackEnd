package com.example.WEG_Selection.notificacao.service;


import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;


import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;


/** Carrega os templates HTML e substitui seus marcadores com escape de HTML. */
@Service
public class EmailTemplateService {


    private static final Pattern VARIAVEL = Pattern.compile(
            "\\{\\{\\s*([a-zA-Z0-9_]+)\\s*}}"
    );
    private static final Pattern NOME_TEMPLATE = Pattern.compile("[a-zA-Z0-9_-]+\\.html");


    public String renderizar(String nomeTemplate, Map<String, ?> variaveis) {
        if (nomeTemplate == null || !NOME_TEMPLATE.matcher(nomeTemplate).matches()) {
            throw new IllegalArgumentException(
                    "Nome de template inválido. Informe o nome de um arquivo .html de e-mail."
            );
        }


        ClassPathResource resource = new ClassPathResource("emails/" + nomeTemplate);
        if (!resource.exists()) {
            throw new IllegalArgumentException(
                    "Template de e-mail não encontrado: " + nomeTemplate
            );
        }


        Map<String, ?> valores = variaveis == null ? Map.of() : variaveis;


        try (var inputStream = resource.getInputStream()) {
            String html = new String(inputStream.readAllBytes(), StandardCharsets.UTF_8);
            Matcher matcher = VARIAVEL.matcher(html);
            StringBuffer resultado = new StringBuffer();


            while (matcher.find()) {
                String chave = matcher.group(1);
                Object valor = valores.get(chave);
                if (valor == null) {
                    throw new IllegalArgumentException(
                            "A variável '" + chave + "' é obrigatória para o template " + nomeTemplate
                    );
                }
                String substituicao = escaparHtml(valor.toString());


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