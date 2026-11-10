package com.example.WEG_Selection.entrevista.repository;

import com.example.WEG_Selection.entrevista.model.ResultadoEntrevista;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

/**
 * Repositório de resultados de entrevista, com busca pelo identificador da entrevista.
 *
 * <p>Atende RF16-A3 (specs/005-indicacoes-entrevistas-alocacao).</p>
 */
@Repository
public interface ResultadoEntrevistaRepository extends JpaRepository<ResultadoEntrevista, Long> {

    /**
     * Busca o resultado vinculado a uma entrevista.
     *
     * @param entrevistaId identificador da entrevista
     * @return resultado encontrado, se existir
     */
    Optional<ResultadoEntrevista> findByEntrevistaId(Long entrevistaId);
}