package com.example.WEG_Selection.alocacao.repository;

import com.example.WEG_Selection.alocacao.model.Alocacao;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

/**
 * Repositório de {@link Alocacao}.
 *
 * <p>Atende RF17-A1 (uma alocação por indicação) e RF17-A2 (specs/005-indicacoes-entrevistas-alocacao).</p>
 */
@Repository
public interface AlocacaoRepository extends JpaRepository<Alocacao, Long> {

    /**
     * Informa se a indicação já possui alocação (uma por indicação — RF17-A1).
     *
     * @param indicacaoId id da indicação
     * @return {@code true} se já existir alocação para a indicação
     */
    boolean existsByIndicacaoId(Long indicacaoId);
}
