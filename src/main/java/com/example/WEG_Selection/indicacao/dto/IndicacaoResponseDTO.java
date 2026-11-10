package com.example.WEG_Selection.indicacao.dto;

import com.example.WEG_Selection.indicacao.model.enums.StatusIndicacao;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * Representação de saída de uma indicação, com os dados básicos do aprendiz.
 *
 * <p>Atende RF14-A1 e RF15-A1 (specs/005-indicacoes-entrevistas-alocacao).</p>
 */
@Schema(name = "Indicacao", description = "Indicação de um aprendiz para uma oportunidade.")
public record IndicacaoResponseDTO(

        @Schema(description = "Identificador da indicação.", example = "5")
        Long id,

        @Schema(description = "Identificador da oportunidade.", example = "10")
        Long oportunidadeId,

        @Schema(description = "Identificador do aprendiz.", example = "201")
        Long aprendizId,

        @Schema(description = "Nome completo do aprendiz.", example = "Maria Silva Souza")
        String nomeAprendiz,

        @Schema(description = "Matrícula do aprendiz.", example = "20260001")
        String matriculaAprendiz,

        @Schema(description = "Status atual da indicação.", example = "INDICADA")
        StatusIndicacao status
) {}
