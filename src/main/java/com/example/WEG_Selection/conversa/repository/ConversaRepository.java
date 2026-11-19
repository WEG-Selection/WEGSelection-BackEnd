
package com.example.WEG_Selection.conversa.repository;

import com.example.WEG_Selection.conversa.model.Conversa;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;

/**
 * Acesso a dados das conversas ({@code conversa}).
 *
 * <p>As consultas paginadas com filtros de aprendiz, período e competência são
 * montadas por {@link ConversaSpecification} (RF06-A1).</p>
 *
 * <p>Atende RF05-A1, RF06-A1 e RF06-A2 (specs/002-conversas-e-interesses).</p>
 */
@Repository
public interface ConversaRepository extends
        JpaRepository<Conversa, Long>,
        JpaSpecificationExecutor<Conversa> {

    /**
     * Conversas dos aprendizes informados, já com as competências marcadas, para contar
     * as evidências de requisitos comportamentais no matching.
     *
     * <p>Atende a seção 4 da spec 004 (specs/004-matching).</p>
     *
     * @param aprendizIds aprendizes candidatos
     * @return conversas desses aprendizes
     */
    @EntityGraph(attributePaths = "competencias")
    List<Conversa> findByAprendizIdIn(Collection<Long> aprendizIds);
}
