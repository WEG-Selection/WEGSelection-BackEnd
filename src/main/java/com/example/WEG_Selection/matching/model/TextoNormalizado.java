package com.example.WEG_Selection.matching.model;

import java.text.Normalizer;
import java.util.Locale;

/**
 * Normaliza textos para comparação: sem acentos, minúsculo e com espaços simples. Liga o
 * nome da disciplina de um requisito ao nome da matéria em que a nota foi gravada, e
 * procura palavras-chave de competências no texto das conversas.
 *
 * <p>Apoia a seção 4 da spec 004 (specs/004-matching).</p>
 */
public final class TextoNormalizado {

    private TextoNormalizado() {
    }

    /**
     * Normaliza um texto.
     *
     * @param texto texto original
     * @return texto sem acentos, em minúsculas e com espaços simples; vazio se {@code null}
     */
    public static String de(String texto) {
        if (texto == null) {
            return "";
        }
        String semAcento = Normalizer.normalize(texto, Normalizer.Form.NFD).replaceAll("\\p{M}", "");
        return semAcento.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", " ").trim();
    }

    /**
     * Indica se o termo aparece no texto como palavra ou expressão inteira, depois de
     * normalizar os dois.
     *
     * @param texto texto onde procurar
     * @param termo termo procurado
     * @return {@code true} se o termo aparecer
     */
    public static boolean contem(String texto, String termo) {
        String alvo = de(termo);
        if (alvo.isEmpty()) {
            return false;
        }
        return (" " + de(texto) + " ").contains(" " + alvo + " ");
    }
}
