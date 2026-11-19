package com.example.WEG_Selection.compartilhado.historico.repository;

import com.example.WEG_Selection.compartilhado.historico.model.Historico;
import org.springframework.data.repository.Repository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;

/** Consulta registros de histórico em ordem cronológica inversa, sem operações de mutação expostas.
 * Atende RF21-A3 e RF21-A4 (specs/007-historico-e-carga-de-dados).
 */
public interface HistoricoRepository extends Repository<Historico, Long>, HistoricoRepositoryCustom {

    /** Retorna os eventos mais recentes da entidade primeiro.
     * @param entidadeTipo tipo do recurso consultado @param entidadeId identificador do recurso
     * @return eventos em ordem decrescente de data e id
     */
    @Query("SELECT h FROM Historico h WHERE h.entidadeTipo = :tipo AND h.entidadeId = :entidadeId "
            + "ORDER BY h.criadoEm DESC, h.id DESC")
    List<Historico> findByEntidadeTipoAndEntidadeIdOrderByCriadoEmDescIdDesc(
            @Param("tipo") String entidadeTipo, @Param("entidadeId") Long entidadeId);
}
