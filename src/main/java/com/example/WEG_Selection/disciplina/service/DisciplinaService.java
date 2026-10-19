package com.example.WEG_Selection.disciplina.service;

import com.example.WEG_Selection.compartilhado.exception.RecursoNaoEncontradoException;
import com.example.WEG_Selection.curso.model.Curso;
import com.example.WEG_Selection.curso.repository.CursoRepository;
import com.example.WEG_Selection.disciplina.dto.DisciplinaRequestDTO;
import com.example.WEG_Selection.disciplina.dto.DisciplinaResponseDTO;
import com.example.WEG_Selection.disciplina.mapper.DisciplinaMapper;
import com.example.WEG_Selection.disciplina.model.Disciplina;
import com.example.WEG_Selection.disciplina.repository.DisciplinaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class DisciplinaService {

    private final DisciplinaRepository disciplinaRepository;
    private final CursoRepository cursoRepository;
    private final DisciplinaMapper disciplinaMapper;

    @Transactional(readOnly = true)
    public Page<DisciplinaResponseDTO> findAll(Pageable pageable) {
        return disciplinaRepository.findAll(pageable)
                .map(disciplinaMapper::toResponse);
    }

    @Transactional(readOnly = true)
    public DisciplinaResponseDTO findById(Long id) {
        return disciplinaRepository.findById(id)
                .map(disciplinaMapper::toResponse)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Disciplina não encontrada com id: " + id));
    }

    @Transactional
    public DisciplinaResponseDTO create(DisciplinaRequestDTO request) {
        Disciplina disciplina = disciplinaMapper.toEntity(request);

        if (request.curso() != null && request.curso().id() != null) {
            Curso curso = cursoRepository.findById(request.curso().id())
                    .orElseThrow(() -> new RecursoNaoEncontradoException("Curso não encontrado com id: " + request.curso().id()));
            disciplina.setCurso(curso);
        }

        disciplina = disciplinaRepository.save(disciplina);
        return disciplinaMapper.toResponse(disciplina);
    }

    @Transactional
    public DisciplinaResponseDTO update(Long id, DisciplinaRequestDTO request) {
        Disciplina disciplina = disciplinaRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Disciplina não encontrada com id: " + id));

        disciplina.setNome(request.nome());

        if (request.curso() != null && request.curso().id() != null) {
            Curso curso = cursoRepository.findById(request.curso().id())
                    .orElseThrow(() -> new RecursoNaoEncontradoException("Curso não encontrado com id: " + request.curso().id()));
            disciplina.setCurso(curso);
        } else {
            disciplina.setCurso(null);
        }

        disciplina = disciplinaRepository.save(disciplina);
        return disciplinaMapper.toResponse(disciplina);
    }
}