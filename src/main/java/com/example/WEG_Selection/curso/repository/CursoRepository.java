package com.example.WEG_Selection.curso.repository;

import com.example.WEG_Selection.curso.model.Curso;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

/**
 * Acesso a dados dos cursos.
 *
 * <p>Atende RF08-A1 (specs/003-oportunidades-e-requisitos).</p>
 */
@Repository
public interface CursoRepository extends JpaRepository<Curso, Long> {
}
