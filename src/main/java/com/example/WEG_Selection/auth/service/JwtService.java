package com.example.WEG_Selection.auth.service;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jws;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Date;

/**
 * Serviço responsável por gerar, validar e ler o id do usuário de um token JWT (HS256).
 *
 * <p>O token carrega <strong>somente</strong> o id do usuário no {@code sub}: perfil e
 * permissões nunca entram no token e são relidos do banco a cada requisição, de modo que
 * a troca de perfil vale imediatamente (RF01-A6). A chave é lida da variável de ambiente
 * {@code JWT_SECRET}, e a expiração da propriedade {@code app.jwt.expiration-minutes}
 * (padrão 60 minutos).</p>
 *
 * <p>Atende RF01-A1 e RF01-A6 (specs/000-login-perfis-e-permissoes).</p>
 */
@Service
public class JwtService {

    private static final int TAMANHO_MINIMO_SEGREDO_BYTES = 32;

    private final SecretKey chave;
    private final long expiracaoMinutos;

    /**
     * Cria o serviço validando a chave de assinatura.
     *
     * @param segredo chave HMAC lida de {@code JWT_SECRET}
     * @param expiracaoMinutos validade do token em minutos ({@code app.jwt.expiration-minutes}, padrão 60)
     * @throws IllegalStateException se o segredo estiver ausente ou tiver menos de 32 caracteres
     */
    public JwtService(
            @Value("${JWT_SECRET:}") String segredo,
            @Value("${app.jwt.expiration-minutes:60}") long expiracaoMinutos) {

        if (segredo == null || segredo.isBlank()) {
            throw new IllegalStateException(
                    "A variável de ambiente JWT_SECRET é obrigatória e não foi definida.");
        }

        byte[] segredoBytes = segredo.getBytes(StandardCharsets.UTF_8);
        if (segredoBytes.length < TAMANHO_MINIMO_SEGREDO_BYTES) {
            throw new IllegalStateException(
                    "A variável de ambiente JWT_SECRET deve ter pelo menos 32 caracteres "
                            + "(256 bits) para assinar com HS256.");
        }

        this.chave = Keys.hmacShaKeyFor(segredoBytes);
        this.expiracaoMinutos = expiracaoMinutos;
    }

    /**
     * Gera um token assinado contendo apenas o id do usuário.
     *
     * @param usuarioId id do usuário autenticado
     * @return token JWT compacto (header.payload.signature)
     */
    public String gerarToken(Long usuarioId) {
        Instant agora = Instant.now();
        Instant expiraEm = agora.plus(expiracaoMinutos, ChronoUnit.MINUTES);

        return Jwts.builder()
                .subject(String.valueOf(usuarioId))
                .issuedAt(Date.from(agora))
                .expiration(Date.from(expiraEm))
                .signWith(chave)
                .compact();
    }

    /**
     * Verifica se o token é válido: assinatura correta e dentro da validade.
     *
     * @param token token JWT a ser verificado
     * @return {@code true} se o token for íntegro e não estiver expirado; {@code false} caso contrário
     */
    public boolean validarToken(String token) {
        try {
            lerClaims(token);
            return true;
        } catch (JwtException | IllegalArgumentException e) {
            return false;
        }
    }

    /**
     * Extrai o id do usuário do token, validando assinatura e expiração.
     *
     * @param token token JWT previamente emitido
     * @return id do usuário contido no token
     * @throws JwtException se o token for inválido, adulterado ou expirado
     */
    public Long extrairUsuarioId(String token) {
        Claims claims = lerClaims(token).getPayload();
        return Long.valueOf(claims.getSubject());
    }

    /**
     * Extrai a expiração de um JWT assinado e ainda válido para persistir sua revogação pelo tempo restante.
     * @param token JWT assinado
     * @return instante UTC de expiração
     * @throws JwtException se o token for inválido ou já estiver expirado
     */
    public Instant expiracaoDoToken(String token) {
        return lerClaims(token).getPayload().getExpiration().toInstant();
    }

    /**
     * Instante em que o próximo token emitido expira, somando {@code app.jwt.expiration-minutes}
     * ao agora. Usado para informar a expiração na resposta de login sem expor a chave nem o
     * conteúdo do token (RF01-A1).
     *
     * @return instante de expiração (UTC)
     */
    public Instant expiracaoEm() {
        return Instant.now().plus(expiracaoMinutos, ChronoUnit.MINUTES);
    }

    private Jws<Claims> lerClaims(String token) {
        return Jwts.parser()
                .verifyWith(chave)
                .build()
                .parseSignedClaims(token);
    }
}
