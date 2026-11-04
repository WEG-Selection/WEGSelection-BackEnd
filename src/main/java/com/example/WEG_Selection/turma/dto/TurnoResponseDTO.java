package com.example.WEG_Selection.turma.dto;

import com.example.WEG_Selection.turma.model.enums.Turno;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * Item do catálogo de turnos devolvido por {@code GET /turnos}: o valor do enum
 * e o rótulo de exibição.
 *
 * <p>Atende RF04-A13 (specs/001-aprendizes-e-turmas).</p>
 *
 * @param valor  valor do turno (nome do enum)
 * @param rotulo rótulo de exibição do turno
 */
public record TurnoResponseDTO(
    @Schema(description = "Valor do turno", example = "MANHA_TARDE")
    String valor,
    @Schema(description = "Rótulo de exibição do turno", example = "Manhã/Tarde")
    String rotulo
) {

    /**
     * Monta o item do catálogo a partir do valor do enum.
     *
     * @param turno valor do enum {@link Turno}
     * @return item com valor e rótulo de exibição
     */
    public static TurnoResponseDTO de(Turno turno) {
        return new TurnoResponseDTO(turno.name(), turno.getRotulo());
    }
}
