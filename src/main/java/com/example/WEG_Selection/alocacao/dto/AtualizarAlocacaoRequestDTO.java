package com.example.WEG_Selection.alocacao.dto;

import com.example.WEG_Selection.alocacao.model.enums.StatusAlocacao;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDate;

/**
 * Corpo de {@code PATCH /alocacoes/{id}} (RF17-A2). Todos os campos são opcionais: só os
 * informados são alterados.
 *
 * <p>Atende RF17-A2 (specs/005-indicacoes-entrevistas-alocacao).</p>
 */
public record AtualizarAlocacaoRequestDTO(

        @Schema(description = "Nova área/destino", example = "Célula de Montagem B")
        String areaDestino,

        @Schema(description = "Nova data da alocação (ISO-8601)", example = "2026-03-15")
        LocalDate dataAlocacao,

        @Schema(description = "Id do usuário responsável", example = "10")
        Long responsavelId,

        @Schema(description = "Novo status; só aceita ATIVA → ENCERRADA | CANCELADA", example = "ENCERRADA")
        StatusAlocacao status
) {}
