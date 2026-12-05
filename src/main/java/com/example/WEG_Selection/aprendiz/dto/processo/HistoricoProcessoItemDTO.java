package com.example.WEG_Selection.aprendiz.dto.processo;

import com.example.WEG_Selection.entrevista.model.enums.StatusEntrevista;
import com.example.WEG_Selection.indicacao.model.enums.StatusIndicacao;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.OffsetDateTime;

/**
 * Um passo do aprendiz no processo: uma indicação para uma oportunidade e, se houver, a
 * entrevista dela. Atende RF22-A4 (specs/008-aprendizes-do-autor-do-processo).
 *
 * @param indicacaoId        id da indicação
 * @param oportunidadeId     id da oportunidade
 * @param oportunidade       título da oportunidade
 * @param area               área de atuação da oportunidade
 * @param statusIndicacao    status da indicação
 * @param indicadaEm         quando a indicação foi feita
 * @param entrevistaId       id da entrevista, se houver
 * @param entrevistaDataHora data e hora da entrevista, se houver
 * @param entrevistaStatus   status da entrevista, se houver
 */
@Schema(description = "Indicação do aprendiz e a entrevista dela, quando houver")
public record HistoricoProcessoItemDTO(
        @Schema(description = "Id da indicação", example = "12")
        Long indicacaoId,
        @Schema(description = "Id da oportunidade", example = "4")
        Long oportunidadeId,
        @Schema(description = "Título da oportunidade", example = "Desenvolvedor Back-end")
        String oportunidade,
        @Schema(description = "Área de atuação da oportunidade", example = "TI")
        String area,
        @Schema(description = "Status da indicação", example = "EM_ENTREVISTA")
        StatusIndicacao statusIndicacao,
        @Schema(description = "Quando a indicação foi feita", example = "2026-12-01T10:00:00-03:00")
        OffsetDateTime indicadaEm,
        @Schema(description = "Id da entrevista, se houver", example = "7")
        Long entrevistaId,
        @Schema(description = "Data e hora da entrevista, se houver", example = "2026-12-10T14:00:00-03:00")
        OffsetDateTime entrevistaDataHora,
        @Schema(description = "Status da entrevista, se houver", example = "AGENDADA")
        StatusEntrevista entrevistaStatus
) {
}
