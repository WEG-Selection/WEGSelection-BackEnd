package com.example.WEG_Selection.compartilhado.historico.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.OffsetDateTime;

/** Registro unificado de aprovado/vaga ou entrevista exibido no histórico da coordenação.
 * Atende RF21-A11 (specs/007-historico-e-carga-de-dados).
 */
@Schema(description = "Item do histórico de coordenação, aprovado ou entrevista.")
public record HistoricoCoordenacaoItem(
        @Schema(description = "Categoria do item.", example = "ENTREVISTA") String tipo,
        @Schema(description = "Identificador da turma.", example = "12") Long turmaId,
        @Schema(description = "Nome da turma.", example = "DEV-2026-A") String turma,
        @Schema(description = "Identificador do aprendiz.", example = "31") Long aprendizId,
        @Schema(description = "Nome do aprendiz.", example = "Ana Silva") String aprendiz,
        @Schema(description = "Identificador da oportunidade.", example = "8") Long vagaId,
        @Schema(description = "Título da oportunidade.", example = "Aprendiz de Desenvolvimento") String vaga,
        @Schema(description = "Identificador da entrevista, quando aplicável.", example = "19") Long entrevistaId,
        @Schema(description = "Data/hora da entrevista ou do resultado.", example = "2026-11-19T14:00:00-03:00") OffsetDateTime dataHora,
        @Schema(description = "Resultado/status da entrevista, quando aplicável.", example = "APROVADO") String resultado,
        @Schema(description = "Quem conduziu a entrevista (gestor da fábrica), quando aplicável.", example = "Carlos Souza") String entrevistador
) {}
