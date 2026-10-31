package com.example.WEG_Selection.indicacao.repository;

import com.example.WEG_Selection.indicacao.model.Indicacao;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * Repositório de {@link Indicacao}. Por ora expõe o CRUD básico necessário à alocação.
 *
 * <p>Atende RF17-A1 (specs/005-indicacoes-entrevistas-alocacao).</p>
 */
@Repository
public interface IndicacaoRepository extends JpaRepository<Indicacao, Long> {
    List<Indicacao> findByOportunidadeId(Long oportunidadeId);
    List<Indicacao> findByAprendizId(Long aprendizId);
    boolean existsByOportunidadeIdAndAprendizId(Long oportunidadeId, Long aprendizId);
}