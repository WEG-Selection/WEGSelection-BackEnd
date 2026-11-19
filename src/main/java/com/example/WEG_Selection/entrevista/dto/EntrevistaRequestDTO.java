package com.example.WEG_Selection.entrevista.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import com.example.WEG_Selection.entrevista.model.enums.StatusEntrevista;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.OffsetDateTime;

/**
 * Dados de entrada para agendamento e atualização de uma entrevista. A indicação é
 * obrigatória; os demais campos são opcionais e o status assume {@code AGENDADA} quando
 * não informado.
 *
 * <p>Atende RF16-A1 e RF16-A2 (specs/005-indicacoes-entrevistas-alocacao).</p>
 */
@Schema(name = "EntrevistaRequest", description = "Dados para agendar ou atualizar uma entrevista.")
public record EntrevistaRequestDTO(
        @Schema(description = "Id da indicação associada à entrevista.", example = "15")
        @NotNull(message = "O ID da indicação é obrigatório")
        Long indicacaoId,

        @Schema(description = "Id do usuário que agendou a entrevista.", example = "3")
        Long agendadoPorId,

        @Schema(description = "Data e hora da entrevista (ISO-8601 com offset).", example = "2026-03-10T14:00:00-03:00")
        OffsetDateTime dataHora,

        @Schema(description = "Local da entrevista.", example = "Sala 2 - CentroWEG")
        @Size(max = 255)
        String localEntrevista,

        @Schema(description = "Nome do gestor responsável pela entrevista.", example = "João da Silva")
        String gestor,

        @Schema(description = "Observações sobre a entrevista.", example = "Levar currículo impresso.")
        String observacao,

        @Schema(description = "Status permitido: AGENDADA, APROVADO ou REPROVADO.", example = "AGENDADA",
                allowableValues = {"AGENDADA", "APROVADO", "REPROVADO"})
        StatusEntrevista status
) {}
