package com.example.WEG_Selection.alocacao.dto;

import com.example.WEG_Selection.alocacao.model.enums.StatusAlocacao;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;

import java.time.LocalDate;
import java.time.OffsetDateTime;

/**
 * Representação de saída de uma alocação (RF17). Não expõe dados sensíveis: traz apenas o
 * id e o nome do responsável.
 *
 * <p>Atende RF17-A1 e RF17-A2 (specs/005-indicacoes-entrevistas-alocacao).</p>
 */
@Builder
public record AlocacaoResponseDTO(

        @Schema(description = "Id da alocação", example = "1")
        Long id,

        @Schema(description = "Id da indicação de origem", example = "5")
        Long indicacaoId,

        @Schema(description = "Área/destino da alocação", example = "Célula de Montagem A")
        String areaDestino,

        @Schema(description = "Data da alocação (ISO-8601)", example = "2026-02-01")
        LocalDate dataAlocacao,

        @Schema(description = "Id do responsável", example = "10")
        Long responsavelId,

        @Schema(description = "Nome do responsável", example = "Maria Souza")
        String responsavelNome,

        @Schema(description = "Status atual da alocação", example = "ATIVA")
        StatusAlocacao status,

        @Schema(description = "Momento de criação (ISO-8601)")
        OffsetDateTime criadoEm
) {}
