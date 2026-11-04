package com.example.WEG_Selection.interesse.repository;

import com.example.WEG_Selection.interesse.model.Interesse;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

/**
 * Acesso a dados das áreas de interesse ({@code area_interesse}).
 *
 * <p>Atende RF05-A7 (specs/002-conversas-e-interesses).</p>
 */
public interface InteresseRepository extends JpaRepository<Interesse, Long> {

    /**
     * Lista apenas as áreas de interesse ativas.
     *
     * @return áreas de interesse com {@code ativo=true}
     */
    List<Interesse> findByAtivoTrue();
}
