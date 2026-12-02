package com.example.WEG_Selection.compartilhado.historico.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.OffsetDateTime;
import java.util.Map;

/** Representa um evento retornado pela consulta de histórico.
 * Atende RF21-A2 e RF21-A4 (specs/007-historico-e-carga-de-dados).
 */
@Schema(description = "Evento imutável do histórico do processo")
public record HistoricoResponse(
        @Schema(description = "Identificador do registro", example = "42") Long id,
        @Schema(description = "Tipo do recurso", example = "APRENDIZ") String entidadeTipo,
        @Schema(description = "Identificador do recurso", example = "17") Long entidadeId,
        @Schema(description = "Código do evento", example = "INDICACAO_CRIADA") String evento,
        @Schema(description = "Identificador do usuário responsável", example = "5") Long usuarioId,
        @Schema(description = "Data e hora do evento", example = "2026-11-19T10:15:30-03:00") OffsetDateTime criadoEm,
        @Schema(description = "Status anterior", example = "INDICADA") String statusAnterior,
        @Schema(description = "Novo status", example = "APROVADA") String statusNovo,
        @Schema(description = "Dados adicionais do evento", example = "{}") Map<String, Object> dados
) {}
