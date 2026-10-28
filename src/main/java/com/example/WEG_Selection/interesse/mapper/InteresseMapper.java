package com.example.WEG_Selection.interesse.mapper;

import com.example.WEG_Selection.interesse.dto.InteresseRequestDTO;
import com.example.WEG_Selection.interesse.dto.InteresseResponseDTO;
import com.example.WEG_Selection.interesse.model.Interesse;
import lombok.Builder;
import org.springframework.stereotype.Component;

@Component

public class InteresseMapper {

    public Interesse toEntity(InteresseRequestDTO dto){
        Interesse area = new Interesse();
        area.setNome(dto.getNome());
        area.setDescricao(dto.getDescricao());
        area.setAtivo(true);

        return area;
    }
    public void updateEntity(Interesse area, InteresseRequestDTO dto){
        area.setNome(dto.getNome());
        area.setDescricao(dto.getDescricao());
    }
    public InteresseResponseDTO toResponseDTO(Interesse area){
        return InteresseResponseDTO.builder()
                .id(area.getId())
                .nome(area.getNome())
                .descricao(area.getDescricao())
                .ativo(area.isAtivo())
                .build();
    }
}
