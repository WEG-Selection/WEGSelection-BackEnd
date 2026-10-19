package com.example.WEG_Selection.compartilhado.config;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import org.springframework.context.annotation.Configuration;

/**
 * Configuração única do OpenAPI/Swagger: título, versão e o esquema de segurança
 * {@code bearerAuth} (JWT no cabeçalho {@code Authorization}). Espelha o topo de
 * {@code specs/openapi.yaml}.
 *
 * <p>Atende RF01-A1 e RF01-A3 (specs/000-login-perfis-e-permissoes).</p>
 */
@Configuration
@OpenAPIDefinition(
        info = @Info(
                title = "WEG Selection API",
                version = "0.1.0",
                description = "Contrato derivado das specs 000 a 007. Acesso por permissão do perfil; "
                        + "matching por critérios, sem IA."
        )
)
@SecurityScheme(
        name = "bearerAuth",
        type = SecuritySchemeType.HTTP,
        scheme = "bearer",
        bearerFormat = "JWT"
)
public class OpenApiConfig {
}
