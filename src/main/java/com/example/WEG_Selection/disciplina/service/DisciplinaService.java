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

/**
 * Serviço de consulta e manutenção de disciplinas, resolvendo o curso vinculado a partir
 * do repositório de cursos.
 *
 * <p>Atende RF08-A1 e RF08-A2 (specs/003-oportunidades-e-requisitos).</p>
 */
@Service
@RequiredArgsConstructor
public class DisciplinaService {

    private final DisciplinaRepository disciplinaRepository;
    private final CursoRepository cursoRepository;
    private final DisciplinaMapper disciplinaMapper;

    /**
     * Lista disciplinas de forma paginada, convertendo cada entidade no DTO de saída.
     *
     * @param pageable paginação e ordenação
     * @return página de disciplinas
     */
    @Transactional(readOnly = true)
    public Page<DisciplinaResponseDTO> findAll(Pageable pageable) {
        return disciplinaRepository.findAll(pageable)
                .map(disciplinaMapper::toResponse);
    }

    /**
     * Detalha uma disciplina pelo identificador.
     *
     * @param id identificador da disciplina
     * @return disciplina convertida em DTO
     * @throws RecursoNaoEncontradoException se a disciplina não existir
     */
    @Transactional(readOnly = true)
    public DisciplinaResponseDTO findById(Long id) {
        return disciplinaRepository.findById(id)
                .map(disciplinaMapper::toResponse)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Disciplina não encontrada com id: " + id));
    }

    /**
     * Cria uma disciplina e, quando o id do curso é informado, vincula o curso
     * correspondente.
     *
     * @param request dados da disciplina
     * @return disciplina criada convertida em DTO
     * @throws RecursoNaoEncontradoException se o curso informado não existir
     */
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

    /**
     * Atualiza o nome da disciplina e o curso vinculado; quando o curso não é informado,
     * o vínculo é removido.
     *
     * @param id      identificador da disciplina
     * @param request dados da disciplina
     * @return disciplina atualizada convertida em DTO
     * @throws RecursoNaoEncontradoException se a disciplina ou o curso não existir
     */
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