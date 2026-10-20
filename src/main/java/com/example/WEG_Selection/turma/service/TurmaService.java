package com.example.WEG_Selection.turma.service;

import com.example.WEG_Selection.compartilhado.exception.RecursoNaoEncontradoException;
import com.example.WEG_Selection.compartilhado.exception.RequisicaoInvalidaException;
import com.example.WEG_Selection.turma.dto.TurmaResponseDTO;
import com.example.WEG_Selection.turma.dto.TurmaUpdateRequestDTO;
import com.example.WEG_Selection.turma.dto.TurnoResponseDTO;
import com.example.WEG_Selection.turma.mapper.TurmaMapper;
import com.example.WEG_Selection.turma.model.Turma;
import com.example.WEG_Selection.turma.model.enums.Turno;
import com.example.WEG_Selection.turma.repository.TurmaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;

/**
 * Consulta e manutenção de turmas. A leitura expõe coordenador e gestor
 * (RF04-A6); a troca de responsáveis (RF04-A7) ainda não é implementada.
 * A listagem aceita os filtros turno, dataDe e dataAte combinados com E
 * (RF04-A10/RF04-A12), com validação de período (RF04-A13).
 *
 * <p>Atende RF04-A5, RF04-A10, RF04-A12 e RF04-A13 (specs/001-aprendizes-e-turmas).</p>
 */
@Service
@RequiredArgsConstructor
public class TurmaService {

    private final TurmaRepository turmaRepository;
    private final TurmaMapper turmaMapper;

    /**
     * Lista turmas de forma paginada, aplicando os filtros opcionais combinados com E.
     *
     * @param turno    turno da turma ou {@code null} para qualquer
     * @param dataDe   início do período (AAAA-MM-DD) ou {@code null}
     * @param dataAte  fim do período (AAAA-MM-DD) ou {@code null}
     * @param pageable paginação e ordenação
     * @return página de turmas que atendem aos filtros
     * @throws RequisicaoInvalidaException se {@code dataDe} for posterior a {@code dataAte} (RF04-A13)
     */
    @Transactional(readOnly = true)
    public Page<TurmaResponseDTO> findAll(Turno turno, LocalDate dataDe, LocalDate dataAte, Pageable pageable){
        if (dataDe != null && dataAte != null && dataDe.isAfter(dataAte)) {
            throw new RequisicaoInvalidaException("O parâmetro dataDe não pode ser posterior ao parâmetro dataAte.");
        }

        return turmaRepository.buscar(turno, dataDe, dataAte, pageable)
                .map(turmaMapper::toResponse);
    }

    /**
     * Devolve o catálogo de turnos com valor e rótulo de exibição
     * (RF04-A13: "Manhã/Tarde" e "Tarde/Noite").
     *
     * @return lista com os dois turnos previstos e seus rótulos
     */
    public List<TurnoResponseDTO> findTurnos() {
        return Arrays.stream(Turno.values())
                .map(TurnoResponseDTO::de)
                .toList();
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
