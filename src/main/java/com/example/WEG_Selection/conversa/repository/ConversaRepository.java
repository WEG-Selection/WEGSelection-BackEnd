
package com.example.WEG_Selection.conversa.repository;

import com.example.WEG_Selection.conversa.model.Conversa;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;

/**
 * Acesso a dados das conversas ({@code conversa}).
 *
 * <p>As consultas paginadas com filtros de aprendiz, período e competência são
 * montadas por {@link ConversaSpecification} (RF06-A1).</p>
 *
 * <p>Atende RF05-A1, RF06-A1 e RF06-A2 (specs/002-conversas-e-interesses).</p>
 */
@Repository
public interface ConversaRepository extends
        JpaRepository<Conversa, Long>,
        JpaSpecificationExecutor<Conversa> {

    /**
     * Conversas dos aprendizes informados, já com as competências marcadas, para contar
     * as evidências de requisitos comportamentais no matching.
     *
     * <p>Atende a seção 4 da spec 004 (specs/004-matching).</p>
     *
     * @param aprendizIds aprendizes candidatos
     * @return conversas desses aprendizes
     */
    @EntityGraph(attributePaths = "competencias")
    List<Conversa> findByAprendizIdIn(Collection<Long> aprendizIds);

    /**
     * Conta quantas vezes cada competência foi marcada nas conversas de cada aprendiz.
     * Cada linha traz {@code [aprendizId (Long), nome da competência (String), quantidade (Long)]}.
     * Só nomes e contagens: o texto das conversas não sai daqui (constituição, regra 4).
     *
     * <p>Atende RF22-A3 (specs/008-aprendizes-do-autor-do-processo).</p>
     *
     * @param aprendizIds ids dos aprendizes
     * @return linhas com aprendiz, competência e quantidade
     */
    @org.springframework.data.jpa.repository.Query("""
        SELECT c.aprendiz.id, t.nome, COUNT(c)
        FROM Conversa c JOIN c.competencias t
        WHERE c.aprendiz.id IN :aprendizIds
        GROUP BY c.aprendiz.id, t.nome
    """)
    List<Object[]> contarCompetenciasPorAprendiz(
            @org.springframework.data.repository.query.Param("aprendizIds") Collection<Long> aprendizIds);

    /**
     * Conversas dos aprendizes informados cujo assunto é um dos informados (comparado sem
     * diferença de maiúsculas e espaços nas pontas), da mais recente para a mais antiga.
     * Usado para a conversa "Vagas de interesse" no resumo do autor do processo
     * (RF22-A6, specs/008-aprendizes-do-autor-do-processo).
     *
     * @param aprendizIds ids dos aprendizes
     * @param assuntos    assuntos aceitos, em minúsculas (ex.: {@code "vagas de interesse"})
     * @return conversas encontradas, mais recentes primeiro
     */
    @org.springframework.data.jpa.repository.Query("""
        SELECT c FROM Conversa c
        WHERE c.aprendiz.id IN :aprendizIds
          AND LOWER(TRIM(c.assunto)) IN :assuntos
        ORDER BY c.dataConversa DESC
    """)
    List<Conversa> buscarPorAssuntos(
            @org.springframework.data.repository.query.Param("aprendizIds") Collection<Long> aprendizIds,
            @org.springframework.data.repository.query.Param("assuntos") Collection<String> assuntos);
}
