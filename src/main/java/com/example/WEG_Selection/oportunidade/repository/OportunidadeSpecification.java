package com.example.WEG_Selection.oportunidade.repository;

import com.example.WEG_Selection.oportunidade.model.Oportunidade;
import org.springframework.data.jpa.domain.Specification;

import jakarta.persistence.criteria.Predicate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Monta a especificação JPA da listagem de oportunidades. Os filtros informados são
 * combinados com E e comparados sem diferenciar maiúsculas de minúsculas; campos em
 * branco são ignorados.
 *
 * <p>Atende RF10-A1 (specs/003-oportunidades-e-requisitos).</p>
 */
public final class OportunidadeSpecification {

    private OportunidadeSpecification() {
    }

    /**
     * Cria a especificação com os filtros opcionais de texto, local, status e área.
     *
     * @param termo         trecho do título ou da descrição, ou {@code null}/vazio para ignorar
     * @param localTrabalho trecho do local de trabalho, ou {@code null}/vazio para ignorar
     * @param status        status exato, ou {@code null}/vazio para ignorar
     * @param area          trecho da área, ou {@code null}/vazio para ignorar
     * @return especificação combinando os filtros informados com E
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
