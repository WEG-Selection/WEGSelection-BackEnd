package com.example.WEG_Selection.unidade.repository;

import com.example.WEG_Selection.unidade.model.Unidade;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Acesso a dados das unidades da WEG.
 *
 * <p>Atende RF03-A1 (specs/001-aprendizes-e-turmas).</p>
 */
public interface UnidadeRepository extends JpaRepository<Unidade, Long> {
}
