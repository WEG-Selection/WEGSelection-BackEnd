package com.example.WEG_Selection.turma.repository;

import com.example.WEG_Selection.turma.model.Turma;
import com.example.WEG_Selection.turma.model.enums.Turno;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;

/**
 * Acesso a dados das turmas, incluindo a consulta filtrada de GET /turmas e a
 * busca das turmas que o usuário coordena (fonte do escopo).
 *
 * <p>Atende RF04-A10 e RF04-A12 (specs/001-aprendizes-e-turmas).</p>
 */
public interface TurmaRepository extends JpaRepository<Turma, Long> {

    /**
     * Lista as turmas coordenadas pelo usuário informado.
     *
     * <p>É a fonte do escopo do coordenador: as turmas em que ele é o
     * coordenador delimitam os aprendizes que ele pode registrar e consultar
     * (constituição, regra 2).</p>
     *
     * @param coordenadorId id do usuário coordenador
     * @return turmas coordenadas pelo usuário
     */
    List<Turma> findAllByCoordenadorId(Long coordenadorId);

    /**
     * Lista turmas com os filtros opcionais combinados com E, dentro do período em que
     * a turma estaria em andamento (RF04-A10/RF04-A12): {@code data_inicio <= dataAte}
     * e {@code data_fim >= dataDe}. Turma sem {@code data_inicio} ou sem {@code data_fim}
     * é tratada como aberta e não é excluída pelo filtro de datas.
     *
     * @param turno   turno da turma ou {@code null} para qualquer turno
     * @param dataDe  início do período ou {@code null}
     * @param dataAte fim do período ou {@code null}
     * @param pageable paginação e ordenação
     * @return página de turmas que atendem aos filtros
     */
    @Query("""
        SELECT t FROM Turma t
        WHERE (CAST(:turno AS string) IS NULL OR t.turno = :turno)
          AND (CAST(:dataDe AS date) IS NULL OR t.dataFim IS NULL OR t.dataFim >= :dataDe)
          AND (CAST(:dataAte AS date) IS NULL OR t.dataInicio IS NULL OR t.dataInicio <= :dataAte)
        """)
    Page<Turma> buscar(@Param("turno") Turno turno,
                       @Param("dataDe") LocalDate dataDe,
                       @Param("dataAte") LocalDate dataAte,
                       Pageable pageable);
}
