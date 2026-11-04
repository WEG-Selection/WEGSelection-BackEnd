
package com.example.WEG_Selection.conversa.repository;

import com.example.WEG_Selection.conversa.model.Conversa;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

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
}
