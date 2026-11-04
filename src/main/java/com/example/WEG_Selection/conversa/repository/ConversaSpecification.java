
package com.example.WEG_Selection.conversa.repository;

import com.example.WEG_Selection.conversa.model.Conversa;
import jakarta.persistence.criteria.JoinType;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;

import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Especificações de consulta para o histórico de conversas.
 *
 * <p>Monta os filtros de aprendiz (obrigatório), período e competência usados
 * pela listagem paginada (RF06-A1) e evita o problema de N+1 ao buscar o autor
 * em lote na consulta de dados.</p>
 *
 * <p>Atende RF06-A1 (specs/002-conversas-e-interesses).</p>
 */
public final class ConversaSpecification {

    private ConversaSpecification() {
    }

    /**
     * Cria a especificação de busca do histórico de um aprendiz.
     *
     * @param aprendizId    id do aprendiz (filtro obrigatório)
     * @param de            início do período, ou {@code null} para não limitar
     * @param ate           fim do período, ou {@code null} para não limitar
     * @param competenciaId competência que a conversa precisa ter marcada, ou {@code null}
     * @return especificação combinando os filtros informados
     */
    public static Specification<Conversa> buscar(
            Long aprendizId,
            OffsetDateTime de,
            OffsetDateTime ate,
            Long competenciaId) {

        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();

            // Filtro obrigatório pelo aprendiz solicitado.
            predicates.add(
                    cb.equal(root.get("aprendiz").get("id"), aprendizId)
            );

            // Filtro inicial de data.
            if (de != null) {
                predicates.add(
                        cb.greaterThanOrEqualTo(
                                root.<OffsetDateTime>get("dataConversa"),
                                de
                        )
                );
            }

            // Filtro final de data.
            if (ate != null) {
                predicates.add(
                        cb.lessThanOrEqualTo(
                                root.<OffsetDateTime>get("dataConversa"),
                                ate
                        )
                );
            }

            // Filtro por competência.
            if (competenciaId != null) {
                var subquery = query.subquery(Long.class);
                var conversaSub = subquery.from(Conversa.class);
                var competencia = conversaSub.join("competencias");

                subquery.select(conversaSub.get("id"))
                        .where(
                                cb.equal(
                                        conversaSub.get("id"),
                                        root.get("id")
                                ),
                                cb.equal(
                                        competencia.get("id"),
                                        competenciaId
                                )
                        );

                predicates.add(cb.exists(subquery));
            }

            // Busca o autor somente na consulta de dados,
            // evitando erro na consulta de contagem da paginação.
            if (query.getResultType() != Long.class
                    && query.getResultType() != long.class) {
                root.fetch("usuario", JoinType.INNER);
                query.distinct(true);
            }

            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }
}
