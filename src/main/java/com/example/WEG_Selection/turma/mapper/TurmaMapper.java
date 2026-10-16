package com.example.WEG_Selection.turma.mapper;

import com.example.WEG_Selection.turma.dto.TurmaResponseDTO;
import com.example.WEG_Selection.turma.model.Turma;
import org.springframework.stereotype.Component;

@Component
public class TurmaMapper {

    public TurmaResponseDTO toResponse(Turma entity){
        if (entity == null) {
            return null;
        }

        return TurmaResponseDTO.builder()
                .id(entity.getId())
                .codigo(entity.getCodigo())
                .ano(entity.getAno())
                .curso(entity.getCurso())
                .unidade(entity.getUnidade())
                .gestor(entity.getGestor())
                .coordenador(entity.getCoordenador())
                .aprendizes(entity.getAprendizes())
                .dataInicio(entity.getDataInicio())
                .dataFim(entity.getDataFim())
                .status(entity.getStatus())
                .build();
    }
}
