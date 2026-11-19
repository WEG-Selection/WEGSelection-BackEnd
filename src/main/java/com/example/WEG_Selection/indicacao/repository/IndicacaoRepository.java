package com.example.WEG_Selection.indicacao.repository;

import com.example.WEG_Selection.indicacao.model.Indicacao;
import com.example.WEG_Selection.indicacao.model.enums.StatusIndicacao;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * Repositório de {@link Indicacao}. Por ora expõe o CRUD básico necessário à alocação.
 *
 * <p>Atende RF17-A1 (specs/005-indicacoes-entrevistas-alocacao).</p>
 */
@Repository
public interface IndicacaoRepository extends JpaRepository<Indicacao, Long> {
    List<Indicacao> findByOportunidadeId(Long oportunidadeId);
    List<Indicacao> findByAprendizId(Long aprendizId);
    boolean existsByOportunidadeIdAndAprendizId(Long oportunidadeId, Long aprendizId);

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