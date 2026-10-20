package com.example.WEG_Selection.aprendiz.repository;

import com.example.WEG_Selection.aprendiz.model.Aprendiz;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface AprendizRepository extends JpaRepository<Aprendiz, Long> {
    Page<Aprendiz> findByNomeCompletoContainingIgnoreCase(String nome, Pageable pageable);
    List<Aprendiz> findByTurmaId(Long turmaId);
    List<Aprendiz> findByStatus(String status);
}