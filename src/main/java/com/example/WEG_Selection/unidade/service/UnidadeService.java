package com.example.WEG_Selection.unidade.service;

import com.example.WEG_Selection.unidade.dto.UnidadeResponseDTO;
import com.example.WEG_Selection.unidade.mapper.UnidadeMapper;
import com.example.WEG_Selection.unidade.repository.UnidadeRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable; // Import correto do Spring Data
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@RequiredArgsConstructor
@Service
public class UnidadeService {

    private final UnidadeMapper unidadeMapper;
    private final UnidadeRepository unidadeRepository;

    @Transactional(readOnly = true)
    public Page<UnidadeResponseDTO> findAll(Pageable pageable){
        return unidadeRepository.findAll(pageable)
                .map(unidadeMapper::toResponse);
    }
}