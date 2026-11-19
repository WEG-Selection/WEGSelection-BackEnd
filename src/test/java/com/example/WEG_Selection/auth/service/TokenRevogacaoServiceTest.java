package com.example.WEG_Selection.auth.service;

import com.example.WEG_Selection.auth.repository.TokenRevogadoRepository;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.HexFormat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/** Testes da revogação de sessão JWT (spec 000, RF01-A4). */
class TokenRevogacaoServiceTest {
    private final TokenRevogadoRepository repository = mock(TokenRevogadoRepository.class);
    private final JwtService jwtService = mock(JwtService.class);
    private final TokenRevogacaoService service = new TokenRevogacaoService(repository, jwtService);

    @Test
    void rf01_a4_registra_hash_do_token_e_sua_expiracao() throws Exception {
        String token = "jwt-ficticio-secreto";
        Instant expiracao = Instant.parse("2026-11-19T20:00:00Z");
        when(jwtService.expiracaoDoToken(token)).thenReturn(expiracao);

        service.revogar(token);

        String hashEsperado = HexFormat.of().formatHex(
                MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.UTF_8)));
        verify(repository).deleteByExpiraEmBefore(any());
        verify(repository).save(argThat(registro -> registro.getTokenHash().equals(hashEsperado)
                && registro.getExpiraEm().toInstant().equals(expiracao)));
    }

    @Test
    void rf01_a4_consulta_revogacao_usando_hash_sha256() throws Exception {
        String token = "jwt-ficticio-secreto";
        String hashEsperado = HexFormat.of().formatHex(
                MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.UTF_8)));
        when(repository.existsByTokenHashAndExpiraEmAfter(eq(hashEsperado), any())).thenReturn(true);

        assertTrue(service.estaRevogado(token));
        verify(repository).existsByTokenHashAndExpiraEmAfter(eq(hashEsperado), any());
    }
}
