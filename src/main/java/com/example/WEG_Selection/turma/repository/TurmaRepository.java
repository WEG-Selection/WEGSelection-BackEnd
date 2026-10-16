package com.example.WEG_Selection.turma.repository;

import com.example.WEG_Selection.turma.model.Turma;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface TurmaRepository extends JpaRepository<Turma, Long> {
}
