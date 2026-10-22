package com.example.WEG_Selection.conversa.repository;

import com.example.WEG_Selection.conversa.model.Conversa;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.OffsetDateTime;

/**
 * Acesso a dados das conversas, incluindo a listagem paginada e filtrada do
 * histórico de um aprendiz.
 *
 * <p>A ordenação mais recentes primeiro é definida pelo serviço, que monta a
 * {@link Pageable} com {@code dataConversa} decrescente (RF06-A1).</p>
 *
 * <p>Atende RF05-A1 e RF06-A1 (specs/002-conversas-e-interesses).</p>
 */
@Repository
public interface ConversaRepository extends JpaRepository<Conversa, Long> {

    /**
     * Lista as conversas de um aprendiz, mais recentes primeiro, com os filtros
     * opcionais de período ({@code de}, {@code ate}) e de competência
     * ({@code competenciaId}) — RF06-A1.
     *
     * <p>O autor é carregado na mesma consulta ({@code JOIN FETCH}) e as
     * competências marcadas são carregadas em lote pela entidade, para não
     * gerar uma consulta por conversa.</p>
     *
     * @param aprendizId    id do aprendiz
     * @param de            início do período (inclusivo) ou {@code null}
     * @param ate           fim do período (inclusivo) ou {@code null}
     * @param competenciaId competência que a conversa precisa ter marcada ou {@code null}
     * @param pageable      paginação e ordenação
     * @return página de conversas do aprendiz que atendem aos filtros
     */
    @Query("""
        SELECT c FROM Conversa c
        JOIN FETCH c.usuario
        WHERE c.aprendiz.id = :aprendizId
          AND (:de IS NULL OR c.dataConversa >= :de)
          AND (:ate IS NULL OR c.dataConversa <= :ate)
          AND (:competenciaId IS NULL OR c.id IN (
                SELECT c2.id FROM Conversa c2 JOIN c2.competencias ct WHERE ct.id = :competenciaId))
        """)
    Page<Conversa> buscar(@Param("aprendizId") Long aprendizId,
                          @Param("de") OffsetDateTime de,
                          @Param("ate") OffsetDateTime ate,
                          @Param("competenciaId") Long competenciaId,
                          Pageable pageable);
}
