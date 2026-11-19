package com.example.WEG_Selection.auth.service;

import com.example.WEG_Selection.auth.model.TokenRevogado;
import com.example.WEG_Selection.auth.repository.TokenRevogadoRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.HexFormat;

/** Revoga JWTs sem armazenar seus valores originais, comparando o hash SHA-256 em cada requisição protegida. */
@Service
@RequiredArgsConstructor
public class TokenRevogacaoService {
    private final TokenRevogadoRepository tokenRevogadoRepository;
    private final JwtService jwtService;

    /**
     * Registra a revogação do JWT e remove revogações expiradas já existentes.
     * @param token JWT validado recebido no cabeçalho Bearer
     */
    @Transactional
    public void revogar(String token) {
        OffsetDateTime agora = OffsetDateTime.now(ZoneOffset.UTC);
        tokenRevogadoRepository.deleteByExpiraEmBefore(agora);

        TokenRevogado revogado = new TokenRevogado();
        revogado.setTokenHash(hash(token));
        revogado.setExpiraEm(OffsetDateTime.ofInstant(jwtService.expiracaoDoToken(token), ZoneOffset.UTC));
        tokenRevogadoRepository.save(revogado);
    }

    /**
     * Informa se o JWT foi revogado e continua dentro do período de validade.
     * @param token JWT apresentado na requisição
     * @return {@code true} quando há uma revogação vigente para o token
     */
    @Transactional(readOnly = true)
    public boolean estaRevogado(String token) {
        OffsetDateTime agora = OffsetDateTime.now(ZoneOffset.UTC);
        return tokenRevogadoRepository.existsByTokenHashAndExpiraEmAfter(hash(token), agora);
    }

    /**
     * Remove diariamente os registros de tokens que já expiraram.
     * @return quantidade de registros removidos
     */
    @Scheduled(cron = "0 0 3 * * *", zone = "UTC")
    @Transactional
    public int limparRevogacoesExpiradas() {
        return tokenRevogadoRepository.deleteByExpiraEmBefore(OffsetDateTime.now(ZoneOffset.UTC));
    }

    private String hash(String token) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(token.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException excecao) {
            throw new IllegalStateException("Algoritmo SHA-256 indisponível.", excecao);
        }
    }
}
