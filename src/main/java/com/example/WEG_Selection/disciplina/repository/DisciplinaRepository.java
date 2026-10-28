package com.example.WEG_Selection.disciplina.repository;

import com.example.WEG_Selection.disciplina.model.Disciplina;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * Acesso a dados das disciplinas. O curso é carregado junto nas consultas usadas
 * pelo mapper, evitando N+1.
 *
 * <p>Atende RF08-A1 (specs/003-oportunidades-e-requisitos).</p>
 */
@Repository
public interface DisciplinaRepository extends JpaRepository<Disciplina, Long> {

    /**
     * Lista as disciplinas de um curso.
     *
     * @param cursoId id do curso
     * @return disciplinas do curso
     */
    List<Disciplina> findByCursoId(Long cursoId);

    /**
     * Lista disciplinas com o curso carregado.
     *
     * @param pageable paginação e ordenação
     * @return página de disciplinas com curso carregado
     */
    @EntityGraph(attributePaths = "curso")
    Page<Disciplina> findAll(Pageable pageable);

    /**
     * Busca uma disciplina com o curso carregado.
     *
     * @param id identificador da disciplina
     * @return disciplina com curso carregado, se existir
     */
    @EntityGraph(attributePaths = "curso")
    Optional<Disciplina> findById(Long id);
}
