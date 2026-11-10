package com.example.WEG_Selection.indicacao.repository;

import com.example.WEG_Selection.indicacao.model.Indicacao;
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

    /**
     * Lista as indicações de uma oportunidade.
     *
     * @param oportunidadeId identificador da oportunidade
     * @return indicações da oportunidade
     */
    List<Indicacao> findByOportunidadeId(Long oportunidadeId);

    /**
     * Lista as indicações de um aprendiz.
     *
     * @param aprendizId identificador do aprendiz
     * @return indicações do aprendiz
     */
    List<Indicacao> findByAprendizId(Long aprendizId);

    /**
     * Verifica se já existe indicação do aprendiz para a oportunidade.
     *
     * @param oportunidadeId identificador da oportunidade
     * @param aprendizId     identificador do aprendiz
     * @return {@code true} se a indicação já existir
     */
    boolean existsByOportunidadeIdAndAprendizId(Long oportunidadeId, Long aprendizId);
}