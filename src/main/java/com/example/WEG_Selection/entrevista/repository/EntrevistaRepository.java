package com.example.WEG_Selection.entrevista.repository;

import com.example.WEG_Selection.entrevista.model.Entrevista;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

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
     * @return entrevistas com o status informado
     */
    List<Entrevista> findByStatus(String status);

    /**
     * Lista entrevistas com indicação, responsável pelo agendamento e resultado carregados.
     *
     * @param pageable paginação e ordenação
     * @return página de entrevistas com as associações do resumo carregadas
     */
    @EntityGraph(attributePaths = {"indicacao", "agendadoPor", "resultado", "resultado.registradoPor", "agendadoPor.unidade", "resultado.registradoPor.unidade"})
    Page<Entrevista> findAll(Pageable pageable);

    /**
     * Busca uma entrevista com indicação, responsável pelo agendamento e resultado carregados.
     *
     * @param id identificador da entrevista
     * @return entrevista com as associações do resumo carregadas, se existir
     */
    @EntityGraph(attributePaths = {"indicacao", "agendadoPor", "resultado", "resultado.registradoPor", "agendadoPor.unidade", "resultado.registradoPor.unidade"})
    Optional<Entrevista> findById(Long id);
}
