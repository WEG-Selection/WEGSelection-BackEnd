package com.example.WEG_Selection.entrevista.repository;

import com.example.WEG_Selection.entrevista.model.Entrevista;
import com.example.WEG_Selection.entrevista.model.enums.StatusEntrevista;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

/**
 * Acesso a dados das entrevistas. As associações usadas na resposta são carregadas
 * junto, evitando N+1.
 *
 * <p>Atende RF15 (specs/005-indicacoes-entrevistas-alocacao).</p>
 */
@Repository
public interface EntrevistaRepository extends JpaRepository<Entrevista, Long> {

    /**
     * Lista entrevistas de uma indicação.
     *
     * @param indicacaoId id da indicação
     * @return entrevistas da indicação
     */
    List<Entrevista> findByIndicacaoId(Long indicacaoId);

    /**
     * Lista entrevistas por status.
     *
     * @param status status da entrevista
     * @return entrevistas com o status informado (RF16-A2)
     */
    List<Entrevista> findByStatus(StatusEntrevista status);

    /**
     * Lista entrevistas com indicação, responsável pelo agendamento e resultado carregados.
     *
     * @param pageable paginação e ordenação
     * @return página de entrevistas com as associações do resumo carregadas
     */
    @EntityGraph(attributePaths = {"indicacao", "agendadoPor", "resultado", "resultado.registradoPor", "agendadoPor.unidade", "resultado.registradoPor.unidade"})
    Page<Entrevista> findAll(Pageable pageable);

    /** Busca entrevistas dentro do escopo de turmas, ordenadas cronologicamente pelo servidor.
     * @param turmaIds turmas que o usuário pode consultar
     * @param turmaId filtro opcional de turma
     * @return entrevistas do escopo com resultado e turma carregados
     */
    @EntityGraph(attributePaths = {"indicacao", "indicacao.aprendiz", "indicacao.aprendiz.turma", "resultado"})
    @Query("SELECT e FROM Entrevista e JOIN e.indicacao i JOIN i.aprendiz a "
            + "WHERE a.turma.id IN :turmaIds AND (:turmaId IS NULL OR a.turma.id = :turmaId) "
            + "ORDER BY COALESCE(e.resultado.registradoEm, e.dataHora) DESC, e.id DESC")
    List<Entrevista> buscarHistoricoCoordenacao(@Param("turmaIds") List<Long> turmaIds,
            @Param("turmaId") Long turmaId);

    /**
     * Busca uma entrevista com indicação, responsável pelo agendamento e resultado carregados.
     *
     * @param id identificador da entrevista
     * @return entrevista com as associações do resumo carregadas, se existir
     */
    @EntityGraph(attributePaths = {"indicacao", "agendadoPor", "resultado", "resultado.registradoPor", "agendadoPor.unidade", "resultado.registradoPor.unidade"})
    Optional<Entrevista> findById(Long id);

    /**
     * Entrevistas das indicações informadas (histórico do aprendiz, RF22-A4,
     * specs/008-aprendizes-do-autor-do-processo).
     *
     * @param indicacaoIds ids das indicações
     * @return entrevistas dessas indicações
     */
    List<Entrevista> findByIndicacaoIdIn(java.util.Collection<Long> indicacaoIds);
}
