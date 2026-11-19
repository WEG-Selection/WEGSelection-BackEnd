package com.example.WEG_Selection.indicacao.repository;

import com.example.WEG_Selection.indicacao.model.Indicacao;
import com.example.WEG_Selection.indicacao.model.enums.StatusIndicacao;
import org.springframework.data.jpa.repository.JpaRepository;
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
public interface IndicacaoRepository extends JpaRepository<Indicacao, Long> {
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
}
