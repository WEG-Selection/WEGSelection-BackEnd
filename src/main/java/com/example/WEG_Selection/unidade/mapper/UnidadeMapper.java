package com.example.WEG_Selection.unidade.mapper;

import com.example.WEG_Selection.unidade.dto.UnidadeResponseDTO;
import com.example.WEG_Selection.unidade.model.Unidade;
import org.springframework.stereotype.Component;

/**
 * Converte a entidade {@link Unidade} no DTO de saída, sem expor coleções de
 * usuários ou turmas.
 *
 * <p>Atende RF03-A1 (specs/001-aprendizes-e-turmas).</p>
 */
@Component
public class UnidadeMapper {

    /**
     * Converte uma unidade para o DTO de saída.
     *
     * @param entity unidade a converter
     * @return DTO da unidade ou {@code null} se a entidade for {@code null}
     */
    public UnidadeResponseDTO toResponse(Unidade entity) {
        if (entity == null) {
            return null;
        }

        return UnidadeResponseDTO.builder()
                .id(entity.getId())
                .nome(entity.getNome())
                .sigla(entity.getSigla())
                .cidade(entity.getCidade())
                .estado(entity.getEstado())
                .ativo(entity.getAtivo())
                .build();
    }
}
