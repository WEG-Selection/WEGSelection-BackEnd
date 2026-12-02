package com.example.WEG_Selection.entrevista.model.enums;

import io.swagger.v3.oas.annotations.media.Schema;

/** Estados permitidos para uma entrevista no fluxo seletivo.
 * Atende RF16-A1, RF16-A2 e RF16-A3 (specs/005-indicacoes-entrevistas-alocacao).
 */
@Schema(description = "Status de entrevista: agendada, aprovada ou reprovada.")
public enum StatusEntrevista {
    AGENDADA,
    APROVADO,
    REPROVADO
}
