package com.example.WEG_Selection.conversa.repository;

import com.example.WEG_Selection.conversa.model.CompetenciaTag;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;

/**
 * Acesso a dados do catálogo de competências ({@code competencia_tag}), mantido
 * pelo time e carregado por migração (RF05-A9).
 *
 * <p>Atende RF05-A2, RF05-A6 e RF05-A8 (specs/002-conversas-e-interesses).</p>
 */
@Repository
public interface CompetenciaTagRepository extends JpaRepository<CompetenciaTag, Long> {

    /**
     * Lista as competências ativas do catálogo, em ordem alfabética (RF05-A6).
     *
     * @return lista de competências ativas
     */
    List<CompetenciaTag> findAllByAtivoTrueOrderByNomeAsc();

    /**
     * Busca as competências ativas de um conjunto de ids.
     *
     * <p>Usado para validar as competências marcadas numa conversa nova:
     * competência inexistente ou inativa fica de fora do resultado e, portanto,
     * é rejeitada com {@code 400} (RF05-A2 e RF05-A8).</p>
     *
     * @param ids ids informados na requisição
     * @return competências ativas entre os ids informados
     */
    List<CompetenciaTag> findAllByIdInAndAtivoTrueOrderByNomeAsc(Collection<Long> ids);
}
