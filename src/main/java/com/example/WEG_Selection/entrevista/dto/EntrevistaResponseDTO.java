package com.example.WEG_Selection.entrevista.dto;

import com.example.WEG_Selection.usuario.dto.UsuarioResponseDTO;
import com.example.WEG_Selection.entrevista.model.enums.StatusEntrevista;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;

import java.time.OffsetDateTime;

/**
 * Representação de saída de uma entrevista, com o responsável pelo agendamento e o
 * resultado já convertidos em DTO. Não expõe entidades JPA.
 *
 * <p>Atende RF16-A1, RF16-A2 e RF16-A3 (specs/005-indicacoes-entrevistas-alocacao).</p>
 */
@Builder
@Schema(name = "Entrevista", description = "Entrevista de uma indicação.")
public record EntrevistaResponseDTO(
        @Schema(description = "Identificador da entrevista.", example = "1")
        Long id,

        @Schema(description = "Id da indicação associada.", example = "15")
        Long indicacaoId,

        @Schema(description = "Usuário que agendou a entrevista.")
        UsuarioResponseDTO agendadoPor,

        @Schema(description = "Nome de quem conduz a entrevista (gestor). Sem valor no agendamento, "
                + "assume o responsável cadastrado na oportunidade.", example = "Gestor Fictício")
        String gestor,

        @Schema(description = "Data e hora da entrevista (ISO-8601 com offset).", example = "2026-03-10T14:00:00-03:00")
        OffsetDateTime dataHora,

        @Schema(description = "Local da entrevista.", example = "Sala 2 - CentroWEG")
        String localEntrevista,

        @Schema(description = "Observações sobre a entrevista.", example = "Levar currículo impresso.")
        String observacao,

        @Schema(description = "Status atual da entrevista.", example = "AGENDADA",
                allowableValues = {"AGENDADA", "APROVADO", "REPROVADO"})
        StatusEntrevista status,

        @Schema(description = "Data/hora de criação (ISO-8601 com offset).", example = "2026-03-01T10:00:00-03:00")
        OffsetDateTime criadoEm,

        @Schema(description = "Data/hora da última atualização (ISO-8601 com offset).", example = "2026-03-02T09:30:00-03:00")
        OffsetDateTime atualizadoEm,

        @Schema(description = "Resultado da entrevista, quando registrado.")
        ResultadoEntrevistaDTO resultado
) {}
