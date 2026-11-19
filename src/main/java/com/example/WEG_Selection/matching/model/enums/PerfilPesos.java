package com.example.WEG_Selection.matching.model.enums;

import lombok.Getter;

import java.util.Arrays;

/**
 * Perfis de pesos prontos do matching por critérios. O gestor só escolhe entre eles:
 * não há pesos livres. A soma dos quatro pesos é sempre 100.
 *
 * <p>Atende a seção 3 da spec 004 e RF08-A4 (specs/003-oportunidades-e-requisitos).</p>
 */
@Getter
public enum PerfilPesos {

    EQUILIBRADO("Equilibrado", 40, 30, 20, 10),
    FOCO_DESEMPENHO("Foco em desempenho", 50, 25, 10, 15);

    /** Perfil usado quando a oportunidade não declara um (RF08-A4). */
    public static final PerfilPesos PADRAO = EQUILIBRADO;

    private final String nome;
    private final int mediaRelevante;
    private final int obrigatorios;
    private final int desejaveis;
    private final int mediaGlobal;

    PerfilPesos(String nome, int mediaRelevante, int obrigatorios, int desejaveis, int mediaGlobal) {
        this.nome = nome;
        this.mediaRelevante = mediaRelevante;
        this.obrigatorios = obrigatorios;
        this.desejaveis = desejaveis;
        this.mediaGlobal = mediaGlobal;
    }

    /**
     * Converte o valor gravado no banco num perfil. Valores antigos ou desconhecidos
     * (ex.: {@code PADRAO}, gravado por versões anteriores) caem no perfil padrão em vez
     * de quebrar a leitura da oportunidade.
     *
     * @param valor valor da coluna {@code perfil_pesos}
     * @return o perfil correspondente ou {@link #PADRAO}
     */
    public static PerfilPesos deValorGravado(String valor) {
        if (valor == null) {
            return PADRAO;
        }
        return Arrays.stream(values())
                .filter(perfil -> perfil.name().equalsIgnoreCase(valor.trim()))
                .findFirst()
                .orElse(PADRAO);
    }
}
