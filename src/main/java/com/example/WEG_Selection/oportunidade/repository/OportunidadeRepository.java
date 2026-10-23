package com.example.WEG_Selection.oportunidade.repository;

import com.example.WEG_Selection.oportunidade.model.Oportunidade;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface OportunidadeRepository extends JpaRepository<Oportunidade, Long> {
    List<Oportunidade> findByStatus(String status);

    @Query("""
    SELECT o FROM Oportunidade o
    WHERE (:termo IS NULL OR LOWER(o.titulo) LIKE LOWER(CONCAT('%', :termo, '%')) OR LOWER(o.descricao) LIKE LOWER(CONCAT('%', :termo, '%')))
      AND (:localTrabalho IS NULL OR LOWER(o.localTrabalho) LIKE LOWER(CONCAT('%', :localTrabalho, '%')))
      AND (:status IS NULL OR LOWER(o.status) = LOWER(:status))
      AND (:area IS NULL OR LOWER(o.area) LIKE LOWER(CONCAT('%', :area, '%')))
    """)
    Page<Oportunidade> buscarComFiltros(
            @Param("termo") String termo,
            @Param("localTrabalho") String localTrabalho,
            @Param("status") String status,
            @Param("area") String area,
            Pageable pageable
    );
}