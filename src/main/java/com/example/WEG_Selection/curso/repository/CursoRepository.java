package com.example.WEG_Selection.curso.repository;

import com.example.WEG_Selection.curso.model.Curso;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

/**
 * Repositório de cursos. As consultas padrão do {@link JpaRepository} são suficientes
 * para o CRUD atual.
 *
 * <p>Atende RF08-A1 e RF08-A2 (specs/003-oportunidades-e-requisitos).</p>
 */
@Repository
public interface CursoRepository extends JpaRepository<Curso, Long> {
}