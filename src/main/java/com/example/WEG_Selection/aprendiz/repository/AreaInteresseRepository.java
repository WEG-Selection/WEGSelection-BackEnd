package com.example.WEG_Selection.aprendiz.repository;

import com.example.WEG_Selection.aprendiz.model.AreaInteresse;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface AreaInteresseRepository extends JpaRepository<AreaInteresse, Long> {
}