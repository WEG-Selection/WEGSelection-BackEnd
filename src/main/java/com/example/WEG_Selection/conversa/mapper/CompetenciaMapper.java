package com.example.WEG_Selection.conversa.mapper;

import com.example.WEG_Selection.conversa.dto.CompetenciaResponseDTO;
import com.example.WEG_Selection.conversa.model.CompetenciaTag;
import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.Comparator;
import java.util.List;

/**
 * Conversão das competências do catálogo nos DTOs da API.
 *
 * <p>Atende RF05-A6 (specs/002-conversas-e-interesses).</p>
 */
@Component
public class CompetenciaMapper {

    /**
     * Converte uma competência do catálogo no DTO correspondente.
     *
     * @param competencia competência do catálogo
     * @return DTO da competência
     */
    public CompetenciaResponseDTO toResponse(CompetenciaTag competencia) {
        if (competencia == null) {
            return null;
        }
        return new CompetenciaResponseDTO(
                competencia.getId(),
                competencia.getNome(),
                competencia.getSinonimos() == null ? List.of() : List.of(competencia.getSinonimos()));
    }

    /**
     * Converte um conjunto de competências em DTOs, ordenados por nome.
     *
     * @param competencias competências do catálogo, ou {@code null}
     * @return lista de DTOs (vazia quando não há competências)
     */
    public List<CompetenciaResponseDTO> toRespostas(Collection<CompetenciaTag> competencias) {
        if (competencias == null) {
            return List.of();
        }

        return competencias.stream()
                .map(this::toResponse)
                .sorted(Comparator.comparing(CompetenciaResponseDTO::nome))
                .toList();
    }
}
