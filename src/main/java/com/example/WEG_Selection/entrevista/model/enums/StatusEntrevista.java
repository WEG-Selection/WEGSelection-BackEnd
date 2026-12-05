package com.example.WEG_Selection.entrevista.model.enums;

import io.swagger.v3.oas.annotations.media.Schema;

/** Estados permitidos para uma entrevista no fluxo seletivo.
 *
 * <p>{@code CANCELADA} é a entrevista anulada automaticamente porque o aprendiz foi
 * selecionado em outra vaga enquanto ela ainda estava {@code AGENDADA}.</p>
 *
 * Atende RF16-A1, RF16-A2, RF16-A3 e RF16-A7 (specs/005-indicacoes-entrevistas-alocacao).
 */
@Schema(description = "Status de entrevista: agendada, aprovada, reprovada ou cancelada (aprendiz selecionado em outra vaga).")
public enum StatusEntrevista {
    AGENDADA,
    APROVADO,
    REPROVADO,
    CANCELADA
}
