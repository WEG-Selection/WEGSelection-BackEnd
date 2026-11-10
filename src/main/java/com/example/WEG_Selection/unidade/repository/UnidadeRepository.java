package com.example.WEG_Selection.unidade.repository;

import com.example.WEG_Selection.unidade.model.Unidade;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Repositório JPA das unidades da WEG. Herda as operações de consulta e paginação de
 * {@link JpaRepository}.
 *
 * <p>Atende RF03-A1 (specs/001-aprendizes-e-turmas).</p>
 */
public interface UnidadeRepository extends JpaRepository<Unidade, Long> {
}
