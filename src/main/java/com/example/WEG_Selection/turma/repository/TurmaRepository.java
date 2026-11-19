package com.example.WEG_Selection.turma.repository;

import com.example.WEG_Selection.turma.model.Turma;
import com.example.WEG_Selection.turma.model.enums.Turno;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * Acesso a dados das turmas, incluindo a consulta filtrada de GET /turmas e a
 * busca das turmas que o usuário coordena (fonte do escopo).
 *
 * <p>As associações {@code *ToOne} usadas no resumo são carregadas na mesma consulta
 * via {@link EntityGraph}, evitando N+1. Nenhuma coleção é buscada com paginação.</p>
 *
 * <p>Atende RF04-A10, RF04-A12 e RF04-A14 (specs/001-aprendizes-e-turmas).</p>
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

    /** Lista as turmas geridas pelo usuário informado.
     * @param gestorId id do usuário gestor
     * @return turmas atribuídas ao gestor
     */
    List<Turma> findAllByGestorId(Long gestorId);

    /**
     * Lista os cursos das turmas que o usuário coordena ou gere. É deste conjunto que sai
     * o escopo de aprendizes do coordenador: "o curso é derivado das turmas" (RF02-A6).
     *
     * @param usuarioId id do usuário autenticado
     * @return ids distintos dos cursos dessas turmas
     */
    @Query("""
        SELECT DISTINCT t.curso.id FROM Turma t
        WHERE t.coordenador.id = :usuarioId OR t.gestor.id = :usuarioId
        """)
    Set<Long> findCursoIdsDoResponsavel(@Param("usuarioId") Long usuarioId);

    /**
     * Indica se já existe turma com o código, sem diferenciar maiúsculas, para a regra de
     * código único no cadastro manual.
     *
     * @param codigo código a conferir
     * @return {@code true} se o código já estiver em uso
     */
    boolean existsByCodigoIgnoreCase(String codigo);

    /**
     * Lista turmas com os filtros opcionais combinados com E, respeitando o escopo do
     * usuário: administrador lê todas; os demais leem as turmas que coordenam ou gerem.
     * O período considera a turma em andamento em algum momento
     * ({@code data_inicio <= dataAte} e {@code data_fim >= dataDe}); turma sem data é
     * tratada como aberta.
     *
     * @param coordenadorId id do usuário autenticado, usado para turmas coordenadas
     * @param gestorId id do usuário autenticado, usado para turmas geridas
     * @param acessoTotal   {@code true} para administrador, que lê todas as turmas
     * @param turno         turno da turma ou {@code null} para qualquer turno
     * @param dataDe        início do período ou {@code null}
     * @param dataAte       fim do período ou {@code null}
     * @param pageable      paginação e ordenação
     * @return página de turmas que atendem aos filtros e ao escopo
     */
    @EntityGraph(attributePaths = {"curso", "unidade", "coordenador", "gestor"})
    @Query("""
        SELECT t FROM Turma t
        WHERE (:acessoTotal = true OR t.coordenador.id = :coordenadorId OR t.gestor.id = :gestorId)
          AND (CAST(:turno AS string) IS NULL OR t.turno = :turno)
          AND (CAST(:dataDe AS date) IS NULL OR t.dataFim IS NULL OR t.dataFim >= :dataDe)
          AND (CAST(:dataAte AS date) IS NULL OR t.dataInicio IS NULL OR t.dataInicio <= :dataAte)
        """)
    Page<Turma> buscarNoEscopo(@Param("coordenadorId") Long coordenadorId,
                               @Param("gestorId") Long gestorId,
                               @Param("acessoTotal") boolean acessoTotal,
                               @Param("turno") Turno turno,
                               @Param("dataDe") LocalDate dataDe,
                               @Param("dataAte") LocalDate dataAte,
                               Pageable pageable);

    /**
     * Busca a turma carregando as associações {@code *ToOne} do resumo de resposta.
     *
     * @param id identificador da turma
     * @return a turma com curso, unidade, coordenador e gestor carregados
     */
    @EntityGraph(attributePaths = {"curso", "unidade", "coordenador", "gestor"})
    Optional<Turma> findById(Long id);
}
