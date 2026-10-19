package com.example.WEG_Selection.alocacao.repository;

import com.example.WEG_Selection.alocacao.model.Alocacao;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface AlocacaoRepository extends JpaRepository<Alocacao, Long> {
    List<Alocacao> findByTurmaId(Long turmaId);
    List<Alocacao> findByDisciplinaId(Long disciplinaId);
}