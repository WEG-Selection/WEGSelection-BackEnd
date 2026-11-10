package com.example.WEG_Selection.curso.mapper;

import com.example.WEG_Selection.curso.dto.CursoRequestDTO;
import com.example.WEG_Selection.curso.dto.CursoResponseDTO;
import com.example.WEG_Selection.curso.model.Curso;
import com.example.WEG_Selection.disciplina.dto.DisciplinaResponseDTO;
import org.springframework.stereotype.Component;

import java.util.Collections;
import java.util.List;

/**
 * Converte cursos entre entidade, DTO de entrada e DTO de saída, expondo as disciplinas
 * sem o curso para evitar ciclo de serialização.
 *
 * <p>Atende RF08-A1 e RF08-A2 (specs/003-oportunidades-e-requisitos).</p>
 */
@Component
public class CursoMapper {

    /**
     * Cria a entidade a partir do DTO de entrada.
     *
     * @param request dados do curso
     * @return entidade preenchida ou {@code null} se o DTO for {@code null}
     */
    public Curso toEntity(CursoRequestDTO request) {
        if (request == null) return null;

        Curso curso = new Curso();
        curso.setNome(request.nome());
        curso.setCargaHorariaHoras(request.cargaHorariaHoras());
        curso.setAtivo(request.ativo() != null ? request.ativo() : true);

        return curso;
    }

    /**
     * Converte um curso para o DTO de saída, incluindo suas disciplinas.
     *
     * @param entity curso a converter
     * @return DTO do curso ou {@code null} se a entidade for {@code null}
     */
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