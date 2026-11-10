package com.example.WEG_Selection.indicacao.mapper;

import com.example.WEG_Selection.indicacao.dto.IndicacaoResponseDTO;
import com.example.WEG_Selection.indicacao.model.Indicacao;
import org.springframework.stereotype.Component;

/**
 * Converte a entidade {@link Indicacao} no DTO de saída, com os dados básicos do aprendiz.
 *
 * <p>Atende RF14-A1 (specs/005-indicacoes-entrevistas-alocacao).</p>
 */
@Component
public class IndicacaoMapper {

    /**
     * Converte uma indicação para o DTO de saída.
     *
     * @param indicacao indicação a converter
     * @return DTO com os dados da indicação e do aprendiz
     */
    public IndicacaoResponseDTO toResponseDTO(Indicacao indicacao) {
        return new IndicacaoResponseDTO(
                indicacao.getId(),
                indicacao.getOportunidadeId(),
                indicacao.getAprendiz().getId(),
                indicacao.getAprendiz().getNomeCompleto(),
                indicacao.getAprendiz().getMatricula(),
                indicacao.getStatus()
        );
    }
}
