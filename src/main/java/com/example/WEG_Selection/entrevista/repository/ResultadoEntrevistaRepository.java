package com.example.WEG_Selection.entrevista.repository;

import com.example.WEG_Selection.entrevista.model.ResultadoEntrevista;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface ResultadoEntrevistaRepository extends JpaRepository<ResultadoEntrevista, Long> {
    Optional<ResultadoEntrevista> findByEntrevistaId(Long entrevistaId);
}