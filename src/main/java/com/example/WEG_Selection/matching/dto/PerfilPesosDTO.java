package com.example.WEG_Selection.matching.dto;

import com.example.WEG_Selection.matching.model.enums.PerfilPesos;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * Perfil de pesos pronto, para a tela escolher ou simular.
 *
 * <p>Atende a seção 3 da spec 004 (specs/004-matching).</p>
 *
 * @param codigo         código do perfil
 * @param nome           nome para exibir
 * @param mediaRelevante peso da média nas disciplinas da vaga
 * @param obrigatorios   peso dos requisitos obrigatórios
 * @param desejaveis     peso dos requisitos desejáveis
 * @param mediaGlobal    peso da média global
 * @param padrao         se é o perfil padrão
 */
@Schema(name = "PerfilPesos", description = "Perfil de pesos do matching.")
public record PerfilPesosDTO(
        @Schema(description = "Código do perfil.", example = "EQUILIBRADO")
        PerfilPesos codigo,
        @Schema(description = "Nome para exibir.", example = "Equilibrado")
        String nome,
        @Schema(description = "Peso da média relevante.", example = "40")
        int mediaRelevante,
        @Schema(description = "Peso dos obrigatórios.", example = "30")
        int obrigatorios,
        @Schema(description = "Peso dos desejáveis.", example = "20")
        int desejaveis,
        @Schema(description = "Peso da média global.", example = "10")
        int mediaGlobal,
        @Schema(description = "Se é o perfil padrão.", example = "true")
        boolean padrao
) {

    /**
     * Converte um perfil do enum.
     *
     * @param perfil perfil de pesos
     * @return o DTO
     */
    public static PerfilPesosDTO de(PerfilPesos perfil) {
        return new PerfilPesosDTO(perfil, perfil.getNome(), perfil.getMediaRelevante(), perfil.getObrigatorios(),
                perfil.getDesejaveis(), perfil.getMediaGlobal(), perfil == PerfilPesos.PADRAO);
    }
}
