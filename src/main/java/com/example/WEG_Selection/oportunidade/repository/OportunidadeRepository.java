package com.example.WEG_Selection.oportunidade.repository;

import com.example.WEG_Selection.oportunidade.model.Oportunidade;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * Acesso a dados das oportunidades, incluindo consultas agregadas de vagas para o dashboard.
 *
 * <p>Atende RF10 (specs/003-oportunidades-e-requisitos) e RF20-A1 (specs/006-indicadores).</p>
 */
@Repository
public interface OportunidadeRepository extends
        JpaRepository<Oportunidade, Long>,
        JpaSpecificationExecutor<Oportunidade> {

    /**
     * Lista oportunidades por status.
     *
     * @param status status da oportunidade
     * @return oportunidades com o status informado
     */
    List<Oportunidade> findByStatus(String status);

    /**
     * Soma as vagas das oportunidades com status {@code ABERTA}.
     *
     * @return total de vagas abertas
     */
    @Query("SELECT COALESCE(SUM(o.quantidadeVagas), 0) FROM Oportunidade o WHERE UPPER(o.status) = 'ABERTA'")
    long countVagasAbertas();

    /**
     * Soma as vagas de todas as oportunidades.
     *
     * @return total de vagas cadastradas
     */
    @Query("SELECT COALESCE(SUM(o.quantidadeVagas), 0) FROM Oportunidade o")
    long countVagasTotais();
}
