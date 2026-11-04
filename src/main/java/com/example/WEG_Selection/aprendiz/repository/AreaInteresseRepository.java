package com.example.WEG_Selection.aprendiz.repository;

import com.example.WEG_Selection.aprendiz.model.AreaInteresse;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

/**
 * Acesso a dados das áreas de interesse que podem ser associadas a aprendizes.
 *
 * <p>Atende RF03 (specs/001-aprendizes-e-turmas).</p>
 */
@Repository
public interface AreaInteresseRepository extends JpaRepository<AreaInteresse, Long> {
}