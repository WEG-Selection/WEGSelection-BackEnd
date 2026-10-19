package com.example.WEG_Selection.curso.mapper;

import com.example.WEG_Selection.curso.dto.CursoRequestDTO;
import com.example.WEG_Selection.curso.dto.CursoResponseDTO;
import com.example.WEG_Selection.curso.model.Curso;
import com.example.WEG_Selection.disciplina.dto.DisciplinaResponseDTO;
import org.springframework.stereotype.Component;

import java.util.Collections;
import java.util.List;

@Component
public class CursoMapper {

    public Curso toEntity(CursoRequestDTO request) {
        if (request == null) return null;

        Curso curso = new Curso();
        curso.setNome(request.nome());
        curso.setCargaHorariaHoras(request.cargaHorariaHoras());
        curso.setAtivo(request.ativo() != null ? request.ativo() : true);

        return curso;
    }

    public CursoResponseDTO toResponse(Curso entity) {
        if (entity == null) return null;

        List<DisciplinaResponseDTO> disciplinasDTO = (entity.getDisciplinas() != null)
                ? entity.getDisciplinas().stream()
                .map(d -> DisciplinaResponseDTO.builder()
                        .id(d.getId())
                        .nome(d.getNome())
                        .build())
                .toList()
                : Collections.emptyList();

        return CursoResponseDTO.builder()
                .id(entity.getId())
                .nome(entity.getNome())
                .cargaHorariaHoras(entity.getCargaHorariaHoras())
                .ativo(entity.getAtivo())
                .disciplinas(disciplinasDTO)
                .build();
    }
}