package com.example.WEG_Selection.compartilhado.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.Arrays;
import java.util.List;

/**
 * Configuração única de CORS da API (NC-14).
 *
 * <p>Antes, a API aceitava qualquer origem ({@code *}) e não liberava {@code PATCH}, então o
 * navegador bloqueava as rotas {@code PATCH} chamadas pelo front. Agora só as origens
 * listadas em {@code weg-selection.cors.origens} (variável {@code CORS_ORIGENS}, separadas
 * por vírgula) recebem {@code Access-Control-Allow-Origin}; sem a variável, vale só o front
 * local ({@code http://localhost:3000}). O {@code SecurityConfig} usa este bean.</p>
 */
@Configuration
public class CorsConfig {

    private static final List<String> METODOS = List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS");
    private static final List<String> CABECALHOS_ACEITOS = List.of("Authorization", "Content-Type", "Accept");
    private static final List<String> CABECALHOS_EXPOSTOS = List.of("Location");

    /**
     * Regras de CORS aplicadas a todas as rotas.
     *
     * @param origens origens permitidas, separadas por vírgula
     * @return fonte de configuração usada pelo Spring Security
     */
    @Bean
    public CorsConfigurationSource corsConfigurationSource(
            @Value("${weg-selection.cors.origens:http://localhost:3000}") String origens) {
        CorsConfiguration config = new CorsConfiguration();
        config.setAllowedOrigins(Arrays.stream(origens.split(","))
                .map(String::strip)
                .filter(origem -> !origem.isEmpty() && !"*".equals(origem))
                .toList());
        config.setAllowedMethods(METODOS);
        config.setAllowedHeaders(CABECALHOS_ACEITOS);
        config.setExposedHeaders(CABECALHOS_EXPOSTOS);
        config.setMaxAge(3600L);

        UrlBasedCorsConfigurationSource fonte = new UrlBasedCorsConfigurationSource();
        fonte.registerCorsConfiguration("/**", config);
        return fonte;
    }
}
