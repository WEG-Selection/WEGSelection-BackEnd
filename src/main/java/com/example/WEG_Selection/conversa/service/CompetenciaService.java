package com.example.WEG_Selection.conversa.service;

import com.example.WEG_Selection.conversa.dto.CompetenciaResponseDTO;
import com.example.WEG_Selection.conversa.mapper.CompetenciaMapper;
import com.example.WEG_Selection.conversa.repository.CompetenciaTagRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Consulta do catálogo fixo de competências (tags).
 *
 * <p>Somente as competências ativas são devolvidas: as inativas não podem ser
 * usadas em conversas novas (RF05-A8), mas continuam visíveis nas conversas
 * antigas. O catálogo é carregado por migração e não tem endpoint de cadastro
 * (RF05-A9).</p>
 *
 * <p>Atende RF05-A6 e RF05-A8 (specs/002-conversas-e-interesses).</p>
 */
@Service
@RequiredArgsConstructor
public class CompetenciaService {

    private final CompetenciaTagRepository competenciaTagRepository;
    private final CompetenciaMapper competenciaMapper;

    /**
     * Lista as competências ativas do catálogo, em ordem alfabética.
     *
     * @return lista das competências ativas
     */
    @Transactional(readOnly = true)
    public List<CompetenciaResponseDTO> listarAtivas() {
        return competenciaMapper.toRespostas(competenciaTagRepository.findAllByAtivoTrueOrderByNomeAsc());
    }
}
