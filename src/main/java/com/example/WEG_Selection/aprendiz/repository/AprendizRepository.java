
package com.example.WEG_Selection.aprendiz.repository;

import com.example.WEG_Selection.aprendiz.model.Aprendiz;
import com.example.WEG_Selection.aprendiz.model.enums.StatusAprendiz;
import com.example.WEG_Selection.indicacao.dto.ComparativoTurmaDTO;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

/**
 * Acesso a dados de aprendizes, incluindo buscas por turma e matrícula, elegibilidade
 * para indicação, contagens por situação e comparativo por turma.
 *
 * <p>Atende RF03, RF04, RF12 e RF18 (specs/001-aprendizes-e-turmas,
 * specs/004-matching e specs/006-indicadores).</p>
 */
@Repository
public interface AprendizRepository extends JpaRepository<Aprendiz, Long> {

    /**
     * Lista os aprendizes de uma turma.
     *
     * @param turmaId identificador da turma
     * @return aprendizes da turma
     */
    List<Aprendiz> findByTurmaId(Long turmaId);

    /**
     * Busca um aprendiz carregando a turma e seus responsáveis.
     *
     * @param id identificador do aprendiz
     * @return aprendiz com turma e coordenador carregados, se existir
     */
    @Query("""
        SELECT a FROM Aprendiz a
        JOIN FETCH a.turma t
        LEFT JOIN FETCH t.coordenador
        LEFT JOIN FETCH t.gestor
        WHERE a.id = :id
    """)
    Optional<Aprendiz> findComTurmaECoordenador(@Param("id") Long id);

    /**
     * Lista, paginado, os aprendizes cujas turmas pertencem a um dos cursos informados.
     * Usado para aplicar o escopo do coordenador na listagem (RF02-A6, RF04-A3).
     *
     * @param cursoIds cursos no escopo do usuário; não pode ser vazio
     * @param pageable paginação e ordenação
     * @return página de aprendizes desses cursos
     */
    Page<Aprendiz> findByTurmaCursoIdIn(Collection<Long> cursoIds, Pageable pageable);

    /**
     * Busca um aprendiz pela matrícula única.
     *
     * @param matricula matrícula do aprendiz
     * @return aprendiz com a matrícula, se existir
     */
    Optional<Aprendiz> findByMatricula(String matricula);

    /**
     * Indica se já existe aprendiz com a matrícula, para a regra de unicidade (RF03-A2).
     *
     * @param matricula matrícula a conferir
     * @return {@code true} se a matrícula já estiver em uso
     */
    boolean existsByMatricula(String matricula);

    /**
     * Indica se outro aprendiz (id diferente) já usa a matrícula; usado na atualização.
     *
     * @param matricula matrícula a conferir
     * @param id        aprendiz que está sendo atualizado
     * @return {@code true} se outro aprendiz já usar a matrícula
     */
    boolean existsByMatriculaAndIdNot(String matricula, Long id);

    /**
     * Indica se já existe aprendiz com o CPF (só dígitos), para a regra de unicidade (RF03-A2).
     *
     * @param cpf CPF com 11 dígitos
     * @return {@code true} se o CPF já estiver em uso
     */
    boolean existsByCpf(String cpf);

    /**
     * Indica se outro aprendiz (id diferente) já usa o CPF; usado na atualização.
     *
     * @param cpf CPF com 11 dígitos
     * @param id  aprendiz que está sendo atualizado
     * @return {@code true} se outro aprendiz já usar o CPF
     */
    boolean existsByCpfAndIdNot(String cpf, Long id);

    /**
     * Lista todos os aprendizes pela média global decrescente (ranking técnico). Aprendiz
     * sem média vai para o fim: no PostgreSQL, {@code NULL} vem primeiro em {@code DESC}, e
     * quem não tinha média aparecia no topo do ranking (N-06). Empate desfeito pelo nome.
     *
     * @return aprendizes ordenados pela média global, sem média por último
     */
    @Query("SELECT a FROM Aprendiz a ORDER BY a.mediaGlobal DESC NULLS LAST, a.nomeCompleto ASC")
    List<Aprendiz> findAllOrdenadosPorMediaGlobal();

    /**
     * Lista aprendizes de turmas coordenadas pelo usuário cuja data de fim de curso
     * não ultrapassa o limite informado.
     *
     * @param coordenadorId identificador do coordenador
     * @param dataLimite    data limite de conclusão
     * @return aprendizes elegíveis para indicação
     */

    @Query("""
    SELECT a FROM Aprendiz a
    JOIN a.turma t
    WHERE t.coordenador.id = :coordenadorId
      AND a.status = StatusAprendiz.ATIVO
      AND a.dataFimCurso IS NOT NULL
      AND a.dataFimCurso >= :dataInicial
      AND a.dataFimCurso <= :dataLimite
""")
    List<Aprendiz> findElegiveisParaIndicacao(
            @Param("coordenadorId") Long coordenadorId,
            @Param("dataInicial") LocalDate dataInicial,
            @Param("dataLimite") LocalDate dataLimite
    );

    List<Aprendiz> findByStatus(StatusAprendiz status);

    /**
     * Candidatos do matching de uma oportunidade: aprendizes {@code ATIVO}, das turmas
     * informadas (o escopo do usuário), sem oportunidade (nenhuma indicação em andamento
     * ou aprovada e nenhuma alocação ativa) e ainda não indicados para esta oportunidade.
     *
     * <p>Atende RF12-A2 (specs/004-matching).</p>
     *
     * @param turmaIds       turmas no escopo do usuário
     * @param oportunidadeId oportunidade consultada
     * @return aprendizes candidatos
     */
    @Query("""
        SELECT a FROM Aprendiz a
        JOIN FETCH a.turma t
        WHERE t.id IN :turmaIds
          AND a.status = StatusAprendiz.ATIVO
          AND NOT EXISTS (
              SELECT i.id FROM Indicacao i
              WHERE i.aprendiz.id = a.id
                AND (i.status IN (
                        com.example.WEG_Selection.indicacao.model.enums.StatusIndicacao.INDICADA,
                        com.example.WEG_Selection.indicacao.model.enums.StatusIndicacao.EM_ENTREVISTA,
                        com.example.WEG_Selection.indicacao.model.enums.StatusIndicacao.APROVADA)
                     OR (i.oportunidadeId = :oportunidadeId
                         AND i.status <> com.example.WEG_Selection.indicacao.model.enums.StatusIndicacao.RETIRADA))
          )
          AND NOT EXISTS (
              SELECT al.id FROM Alocacao al
              WHERE al.indicacao.aprendiz.id = a.id
                AND al.status = com.example.WEG_Selection.alocacao.model.enums.StatusAlocacao.ATIVA
          )
    """)
    List<Aprendiz> findCandidatosParaMatching(
            @Param("turmaIds") java.util.Collection<Long> turmaIds,
            @Param("oportunidadeId") Long oportunidadeId
    );

    /**
     * Conta aprendizes aplicando filtros opcionais de turma e unidade.
     *
     * @param turmaId identificador da turma, ou {@code null}
     * @param unidade sigla da unidade, ou {@code null}
     * @return total de aprendizes que atendem aos filtros
     */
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

    /**
     * Conta aprendizes com pelo menos uma alocação ativa.
     *
     * @param turmaId identificador da turma, ou {@code null}
     * @param unidade sigla da unidade, ou {@code null}
     * @return total de aprendizes alocados
     */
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

    /**
     * Conta aprendizes com indicação em andamento e sem alocação ativa.
     *
     * @param turmaId identificador da turma, ou {@code null}
     * @param unidade sigla da unidade, ou {@code null}
     * @return total de aprendizes em processo
     */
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

    /**
     * Conta aprendizes sem indicação ativa/aprovada nem alocação ativa.
     *
     * @param turmaId identificador da turma, ou {@code null}
     * @param unidade sigla da unidade, ou {@code null}
     * @return total de aprendizes sem oportunidade
     */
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

    /**
     * Monta o comparativo por turma com a quantidade de aprendizes alocados, em
     * processo, sem oportunidade e o total.
     *
     * @param unidade sigla da unidade, ou {@code null} para todas
     * @return linhas do comparativo por turma
     */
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

    /**
     * Pares (id do aprendiz, id da turma) das turmas informadas, para o painel de
     * indicadores (spec 006).
     *
     * @param turmaIds turmas consideradas
     * @return linhas {@code [aprendizId, turmaId]}
     */
    @Query("SELECT a.id, a.turma.id FROM Aprendiz a WHERE a.turma.id IN :turmaIds")
    List<Object[]> findIdsETurmaPorTurmas(@Param("turmaIds") Collection<Long> turmaIds);

    /**
     * Aprendizes {@code ATIVO} de todos os cursos que se formam entre as datas informadas,
     * com turma, curso e áreas de interesse já carregados. Base da visão do autor do
     * processo (RF22-A1, specs/008-aprendizes-do-autor-do-processo).
     *
     * @param dataInicial primeira data de formatura considerada (hoje)
     * @param dataLimite  última data de formatura considerada (hoje + 120 dias)
     * @return aprendizes que se formam no período
     */
    @Query("""
        SELECT DISTINCT a FROM Aprendiz a
        JOIN FETCH a.turma t
        LEFT JOIN FETCH t.curso
        LEFT JOIN FETCH a.areasInteresse
        WHERE a.status = com.example.WEG_Selection.aprendiz.model.enums.StatusAprendiz.ATIVO
          AND a.dataFimCurso IS NOT NULL
          AND a.dataFimCurso >= :dataInicial
          AND a.dataFimCurso <= :dataLimite
    """)
    List<Aprendiz> findAtivosComFormaturaEntre(@Param("dataInicial") LocalDate dataInicial,
                                               @Param("dataLimite") LocalDate dataLimite);
}
