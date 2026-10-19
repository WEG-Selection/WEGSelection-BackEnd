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

/**
 * Consulta e manutenção de turmas. A leitura expõe coordenador e gestor
 * (RF04-A6); a troca de responsáveis (RF04-A7) ainda não é implementada.
 *
 * <p>Atende RF04-A5 (specs/001-aprendizes-e-turmas).</p>
 */
@Service
@RequiredArgsConstructor
public class TurmaService {

    private final TurmaRepository turmaRepository;
    private final TurmaMapper turmaMapper;

    /**
     * Lista turmas de forma paginada.
     *
     * @param pageable paginação e ordenação
     * @return página de turmas
     */
    @Transactional(readOnly = true)
    public Page<TurmaResponseDTO> findAll(Pageable pageable){
        return turmaRepository.findAll(pageable)
                .map(turmaMapper::toResponse);
    }

    /**
     * Busca uma turma pelo identificador.
     *
     * @param id identificador da turma
     * @return turma encontrada
     * @throws RecursoNaoEncontradoException se a turma não existir
     */
    @Transactional(readOnly = true)
    public TurmaResponseDTO findById(Long id){
        return turmaRepository.findById(id)
                .map(turmaMapper::toResponse)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Turma não encontrada com id: " + id));
    }

    /**
     * Atualiza parcialmente uma turma. Não altera coordenador e gestor
     * (troca de responsáveis é RF04-A7, ainda não implementada).
     *
     * @param id identificador da turma
     * @param request campos a atualizar
     * @return turma atualizada
     * @throws RecursoNaoEncontradoException se a turma não existir
     */
    @Transactional
    public TurmaResponseDTO partialUpdate(Long id, TurmaUpdateRequestDTO request){
        Turma turma = turmaRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Turma não encontrada com o id " + id));

        turma.setCodigo(request.codigo());
        turma.setAprendizes(request.aprendizes());
        turma.setCurso(request.curso());
        turma.setUnidade(request.unidade());
        turma.setStatus(request.status());

        return turmaMapper.toResponse(
                turmaRepository.save(turma)
        );
    }

}
