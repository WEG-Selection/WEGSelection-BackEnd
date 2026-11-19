package com.example.WEG_Selection.auth.repository;

import com.example.WEG_Selection.auth.model.TokenRevogado;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.OffsetDateTime;

/** Consulta e limpeza dos hashes de JWT revogados. Atende RF01-A4. */
public interface TokenRevogadoRepository extends JpaRepository<TokenRevogado, Long> {
    /**
     * Verifica se o token está na lista de revogação e ainda não expirou.
     * @param tokenHash hash SHA-256 do JWT
     * @param agora instante atual
     * @return {@code true} se houver uma revogação ainda válida
     */
    boolean existsByTokenHashAndExpiraEmAfter(String tokenHash, OffsetDateTime agora);

    /**
     * Remove registros de tokens cuja validade já terminou.
     * @param agora instante atual
     * @return quantidade de registros removidos
     */
    int deleteByExpiraEmBefore(OffsetDateTime agora);
}
