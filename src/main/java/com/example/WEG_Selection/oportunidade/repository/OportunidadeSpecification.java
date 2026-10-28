
package com.example.WEG_Selection.oportunidade.repository;

import com.example.WEG_Selection.oportunidade.model.Oportunidade;
import org.springframework.data.jpa.domain.Specification;

import jakarta.persistence.criteria.Predicate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class OportunidadeSpecification {

    private OportunidadeSpecification() {
    }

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
