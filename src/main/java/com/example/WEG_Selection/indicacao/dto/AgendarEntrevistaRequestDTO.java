package com.example.WEG_Selection.indicacao.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;

import java.time.OffsetDateTime;

/**
 * Corpo de {@code POST /indicacoes/{id}/entrevista} (RF16-A1).
 *
 * @param dataHora   data e hora da entrevista
 * @param local      local da entrevista
 * @param observacao observação livre
 * @param gestor     quem conduz a entrevista; sem valor, usa o responsável da vaga
 */
@Schema(description = "Dados do agendamento da entrevista")
public record AgendarEntrevistaRequestDTO(
        @Schema(description = "Data e hora da entrevista", example = "2026-12-01T14:00:00-03:00")
        OffsetDateTime dataHora,
        @Schema(description = "Local da entrevista", example = "Sala 2")
        @Size(max = 255)
        String local,
        @Schema(description = "Observação", example = "Levar documento com foto.")
        String observacao,
        @Schema(description = "Quem conduz a entrevista", example = "Gestor Fictício")
        @Size(max = 255)
        String gestor
) {
}
