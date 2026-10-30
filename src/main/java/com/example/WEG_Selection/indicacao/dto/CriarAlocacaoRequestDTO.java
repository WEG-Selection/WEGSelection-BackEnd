package com.example.WEG_Selection.indicacao.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;

/**
 * Corpo de {@code POST /indicacoes/{id}/alocacao} (RF17-A1).
 *
 * <p>Atende RF17-A1 (specs/005-indicacoes-entrevistas-alocacao).</p>
 */
public record CriarAlocacaoRequestDTO(

        @Schema(description = "Área/destino da alocação", example = "Célula de Montagem A")
        @NotBlank(message = "A área de destino é obrigatória")
        String areaDestino,

        @Schema(description = "Data em que a alocação passa a valer (ISO-8601)", example = "2026-02-01")
        @NotNull(message = "A data da alocação é obrigatória")
        LocalDate dataAlocacao,

        String observacoes,

        @Schema(description = "Id do usuário responsável (opcional)", example = "10")
        Long responsavelId
) {}
