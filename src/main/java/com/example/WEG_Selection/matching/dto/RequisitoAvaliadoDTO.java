package com.example.WEG_Selection.matching.dto;

import com.example.WEG_Selection.matching.model.enums.StatusRequisito;
import com.example.WEG_Selection.oportunidade.model.enums.TipoRequisito;
import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

/**
 * Como um aprendiz se saiu num requisito da vaga.
 *
 * <p>Atende RF12-A3, RF12-A7 e RF12-A9 (specs/004-matching).</p>
 *
 * @param requisitoId id do requisito
 * @param descricao   texto do requisito
 * @param tipo        técnico ou comportamental
 * @param obrigatorio se o requisito é obrigatório
 * @param status      situação do aprendiz no requisito
 * @param detalhe     explicação curta, ex.: "Programação Back-End 9,9 · Banco de Dados 9,7"
 * @param evidencias  conversas que evidenciam um requisito comportamental
 * @param trechos     trechos dessas conversas, só para quem tem {@code CONVERSA_VISUALIZAR}
 */
@Schema(name = "RequisitoAvaliado", description = "Situação do aprendiz num requisito da vaga.")
public record RequisitoAvaliadoDTO(
        @Schema(description = "Id do requisito.", example = "4")
        Long requisitoId,
        @Schema(description = "Texto do requisito.", example = "Programação Back-End")
        String descricao,
        @Schema(description = "Tipo do requisito.", example = "TECNICO")
        TipoRequisito tipo,
        @Schema(description = "Se o requisito é obrigatório.", example = "true")
        boolean obrigatorio,
        @Schema(description = "Situação: ATENDE, NAO_ATENDE, SEM_NOTA ou SEM_REGISTRO.", example = "ATENDE")
        StatusRequisito status,
        @Schema(description = "Explicação curta.", example = "Programação Back-End 9,9 · mínimo 7,0")
        String detalhe,
        @Schema(description = "Conversas com evidência (só requisito comportamental).", example = "2", nullable = true)
        Integer evidencias,
        @Schema(description = "Trechos de conversa; só aparecem com CONVERSA_VISUALIZAR (RF12-A9).")
        List<String> trechos
) {}
