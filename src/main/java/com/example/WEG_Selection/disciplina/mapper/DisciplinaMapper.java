package com.example.WEG_Selection.disciplina.mapper;

import com.example.WEG_Selection.compartilhado.dto.ResumoDTO;
import com.example.WEG_Selection.disciplina.dto.DisciplinaRequestDTO;
import com.example.WEG_Selection.disciplina.dto.DisciplinaResponseDTO;
import com.example.WEG_Selection.disciplina.model.Disciplina;
import org.springframework.stereotype.Component;

/**
 * Converte disciplinas entre entidade, DTO de entrada e DTO de saída, expondo o
 * curso apenas como id e nome.
 *
 * <p>Atende RF08-A1 (specs/003-oportunidades-e-requisitos).</p>
 */
@Component
public class DisciplinaMapper {

    /**
     * Cria a entidade a partir do DTO de entrada, sem resolver o curso.
     *
     * @param request dados da disciplina
     * @return entidade preenchida ou {@code null} se o DTO for {@code null}
     */
    public Disciplina toEntity(DisciplinaRequestDTO request) {
        if (request == null) {
            return null;
        }

        Disciplina disciplina = new Disciplina();
        disciplina.setNome(request.nome());

        return disciplina;
    }

    /**
     * Converte uma disciplina para o DTO de saída.
     *
     * @param entity disciplina a converter
     * @return DTO da disciplina ou {@code null} se a entidade for {@code null}
     */
    public DisciplinaResponseDTO toResponse(Disciplina entity) {
        if (entity == null) {
            return null;
        }

        ResumoDTO curso = entity.getCurso() != null
                ? new ResumoDTO(entity.getCurso().getId(), entity.getCurso().getNome())
                : null;

        return DisciplinaResponseDTO.builder()
                .id(entity.getId())
                .nome(entity.getNome())
                .curso(curso)
                .build();
    }
}
