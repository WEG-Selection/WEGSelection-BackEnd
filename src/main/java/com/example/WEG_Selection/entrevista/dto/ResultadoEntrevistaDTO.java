package com.example.WEG_Selection.entrevista.dto;

import com.example.WEG_Selection.usuario.dto.UsuarioResponseDTO;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.OffsetDateTime;

/**
 * Representação de saída do resultado de uma entrevista.
 *
 * <p>Atende RF16-A3 (specs/005-indicacoes-entrevistas-alocacao).</p>
 */
@Schema(name = "ResultadoEntrevista", description = "Resultado registrado de uma entrevista.")
public record ResultadoEntrevistaDTO(

        @Schema(description = "Identificador do resultado.", example = "9")
        Long id,

        @Schema(description = "Resultado da entrevista.", example = "APROVADO")
        String resultado,

        @Schema(description = "Observações sobre o resultado.", example = "Bom desempenho técnico.")
        String observacao,

        @Schema(description = "Usuário que registrou o resultado.")
        UsuarioResponseDTO registradoPor,

        @Schema(description = "Data do registro.", example = "2026-03-11T16:00:00-03:00")
        OffsetDateTime registradoEm
) {}
