package com.example.WEG_Selection.turma.service;

import com.example.WEG_Selection.aprendiz.dto.AprendizInTurmaDTO;
import com.example.WEG_Selection.compartilhado.escopo.service.EscopoService;
import com.example.WEG_Selection.compartilhado.exception.ForaDoEscopoException;
import com.example.WEG_Selection.compartilhado.exception.RecursoNaoEncontradoException;
import com.example.WEG_Selection.compartilhado.exception.RequisicaoInvalidaException;
import com.example.WEG_Selection.turma.dto.TurmaResumo;
import com.example.WEG_Selection.turma.dto.TurmaUpdateRequestDTO;
import com.example.WEG_Selection.turma.dto.TurnoResponseDTO;
import com.example.WEG_Selection.turma.mapper.TurmaMapper;
import com.example.WEG_Selection.turma.model.Turma;
import com.example.WEG_Selection.turma.model.enums.Turno;
import com.example.WEG_Selection.turma.repository.TurmaRepository;
import com.example.WEG_Selection.usuario.model.Usuario;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.example.WEG_Selection.aprendiz.model.Aprendiz;
import com.example.WEG_Selection.compartilhado.dto.ResumoDTO;
import java.util.Comparator;

import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;

/**
 * Consulta e manutenção de turmas. A leitura expõe coordenador e gestor
 * (RF04-A6); a troca de responsáveis (RF04-A7) ainda não é implementada.
 * A listagem aceita os filtros turno, dataDe e dataAte combinados com E
 * (RF04-A10/RF04-A12), com validação de período (RF04-A13), e aplica o escopo
 * do usuário (constituição, regra 2).
 *
 * <p>Atende RF04-A5, RF04-A10, RF04-A12, RF04-A13 e RF04-A14
 * (specs/001-aprendizes-e-turmas).</p>
 */
@Service
@RequiredArgsConstructor
public class TurmaService {

    private final TurmaRepository turmaRepository;
    private final TurmaMapper turmaMapper;
    private final EscopoService escopoService;

    /**
     * Lista turmas de forma paginada, aplicando os filtros opcionais combinados com E
     * e restringindo o resultado ao escopo do usuário autenticado.
     *
     * @param usuario  usuário autenticado; {@code null} resulta em página vazia
     * @param turno    turno da turma ou {@code null} para qualquer
     * @param dataDe   início do período (AAAA-MM-DD) ou {@code null}
     * @param dataAte  fim do período (AAAA-MM-DD) ou {@code null}
     * @param pageable paginação e ordenação
     * @return página de turmas que atendem aos filtros e ao escopo
     * @throws RequisicaoInvalidaException se {@code dataDe} for posterior a {@code dataAte} (RF04-A13)
     */
    @Transactional(readOnly = true)
    public Page<TurmaResumo> findAll(Usuario usuario, Turno turno, LocalDate dataDe, LocalDate dataAte,
                                     Pageable pageable) {
        if (dataDe != null && dataAte != null && dataDe.isAfter(dataAte)) {
            throw new RequisicaoInvalidaException("O parâmetro dataDe não pode ser posterior ao parâmetro dataAte.");
        }

        boolean acessoTotal = escopoService.acessoTotal(usuario);
        Long coordenadorId = usuario == null ? null : usuario.getId();

        return turmaRepository.buscarNoEscopo(coordenadorId, acessoTotal, turno, dataDe, dataAte, pageable)
                .map(turmaMapper::toResumo);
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
     * Busca uma turma pelo identificador, exigindo que ela esteja no escopo do usuário.
     *
     * @param usuario usuário autenticado
     * @param id      identificador da turma
     * @return turma encontrada
     * @throws RecursoNaoEncontradoException se a turma não existir
     * @throws ForaDoEscopoException se a turma estiver fora do escopo do usuário
     */
    @Transactional(readOnly = true)
    public TurmaResumo findById(Usuario usuario, Long id) {
        Turma turma = turmaRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Turma não encontrada com id: " + id));

        escopoService.exigirTurmaNoEscopo(usuario, turma);

        return turmaMapper.toResumo(turma);
    }
    /**
     * Lista os aprendizes vinculados a uma turma, em ordem alfabética, exigindo que a turma
     * esteja no escopo do usuário.
     *
     * @param usuario usuário autenticado
     * @param id      identificador da turma
     * @return aprendizes da turma como id e nome
     * @throws RecursoNaoEncontradoException se a turma não existir
     * @throws ForaDoEscopoException se a turma estiver fora do escopo do usuário
     */
    @Transactional(readOnly = true)
    public List<AprendizInTurmaDTO> findAprendizesByTurmaId(Usuario usuario, Long id) {
        Turma turma = turmaRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Turma não encontrada com id: " + id));

        escopoService.exigirTurmaNoEscopo(usuario, turma);

        return turma.getAprendizes().stream()
                .sorted(Comparator.comparing(Aprendiz::getNomeCompleto, String.CASE_INSENSITIVE_ORDER))
                .map(a -> new AprendizInTurmaDTO(a.getId(), a.getMatricula(), a.getNomeCompleto()))
                .toList();
    }

    /**
     * Atualiza parcialmente uma turma. Não altera coordenador e gestor
     * (troca de responsáveis é RF04-A7, ainda não implementada).
     *
     * @param usuario usuário autenticado
     * @param id      identificador da turma
     * @param request campos a atualizar
     * @return turma atualizada
     * @throws RecursoNaoEncontradoException se a turma não existir
     * @throws ForaDoEscopoException se a turma estiver fora do escopo do usuário
     */
    @Transactional
    public TurmaResumo partialUpdate(Usuario usuario, Long id, TurmaUpdateRequestDTO request) {
        Turma turma = turmaRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Turma não encontrada com o id " + id));

        escopoService.exigirTurmaNoEscopo(usuario, turma);

        turma.setCodigo(request.codigo());
        turma.setAprendizes(request.aprendizes());
        turma.setCurso(request.curso());
        turma.setUnidade(request.unidade());
        turma.setStatus(request.status());

        return turmaMapper.toResumo(
                turmaRepository.save(turma)
        );
    }

}
