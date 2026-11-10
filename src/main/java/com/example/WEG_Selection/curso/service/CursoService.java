package com.example.WEG_Selection.curso.service;

import com.example.WEG_Selection.compartilhado.exception.RecursoNaoEncontradoException;
import com.example.WEG_Selection.curso.dto.CursoRequestDTO;
import com.example.WEG_Selection.curso.dto.CursoResponseDTO;
import com.example.WEG_Selection.curso.mapper.CursoMapper;
import com.example.WEG_Selection.curso.model.Curso;
import com.example.WEG_Selection.curso.repository.CursoRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Serviço de consulta e manutenção de cursos, delegando a conversão para DTO ao
 * {@link CursoMapper}.
 *
 * <p>Atende RF08-A1 e RF08-A2 (specs/003-oportunidades-e-requisitos).</p>
 */
@Service
@RequiredArgsConstructor
public class CursoService {

    private final CursoRepository cursoRepository;
    private final CursoMapper cursoMapper;

    /**
     * Lista cursos de forma paginada, convertendo cada entidade no DTO de saída.
     *
     * @param pageable paginação e ordenação
     * @return página de cursos
     */
    @Transactional(readOnly = true)
    public Page<CursoResponseDTO> findAll(Pageable pageable) {
        return cursoRepository.findAll(pageable)
                .map(cursoMapper::toResponse);
    }

    /**
     * Detalha um curso pelo identificador.
     *
     * @param id identificador do curso
     * @return curso convertido em DTO
     * @throws RecursoNaoEncontradoException se o curso não existir
     */
    @Transactional(readOnly = true)
    public CursoResponseDTO findById(Long id) {
        return cursoRepository.findById(id)
                .map(cursoMapper::toResponse)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Curso não encontrado com id: " + id));
    }

    /**
     * Cria um curso; quando o campo {@code ativo} não é informado, assume {@code true}.
     *
     * @param request dados do curso
     * @return curso criado convertido em DTO
     */
    @Transactional
    public CursoResponseDTO create(CursoRequestDTO request) {
        Curso curso = cursoMapper.toEntity(request);
        curso = cursoRepository.save(curso);
        return cursoMapper.toResponse(curso);
    }

    /**
     * Atualiza o nome, a carga horária e, quando informado, o status ativo do curso.
     *
     * @param id      identificador do curso
     * @param request dados do curso
     * @return curso atualizado convertido em DTO
     * @throws RecursoNaoEncontradoException se o curso não existir
     */
    @Transactional
    public CursoResponseDTO update(Long id, CursoRequestDTO request) {
        Curso curso = cursoRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Curso não encontrado com id: " + id));

        curso.setNome(request.nome());
        curso.setCargaHorariaHoras(request.cargaHorariaHoras());
        if (request.ativo() != null) {
            curso.setAtivo(request.ativo());
        }

        curso = cursoRepository.save(curso);
        return cursoMapper.toResponse(curso);
    }
}