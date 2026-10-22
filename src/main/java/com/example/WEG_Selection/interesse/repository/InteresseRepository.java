package com.example.WEG_Selection.interesse.repository;

import com.example.WEG_Selection.interesse.model.Interesse;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface InteresseRepository extends JpaRepository<Interesse, Long> {
    List<Interesse> findByAtivoTrue();
}
