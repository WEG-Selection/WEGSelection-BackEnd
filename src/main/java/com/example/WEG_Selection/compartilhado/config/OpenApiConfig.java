package com.example.WEG_Selection.compartilhado.config;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import org.springframework.context.annotation.Configuration;

/**
 * Configuração única do OpenAPI/Swagger: título, versão e o esquema de segurança
 * {@code bearerAuth} (JWT no cabeçalho {@code Authorization}). Espelha o topo de
 * {@code specs/openapi.yaml}, que declara a segurança <strong>global</strong> (todas as
 * operações autenticadas por padrão). Por isso o {@code bearerAuth} é exigido em todo o
 * contrato; o único endpoint público, {@code POST /api/v1/auth/login}, sobrescreve com
 * {@code security: []} via {@link io.swagger.v3.oas.annotations.security.SecurityRequirements}.
 *
 * <p>Sem essa exigência global, o Swagger UI não envia o {@code Authorization} nas operações
 * que não declaram o requisito, gerando 401 indevido no navegador apesar do token ser válido.</p>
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
        ),
        security = @SecurityRequirement(name = "bearerAuth")
)
@SecurityScheme(
        name = "bearerAuth",
        type = SecuritySchemeType.HTTP,
        scheme = "bearer",
        bearerFormat = "JWT"
)
public class OpenApiConfig {
}
