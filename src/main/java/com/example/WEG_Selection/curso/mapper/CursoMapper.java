package com.example.WEG_Selection.curso.mapper;

import com.example.WEG_Selection.curso.dto.CursoRequestDTO;
import com.example.WEG_Selection.curso.dto.CursoResponseDTO;
import com.example.WEG_Selection.curso.model.Curso;
import com.example.WEG_Selection.disciplina.dto.DisciplinaResponseDTO;
import org.springframework.stereotype.Component;

import java.util.Collections;
import java.util.List;

/**
 * Converte curso entre DTO de entrada/saída e entidade, incluindo a lista resumida de
 * disciplinas na resposta.
 *
 * <p>Atende RF08-A1 e RF08-A2 (specs/003-oportunidades-e-requisitos).</p>
 */
@Component
public class CursoMapper {

    /**
     * Converte os dados de entrada em uma entidade de curso, assumindo {@code ativo}
     * como {@code true} quando ausente.
     *
     * @param request dados do curso; pode ser {@code null}
     * @return entidade correspondente ou {@code null} quando a origem for {@code null}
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
     * Converte uma entidade de curso em DTO de saída, com a lista de disciplinas.
     *
     * @param entity curso de origem; pode ser {@code null}
     * @return DTO correspondente ou {@code null} quando a origem for {@code null}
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