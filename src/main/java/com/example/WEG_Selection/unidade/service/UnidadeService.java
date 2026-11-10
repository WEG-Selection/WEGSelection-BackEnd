package com.example.WEG_Selection.unidade.service;

import com.example.WEG_Selection.unidade.dto.UnidadeResponseDTO;
import com.example.WEG_Selection.unidade.mapper.UnidadeMapper;
import com.example.WEG_Selection.unidade.repository.UnidadeRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Consultas de unidades da WEG.
 *
 * <p>Atende RF03-A1 (specs/001-aprendizes-e-turmas).</p>
 */
@RequiredArgsConstructor
@Service
public class UnidadeService {

    private final UnidadeMapper unidadeMapper;
    private final UnidadeRepository unidadeRepository;

    /**
     * Lista unidades de forma paginada.
     *
     * @param pageable paginação e ordenação
     * @return página de unidades
     */
    @Transactional(readOnly = true)
    public Page<UnidadeResponseDTO> findAll(Pageable pageable){
        return unidadeRepository.findAll(pageable)
                .map(unidadeMapper::toResponse);
    }
}
