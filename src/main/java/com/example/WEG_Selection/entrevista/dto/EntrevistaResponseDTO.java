package com.example.WEG_Selection.entrevista.dto;

import com.example.WEG_Selection.usuario.dto.UsuarioResponseDTO;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;

import java.time.OffsetDateTime;

/**
 * Representação de saída de uma entrevista, com o responsável pelo agendamento e o
 * resultado registrado, quando existir.
 *
 * <p>Atende RF16-A1, RF16-A2 e RF16-A3 (specs/005-indicacoes-entrevistas-alocacao).</p>
 */
@Builder
@Schema(name = "Entrevista", description = "Entrevista de uma indicação.")
public record EntrevistaResponseDTO(

        @Schema(description = "Identificador da entrevista.", example = "15")
        Long id,

        @Schema(description = "Identificador da indicação.", example = "5")
        Long indicacaoId,

        @Schema(description = "Usuário responsável pelo agendamento.")
        UsuarioResponseDTO agendadoPor,

        @Schema(description = "Data e hora da entrevista.", example = "2026-03-10T14:30:00-03:00")
        OffsetDateTime dataHora,

        @Schema(description = "Local da entrevista.", example = "Sala 3 - CentroWEG")
        String localEntrevista,

        @Schema(description = "Observações adicionais.", example = "Levar documento com foto.")
        String observacao,

        @Schema(description = "Status da entrevista.", example = "AGENDADA")
        String status,

        @Schema(description = "Data de criação.", example = "2026-03-01T09:00:00-03:00")
        OffsetDateTime criadoEm,

        @Schema(description = "Data da última atualização.", example = "2026-03-02T10:00:00-03:00")
        OffsetDateTime atualizadoEm,

        @Schema(description = "Resultado da entrevista, quando registrado.")
        ResultadoEntrevistaDTO resultado
) {}
