package com.example.WEG_Selection.alocacao.repository;

import com.example.WEG_Selection.alocacao.model.Alocacao;
import com.example.WEG_Selection.alocacao.model.enums.StatusAlocacao;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.Optional;
import java.util.Set;

@Repository
public interface AlocacaoRepository extends JpaRepository<Alocacao, Long> {

    boolean existsByIndicacaoId(Long indicacaoId);

    /**
     * Alocação de uma indicação, usada no detalhe do aprovado (RF15-A4).
     *
     * @param indicacaoId id da indicação
     * @return a alocação, se existir
     */
    Optional<Alocacao> findByIndicacaoId(Long indicacaoId);

    /**
     * Entre as indicações informadas, quais já têm alocação (lista de aprovados, RF15-A4).
     *
     * @param indicacaoIds ids das indicações
     * @return ids das indicações com alocação
     */
    @Query("SELECT al.indicacao.id FROM Alocacao al WHERE al.indicacao.id IN :indicacaoIds")
    Set<Long> findIndicacaoIdsAlocadas(@Param("indicacaoIds") Collection<Long> indicacaoIds);

    /**
     * Aprendizes com alocação no status informado; com {@code ATIVA}, são os "alocados" do
     * painel (spec 006, seção 3).
     *
     * @param status status da alocação
     * @return ids dos aprendizes
     */
    @Query("SELECT DISTINCT al.indicacao.aprendiz.id FROM Alocacao al WHERE al.status = :status")
    Set<Long> findAprendizIdsComAlocacao(@Param("status") StatusAlocacao status);
}
