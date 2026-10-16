package com.example.WEG_Selection.turma.service;

import com.example.WEG_Selection.compartilhado.exception.RecursoNaoEncontradoException;
import com.example.WEG_Selection.turma.dto.TurmaResponseDTO;
import com.example.WEG_Selection.turma.dto.TurmaUpdateRequestDTO;
import com.example.WEG_Selection.turma.mapper.TurmaMapper;
import com.example.WEG_Selection.turma.model.Turma;
import com.example.WEG_Selection.turma.repository.TurmaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class TurmaService {

    private final TurmaRepository turmaRepository;
    private final TurmaMapper turmaMapper;

    @Transactional(readOnly = true)
    public Page<TurmaResponseDTO> findAll(Pageable pageable){
        return turmaRepository.findAll(pageable)
                .map(turmaMapper::toResponse);
    }

    @Transactional(readOnly = true)
    public TurmaResponseDTO findById(Long id){
        return turmaRepository.findById(id)
                .map(turmaMapper::toResponse)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Turma não encontrada com id: " + id));
    }

    public TurmaResponseDTO partialUpdate(Long id, TurmaUpdateRequestDTO request){
        Turma turma = turmaRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Turma não encontrada com o id " + id));

        turma.setCodigo(request.codigo());
        turma.setCoordenador(request.coordenador());
        turma.setAprendizes(request.aprendizes());
        turma.setCurso(request.curso());
        turma.setGestor(request.gestor());
        turma.setUnidade(request.unidade());
        turma.setStatus(request.status());

        return turmaMapper.toResponse(
                turmaRepository.save(turma)
        );
    }

}
