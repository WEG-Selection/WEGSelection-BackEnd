package com.example.WEG_Selection.oportunidade.dto;

import com.example.WEG_Selection.oportunidade.model.enums.TipoRequisito;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.util.Set;

/**
 * Requisito informado no cadastro ou na edição de uma oportunidade.
 *
 * <p>Atende RF08-A2, RF08-A3, RF09-A2 e RF09-A3 (specs/003-oportunidades-e-requisitos):
 * {@code TECNICO} exige ao menos uma disciplina; {@code COMPORTAMENTAL} exige uma
 * competência da lista fixa; a nota mínima fica entre 0 e 10.</p>
 *
 * @param descricao      texto do requisito
 * @param tipo           {@code TECNICO} ou {@code COMPORTAMENTAL}
 * @param obrigatorio    se o requisito é obrigatório (padrão: desejável)
 * @param notaMinima     nota mínima de um requisito técnico (padrão 7,0)
 * @param disciplinasIds disciplinas de um requisito técnico
 * @param competenciaId  competência de um requisito comportamental
 */
@Schema(name = "OportunidadeRequisitoRequest", description = "Requisito de uma oportunidade.")
public record OportunidadeRequisitoRequestDTO(
        @Schema(description = "Descrição do requisito.", example = "Programação Back-End", maxLength = 500)
        @NotBlank(message = "A descrição do requisito é obrigatória")
        @Size(max = 500, message = "A descrição do requisito deve ter no máximo 500 caracteres")
        String descricao,

        @Schema(description = "Tipo do requisito.", example = "TECNICO")
        @NotNull(message = "O tipo do requisito é obrigatório")
        TipoRequisito tipo,

        @Schema(description = "Se o requisito é obrigatório. Padrão: desejável (false).", example = "true")
        Boolean obrigatorio,

        @Schema(description = "Nota mínima (0 a 10) de um requisito técnico. Padrão: 7,0.", example = "7.0")
        @DecimalMin(value = "0.0", message = "A nota mínima deve estar entre 0 e 10")
        @DecimalMax(value = "10.0", message = "A nota mínima deve estar entre 0 e 10")
        BigDecimal notaMinima,

        @Schema(description = "Disciplinas de um requisito técnico (ao menos uma).", example = "[186]")
        Set<Long> disciplinasIds,

        @Schema(description = "Competência da lista fixa, para requisito comportamental.", example = "3")
        Long competenciaId
) {}
