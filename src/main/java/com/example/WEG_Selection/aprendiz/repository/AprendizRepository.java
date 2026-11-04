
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

    List<Aprendiz> findByStatus(String status);

    @Query("""
        SELECT a FROM Aprendiz a
        JOIN FETCH a.turma t
        LEFT JOIN FETCH t.coordenador
        WHERE a.id = :id
    """)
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

    // Total de aprendizes cadastrados
    @Query("""
        SELECT COUNT(a)
        FROM Aprendiz a
        WHERE (:turmaId IS NULL OR a.turma.id = :turmaId)
          AND (:unidade IS NULL OR a.turma.unidade.sigla = :unidade)
    """)
    long countByFiltros(
            @Param("turmaId") Long turmaId,
            @Param("unidade") String unidade
    );

    // Aprendizes com pelo menos uma alocação ativa
    @Query("""
        SELECT COUNT(DISTINCT a.id)
        FROM Aprendiz a
        WHERE (:turmaId IS NULL OR a.turma.id = :turmaId)
          AND (:unidade IS NULL OR a.turma.unidade.sigla = :unidade)
          AND EXISTS (
              SELECT al.id
              FROM Alocacao al
              WHERE al.indicacao.aprendiz.id = a.id
                AND al.status = com.example.WEG_Selection.alocacao.model.enums.StatusAlocacao.ATIVA
          )
    """)
    long countAlocadosByFiltros(
            @Param("turmaId") Long turmaId,
            @Param("unidade") String unidade
    );

    // Aprendizes com indicação em andamento
    @Query("""
        SELECT COUNT(DISTINCT a.id)
        FROM Aprendiz a
        WHERE (:turmaId IS NULL OR a.turma.id = :turmaId)
          AND (:unidade IS NULL OR a.turma.unidade.sigla = :unidade)
          AND EXISTS (
              SELECT i.id
              FROM Indicacao i
              WHERE i.aprendiz.id = a.id
                AND i.status IN (
                    com.example.WEG_Selection.indicacao.model.enums.StatusIndicacao.INDICADA,
                    com.example.WEG_Selection.indicacao.model.enums.StatusIndicacao.EM_ENTREVISTA
                )
          )
          AND NOT EXISTS (
              SELECT al.id
              FROM Alocacao al
              WHERE al.indicacao.aprendiz.id = a.id
                AND al.status = com.example.WEG_Selection.alocacao.model.enums.StatusAlocacao.ATIVA
          )
    """)
    long countEmProcessoByFiltros(
            @Param("turmaId") Long turmaId,
            @Param("unidade") String unidade
    );

    // Aprendizes sem indicação ativa, aprovada ou alocação ativa
    @Query("""
        SELECT COUNT(a)
        FROM Aprendiz a
        WHERE (:turmaId IS NULL OR a.turma.id = :turmaId)
          AND (:unidade IS NULL OR a.turma.unidade.sigla = :unidade)
          AND NOT EXISTS (
              SELECT i.id
              FROM Indicacao i
              WHERE i.aprendiz.id = a.id
                AND i.status IN (
                    com.example.WEG_Selection.indicacao.model.enums.StatusIndicacao.INDICADA,
                    com.example.WEG_Selection.indicacao.model.enums.StatusIndicacao.EM_ENTREVISTA,
                    com.example.WEG_Selection.indicacao.model.enums.StatusIndicacao.APROVADA
                )
          )
          AND NOT EXISTS (
              SELECT al.id
              FROM Alocacao al
              WHERE al.indicacao.aprendiz.id = a.id
                AND al.status = com.example.WEG_Selection.alocacao.model.enums.StatusAlocacao.ATIVA
          )
    """)
    long countSemOportunidadeByFiltros(
            @Param("turmaId") Long turmaId,
            @Param("unidade") String unidade
    );

    // Comparativo por turma
    @Query("""
        SELECT new com.example.WEG_Selection.indicacao.dto.ComparativoTurmaDTO(
            t.codigo,

            (SELECT COUNT(DISTINCT a2.id)
             FROM Aprendiz a2
             WHERE a2.turma.id = t.id
               AND EXISTS (
                   SELECT al.id
                   FROM Alocacao al
                   WHERE al.indicacao.aprendiz.id = a2.id
                     AND al.status = com.example.WEG_Selection.alocacao.model.enums.StatusAlocacao.ATIVA
               )
            ),

            (SELECT COUNT(DISTINCT a3.id)
             FROM Aprendiz a3
             WHERE a3.turma.id = t.id
               AND EXISTS (
                   SELECT i.id
                   FROM Indicacao i
                   WHERE i.aprendiz.id = a3.id
                     AND i.status IN (
                         com.example.WEG_Selection.indicacao.model.enums.StatusIndicacao.INDICADA,
                         com.example.WEG_Selection.indicacao.model.enums.StatusIndicacao.EM_ENTREVISTA
                     )
               )
               AND NOT EXISTS (
                   SELECT al.id
                   FROM Alocacao al
                   WHERE al.indicacao.aprendiz.id = a3.id
                     AND al.status = com.example.WEG_Selection.alocacao.model.enums.StatusAlocacao.ATIVA
               )
            ),

            (SELECT COUNT(a4)
             FROM Aprendiz a4
             WHERE a4.turma.id = t.id
               AND NOT EXISTS (
                   SELECT i.id
                   FROM Indicacao i
                   WHERE i.aprendiz.id = a4.id
                     AND i.status IN (
                         com.example.WEG_Selection.indicacao.model.enums.StatusIndicacao.INDICADA,
                         com.example.WEG_Selection.indicacao.model.enums.StatusIndicacao.EM_ENTREVISTA,
                         com.example.WEG_Selection.indicacao.model.enums.StatusIndicacao.APROVADA
                     )
               )
               AND NOT EXISTS (
                   SELECT al.id
                   FROM Alocacao al
                   WHERE al.indicacao.aprendiz.id = a4.id
                     AND al.status = com.example.WEG_Selection.alocacao.model.enums.StatusAlocacao.ATIVA
               )
            ),

            (SELECT COUNT(a5)
             FROM Aprendiz a5
             WHERE a5.turma.id = t.id)
        )
        FROM Turma t
        WHERE (:unidade IS NULL OR t.unidade.sigla = :unidade)
    """)
    List<ComparativoTurmaDTO> findComparativoPorTurma(
            @Param("unidade") String unidade
    );
}
