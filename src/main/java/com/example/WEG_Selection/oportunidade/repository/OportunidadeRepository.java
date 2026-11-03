
package com.example.WEG_Selection.oportunidade.repository;

import com.example.WEG_Selection.oportunidade.model.Oportunidade;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface OportunidadeRepository extends
        JpaRepository<Oportunidade, Long>,
        JpaSpecificationExecutor<Oportunidade> {

    List<Oportunidade> findByStatus(String status);

    @Query("SELECT COALESCE(SUM(o.quantidadeVagas), 0) FROM Oportunidade o WHERE UPPER(o.status) = 'ABERTA'")
    long countVagasAbertas();

    @Query("SELECT COALESCE(SUM(o.quantidadeVagas), 0) FROM Oportunidade o")
    long countVagasTotais();
}
