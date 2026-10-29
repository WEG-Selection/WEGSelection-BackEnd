package com.example.WEG_Selection.aprendiz.repository;

import com.example.WEG_Selection.aprendiz.model.Aprendiz;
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

    /**
     * Busca o aprendiz com a turma e o coordenador da turma carregados.
     *
     * <p>Usado pela regra de escopo: o acesso ao aprendiz depende de quem
     * coordena a turma dele (constituição, regra 2). O carregamento é feito na
     * própria consulta para não disparar requisições extras por aprendiz.</p>
     *
     * @param id id do aprendiz
     * @return o aprendiz com turma e coordenador, ou {@code Optional.empty()} se não existir
     */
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

}
