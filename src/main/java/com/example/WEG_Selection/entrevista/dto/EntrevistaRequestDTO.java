package com.example.WEG_Selection.entrevista.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.OffsetDateTime;

/**
 * Dados aceitos no agendamento ou na edição de uma entrevista.
 *
 * <p>Atende RF16-A1 e RF16-A2 (specs/005-indicacoes-entrevistas-alocacao).</p>
 *
 * @param indicacaoId     identificador da indicação entrevistada
 * @param agendadoPorId   identificador do usuário responsável pelo agendamento
 * @param dataHora        data e hora da entrevista
 * @param localEntrevista local onde ocorrerá a entrevista
 * @param gestor          gestor da área participante
 * @param observacao      observações adicionais
 * @param status          status da entrevista
 */
@Schema(name = "EntrevistaRequest", description = "Dados para agendamento ou edição de entrevista.")
public record EntrevistaRequestDTO(
        @NotNull(message = "O ID da indicação é obrigatório")
        @Schema(description = "Identificador da indicação.", example = "5")
        Long indicacaoId,

        @Schema(description = "Identificador do usuário que agenda a entrevista.", example = "12")
        Long agendadoPorId,

        @Schema(description = "Data e hora da entrevista em ISO-8601.", example = "2026-03-10T14:30:00-03:00")
        OffsetDateTime dataHora,

        @Size(max = 255)
        @Schema(description = "Local da entrevista.", example = "Sala 3 - CentroWEG")
        String localEntrevista,

        @Schema(description = "Gestor da área participante.", example = "João Pereira")
        String gestor,

        @Schema(description = "Observações adicionais.", example = "Levar documento com foto.")
        String observacao,

        @Schema(description = "Status da entrevista.", example = "AGENDADA")
        String status
) {}
