package com.example.WEG_Selection.indicacao.mapper;

import com.example.WEG_Selection.indicacao.dto.IndicacaoResponseDTO;
import com.example.WEG_Selection.indicacao.model.Indicacao;
import org.springframework.stereotype.Component;

@Component
public class IndicacaoMapper {

    private IndicacaoResponseDTO toResponseDTO(Indicacao indicacao) {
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
