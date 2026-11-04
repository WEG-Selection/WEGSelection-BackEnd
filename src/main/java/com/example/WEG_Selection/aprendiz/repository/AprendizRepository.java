package com.example.WEG_Selection.aprendiz.repository;

import com.example.WEG_Selection.aprendiz.model.Aprendiz;
import com.example.WEG_Selection.indicacao.dto.ComparativoTurmaDTO;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public interface AprendizRepository extends JpaRepository<Aprendiz, Long> {

    Page<Aprendiz> findByNomeCompletoContainingIgnoreCase(String nome, Pageable pageable);
    List<Aprendiz> findByTurmaId(Long turmaId);

    @Query("SELECT a FROM Aprendiz a JOIN FETCH a.turma t LEFT JOIN FETCH t.coordenador WHERE a.id = :id")
    Optional<Aprendiz> findComTurmaECoordenador(@Param("id") Long id);

    Optional<Aprendiz> findByMatricula(String matricula);

    List<Aprendiz> findAllByOrderByMediaGlobalDesc();

    @Query("""
        SELECT a FROM Aprendiz a 
        JOIN a.turma t 
        WHERE t.coordenador.id = :coordenadorId 
          AND a.dataFimCurso IS NOT NULL 
          AND a.dataFimCurso <= :dataLimite
    """)
    List<Aprendiz> findElegiveisParaIndicacao(
            @Param("coordenadorId") Long coordenadorId,
            @Param("dataLimite") LocalDate dataLimite
    );

    @Query("""
        SELECT COUNT(a) FROM Aprendiz a 
        LEFT JOIN a.turma t
        WHERE (:turmaId IS NULL OR t.id = :turmaId)
          AND (:unidade IS NULL OR UPPER(t.unidade) = UPPER(:unidade))
    """)
    long countByFiltros(@Param("turmaId") Long turmaId, @Param("unidade") String unidade);

    @Query("""
        SELECT COUNT(a) FROM Aprendiz a 
        LEFT JOIN a.turma t
        WHERE UPPER(CAST(a.status AS string)) = UPPER(:status)
          AND (:turmaId IS NULL OR t.id = :turmaId)
          AND (:unidade IS NULL OR UPPER(t.unidade) = UPPER(:unidade))
    """)
    long countByStatusEFiltros(
            @Param("status") String status,
            @Param("turmaId") Long turmaId,
            @Param("unidade") String unidade
    );

    @Query("""
        SELECT new com.example.WEG_Selection.indicacao.dto.ComparativoTurmaDTO(
            t.codigo,
            COALESCE(SUM(CASE WHEN UPPER(CAST(a.status AS string)) = 'ALOCADO' THEN 1L ELSE 0L END), 0L),
            COALESCE(SUM(CASE WHEN UPPER(CAST(a.status AS string)) = 'EM_PROCESSO' THEN 1L ELSE 0L END), 0L),
            COALESCE(SUM(CASE WHEN UPPER(CAST(a.status AS string)) = 'SEM_OPORTUNIDADE' THEN 1L ELSE 0L END), 0L),
            COUNT(a)
        )
        FROM Aprendiz a 
        JOIN a.turma t
        WHERE (:unidade IS NULL OR UPPER(t.unidade) = UPPER(:unidade))
        GROUP BY t.id, t.codigo
    """)
    List<ComparativoTurmaDTO> findComparativoPorTurma(@Param("unidade") String unidade);
}