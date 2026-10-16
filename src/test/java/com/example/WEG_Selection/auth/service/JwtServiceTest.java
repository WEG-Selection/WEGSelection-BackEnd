package com.example.WEG_Selection.auth.service;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Testa o {@link JwtService}: token válido, expirado e adulterado, além da validação da
 * chave {@code JWT_SECRET} (spec 000, RF01-A1 e RF01-A6).
 *
 * <p>Teste de regra puro, sem banco nem Spring (constituição, regra 5).</p>
 */
class JwtServiceTest {

    private static final String SEGREDO = "segredo-de-teste-com-no-minimo-32-caracteres";
    private static final Long USUARIO_ID = 42L;

    private JwtService jwtService() {
        return new JwtService(SEGREDO, 60);
    }

    @Test
    void rf01_a1_token_valido_e_gerado_e_lido() {
        JwtService jwtService = jwtService();

        String token = jwtService.gerarToken(USUARIO_ID);

        assertTrue(jwtService.validarToken(token));
        assertEquals(USUARIO_ID, jwtService.extrairUsuarioId(token));
    }

    @Test
    void rf01_a6_token_leva_somente_o_id_do_usuario() {
        String token = jwtService().gerarToken(USUARIO_ID);

        Claims claims = Jwts.parser()
                .verifyWith(Keys.hmacShaKeyFor(SEGREDO.getBytes(StandardCharsets.UTF_8)))
                .build()
                .parseSignedClaims(token)
                .getPayload();

        assertEquals(String.valueOf(USUARIO_ID), claims.getSubject());
        assertEquals(Set.of("sub", "iat", "exp"), claims.keySet());
    }

    @Test
    void rf01_a1_token_expirado_e_rejeitado() {
        JwtService jwtService = new JwtService(SEGREDO, -1);

        String token = jwtService.gerarToken(USUARIO_ID);

        assertFalse(jwtService.validarToken(token));
        assertThrows(JwtException.class, () -> jwtService.extrairUsuarioId(token));
    }

    @Test
    void rf01_a6_token_adulterado_e_rejeitado() {
        JwtService jwtService = jwtService();
        String token = jwtService.gerarToken(USUARIO_ID);

        String[] partes = token.split("\\.");
        String assinatura = partes[2];
        int meio = assinatura.length() / 2;
        char original = assinatura.charAt(meio);
        char trocado = original == 'A' ? 'B' : 'A';
        String assinaturaAdulterada =
                assinatura.substring(0, meio) + trocado + assinatura.substring(meio + 1);
        String adulterado = partes[0] + "." + partes[1] + "." + assinaturaAdulterada;

        assertFalse(jwtService.validarToken(adulterado));
        assertThrows(JwtException.class, () -> jwtService.extrairUsuarioId(adulterado));
    }

    @Test
    void rf01_a1_falha_quando_jwt_secret_esta_ausente() {
        IllegalStateException excecao = assertThrows(
                IllegalStateException.class,
                () -> new JwtService("", 60));

        assertTrue(excecao.getMessage().contains("JWT_SECRET"));
    }

    @Test
    void rf01_a1_falha_quando_jwt_secret_e_curto() {
        IllegalStateException excecao = assertThrows(
                IllegalStateException.class,
                () -> new JwtService("curto-demais", 60));

        assertTrue(excecao.getMessage().contains("32"));
    }
}
