package com.example.WEG_Selection.unidade.mapper;

import com.example.WEG_Selection.unidade.dto.UnidadeResponseDTO;
import com.example.WEG_Selection.unidade.model.Unidade;
import org.springframework.stereotype.Component;

@Component
public class UnidadeMapper {

    public UnidadeResponseDTO toResponse(Unidade entity){
        if (entity == null){
            return null;
        }

        return UnidadeResponseDTO.builder()
                .id(entity.getId())
                .nome(entity.getNome())
                .sigla(entity.getSigla())
                .cidade(entity.getCidade())
                .estado(entity.getEstado())
                .ativo(entity.getAtivo())
                .usuarios(entity.getUsuarios())
                .turmas(entity.getTurmas())
                .build();
    }
}
