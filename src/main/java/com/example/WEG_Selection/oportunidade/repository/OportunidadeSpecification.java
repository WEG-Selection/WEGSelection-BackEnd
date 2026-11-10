package com.example.WEG_Selection.oportunidade.repository;

import com.example.WEG_Selection.oportunidade.model.Oportunidade;
import org.springframework.data.jpa.domain.Specification;

import jakarta.persistence.criteria.Predicate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Monta a especificação de filtros da listagem de oportunidades.
 *
 * <p>Atende RF10-A1 (specs/003-oportunidades-e-requisitos).</p>
 */
public final class OportunidadeSpecification {

    private OportunidadeSpecification() {
    }

    /**
     * Cria a especificação com os filtros informados, combinados por {@code AND}. Filtros
     * nulos ou em branco são ignorados.
     *
     * @param termo         trecho do título ou da descrição
     * @param localTrabalho trecho do local de trabalho
     * @param status        status exato
     * @param area          trecho da área
     * @return especificação pronta para consulta
     */
    public static Specification<Oportunidade> comFiltros(
            String termo,
            String localTrabalho,
            String status,
            String area
    ) {
        return (root, query, criteriaBuilder) -> {
            List<Predicate> predicates = new ArrayList<>();

            if (termo != null && !termo.isBlank()) {
                String filtro = "%" + termo.trim().toLowerCase(Locale.ROOT) + "%";

                predicates.add(criteriaBuilder.or(
                        criteriaBuilder.like(
                                criteriaBuilder.lower(root.get("titulo")),
                                filtro
                        ),
                        criteriaBuilder.like(
                                criteriaBuilder.lower(root.get("descricao")),
                                filtro
                        )
                ));
            }

            if (localTrabalho != null && !localTrabalho.isBlank()) {
                String filtro = "%" + localTrabalho.trim().toLowerCase(Locale.ROOT) + "%";

                predicates.add(criteriaBuilder.like(
                        criteriaBuilder.lower(root.get("localTrabalho")),
                        filtro
                ));
            }

            if (status != null && !status.isBlank()) {
                predicates.add(criteriaBuilder.equal(
                        criteriaBuilder.lower(root.get("status")),
                        status.trim().toLowerCase(Locale.ROOT)
                ));
            }

            if (area != null && !area.isBlank()) {
                String filtro = "%" + area.trim().toLowerCase(Locale.ROOT) + "%";

                predicates.add(criteriaBuilder.like(
                        criteriaBuilder.lower(root.get("area")),
                        filtro
                ));
            }

            return criteriaBuilder.and(
                    predicates.toArray(new Predicate[0])
            );
        };
    }
}
