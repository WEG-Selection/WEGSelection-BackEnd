package com.example.WEG_Selection.oportunidade.repository;

import com.example.WEG_Selection.oportunidade.model.Oportunidade;
import com.example.WEG_Selection.oportunidade.model.enums.StatusOportunidade;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * Repositório JPA das oportunidades. Combina as operações de {@link JpaRepository} com a
 * execução de especificações da listagem filtrada.
 *
 * <p>Atende RF10-A1 e RF18 (specs/003-oportunidades-e-requisitos e
 * specs/006-indicadores).</p>
 */
@Repository
public interface OportunidadeRepository extends
        JpaRepository<Oportunidade, Long>,
        JpaSpecificationExecutor<Oportunidade> {

    /**
     * Lista as oportunidades com o status informado (comparação exata).
     *
     * @param statusOportunidade status a filtrar
     * @return oportunidades com o status informado
     */
    List<Oportunidade> findByStatusOportunidade(StatusOportunidade statusOportunidade);

    /**
     * Soma as vagas das oportunidades com status {@code ABERTA}.
     *
     * @return total de vagas abertas, ou zero quando não há oportunidades abertas
     */
    @Query("""
    SELECT COALESCE(SUM(o.quantidadeVagas), 0)
    FROM Oportunidade o
    WHERE o.statusOportunidade = :status
""")
    Long countVagasAbertas(@Param("status") StatusOportunidade status);

    /**
     * Soma as vagas de todas as oportunidades cadastradas.
     *
     * @return total de vagas cadastradas, ou zero quando não há oportunidades
     */
    @Query("SELECT COALESCE(SUM(o.quantidadeVagas), 0) FROM Oportunidade o")
    long countVagasTotais();
}
