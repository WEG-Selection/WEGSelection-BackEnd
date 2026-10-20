package com.example.WEG_Selection.entrevista.repository;

import com.example.WEG_Selection.entrevista.model.Entrevista;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface EntrevistaRepository extends JpaRepository<Entrevista, Long> {
    List<Entrevista> findByIndicacaoId(Long indicacaoId);
    List<Entrevista> findByStatus(String status);
}