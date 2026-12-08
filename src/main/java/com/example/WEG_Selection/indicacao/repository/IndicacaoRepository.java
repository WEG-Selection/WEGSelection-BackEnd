package com.example.WEG_Selection.indicacao.repository;

import com.example.WEG_Selection.indicacao.model.Indicacao;
import com.example.WEG_Selection.indicacao.model.enums.StatusIndicacao;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import org.springframework.data.domain.Sort;

/**
 * Repositório de {@link Indicacao}. Por ora expõe o CRUD básico necessário à alocação.
 *
 * <p>Atende RF17-A1 (specs/005-indicacoes-entrevistas-alocacao).</p>
 */
@Repository
public interface IndicacaoRepository extends JpaRepository<Indicacao, Long>, JpaSpecificationExecutor<Indicacao> {
    List<Indicacao> findByOportunidadeId(Long oportunidadeId);
    List<Indicacao> findByAprendizId(Long aprendizId);

    /**
     * Conta as indicações de uma oportunidade com o status informado. Usado para saber
     * quantas vagas já foram preenchidas por aprendizes aprovados (RF17-A3).
     *
     * @param oportunidadeId identificador da oportunidade
     * @param status         status procurado (ex.: {@code APROVADA})
     * @return quantidade de indicações nesse status
     */
    long countByOportunidadeIdAndStatus(Long oportunidadeId, StatusIndicacao status);
    boolean existsByOportunidadeIdAndAprendizId(Long oportunidadeId, Long aprendizId);

    /** Busca indicações aprovadas somente nas turmas autorizadas, sem ordenação recebida do cliente.
     * @param turmaIds ids de turmas dentro do escopo
     * @param turmaId filtro opcional de turma
     * @param sort ordenação cronológica definida pelo servidor
     * @return indicações aprovadas no escopo
     */
    @Query("SELECT i FROM Indicacao i JOIN FETCH i.aprendiz a JOIN FETCH a.turma "
            + "WHERE i.status = com.example.WEG_Selection.indicacao.model.enums.StatusIndicacao.APROVADA "
            + "AND a.turma.id IN :turmaIds AND (:turmaId IS NULL OR a.turma.id = :turmaId)")
    List<Indicacao> buscarAprovadasNoEscopo(@Param("turmaIds") List<Long> turmaIds,
            @Param("turmaId") Long turmaId, Sort sort);

    /** Lista indicações da oportunidade cujos aprendizes pertencem a turmas do gestor.
     * @param oportunidadeId identificador da oportunidade
     * @param gestorId identificador do gestor
     * @return indicações dentro do escopo do gestor
     */
    @Query("SELECT i FROM Indicacao i JOIN i.aprendiz a JOIN a.turma t "
            + "WHERE i.oportunidadeId = :oportunidadeId AND t.gestor.id = :gestorId")
    List<Indicacao> findByOportunidadeIdAndGestorDaTurma(
            @Param("oportunidadeId") Long oportunidadeId, @Param("gestorId") Long gestorId);

    /**
     * Indica se o aprendiz já tem, na oportunidade, uma indicação em status diferente do
     * informado. Com {@code RETIRADA}, responde se há indicação ativa, que impede outra
     * (atende RF14-A3, specs/005-indicacoes-entrevistas-alocacao).
     *
     * @param oportunidadeId id da oportunidade
     * @param aprendizId     id do aprendiz
     * @param status         status a desconsiderar
     * @return {@code true} se existir indicação em outro status
     */
    boolean existsByOportunidadeIdAndAprendizIdAndStatusNot(Long oportunidadeId, Long aprendizId,
                                                            StatusIndicacao status);

    /**
     * Verifica se o aprendiz tem alguma indicação no status informado, em qualquer
     * oportunidade. Usado para a regra "um aprendiz só pode ter uma vaga": aprendiz com
     * indicação {@code APROVADA} não pode ser indicado nem entrevistado para outra vaga.
     *
     * @param aprendizId id do aprendiz
     * @param status     status procurado
     * @return {@code true} se existir indicação do aprendiz nesse status
     */
    boolean existsByAprendizIdAndStatus(Long aprendizId, StatusIndicacao status);

    /**
     * Verifica se o aprendiz tem outra indicação (diferente da informada) no status pedido.
     * Usado para a regra "um aprendiz só pode ter uma vaga" (com {@code APROVADA}).
     *
     * @param aprendizId  id do aprendiz
     * @param status      status procurado
     * @param indicacaoId indicação a desconsiderar (a que está sendo agendada)
     * @return {@code true} se existir outra indicação do aprendiz nesse status
     */
    boolean existsByAprendizIdAndStatusAndIdNot(Long aprendizId, StatusIndicacao status, Long indicacaoId);

    /**
     * Outras indicações do aprendiz (diferentes da informada) em um dos status pedidos.
     * Usado para anular os processos em aberto quando o aprendiz é selecionado em uma
     * vaga (RF16-A7, specs/005-indicacoes-entrevistas-alocacao).
     *
     * @param aprendizId  id do aprendiz
     * @param status      status procurados (ex.: {@code INDICADA} e {@code EM_ENTREVISTA})
     * @param indicacaoId indicação a desconsiderar (a selecionada)
     * @return indicações encontradas
     */
    List<Indicacao> findByAprendizIdAndStatusInAndIdNot(Long aprendizId,
                                                        java.util.Collection<StatusIndicacao> status,
                                                        Long indicacaoId);

    /**
     * Indicações no status informado, com aprendiz, turma e curso carregados (lista de
     * aprovados, RF15-A4).
     *
     * @param status status da indicação
     * @return indicações no status
     */
    @Query("SELECT i FROM Indicacao i JOIN FETCH i.aprendiz a LEFT JOIN FETCH a.turma t "
            + "LEFT JOIN FETCH t.curso WHERE i.status = :status")
    List<Indicacao> findComAprendizPorStatus(@Param("status") StatusIndicacao status);

    /**
     * Aprendizes com alguma indicação em um dos status; com {@code INDICADA},
     * {@code EM_ENTREVISTA} e {@code APROVADA}, são os "em processo" do painel (spec 006).
     *
     * @param status status considerados
     * @return ids dos aprendizes
     */
    @Query("SELECT DISTINCT i.aprendiz.id FROM Indicacao i WHERE i.status IN :status")
    java.util.Set<Long> findAprendizIdsComStatus(@Param("status") java.util.Collection<StatusIndicacao> status);

    /**
     * Todas as indicações dos aprendizes informados, em qualquer status. Usado para calcular
     * a situação e o histórico de cada aprendiz na visão do autor do processo (RF22-A2,
     * specs/008-aprendizes-do-autor-do-processo).
     *
     * @param aprendizIds ids dos aprendizes
     * @return indicações desses aprendizes
     */
    List<Indicacao> findByAprendizIdIn(java.util.Collection<Long> aprendizIds);
}
