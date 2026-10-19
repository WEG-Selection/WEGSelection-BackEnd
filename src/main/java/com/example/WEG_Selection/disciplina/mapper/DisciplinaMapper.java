package com.example.WEG_Selection.disciplina.mapper;

import com.example.WEG_Selection.curso.dto.CursoResponseDTO;
import com.example.WEG_Selection.curso.mapper.CursoMapper;
import com.example.WEG_Selection.disciplina.dto.DisciplinaRequestDTO;
import com.example.WEG_Selection.disciplina.dto.DisciplinaResponseDTO;
import com.example.WEG_Selection.disciplina.model.Disciplina;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class DisciplinaMapper {

    private final CursoMapper cursoMapper;

    public Disciplina toEntity(DisciplinaRequestDTO request) {
        if (request == null) return null;

        Disciplina disciplina = new Disciplina();
        disciplina.setNome(request.nome());

        return disciplina;
    }

    public DisciplinaResponseDTO toResponse(Disciplina entity) {
        if (entity == null) return null;

        CursoResponseDTO cursoDTO = (entity.getCurso() != null)
                ? cursoMapper.toResponse(entity.getCurso())
                : null;

        return DisciplinaResponseDTO.builder()
                .id(entity.getId())
                .nome(entity.getNome())
                .curso(cursoDTO)
                .build();
    }
}