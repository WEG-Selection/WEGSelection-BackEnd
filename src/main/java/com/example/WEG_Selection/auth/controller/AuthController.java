package com.example.WEG_Selection.auth.controller;

import com.example.WEG_Selection.auth.dto.LoginRequest;
import com.example.WEG_Selection.auth.dto.LoginResponse;
import com.example.WEG_Selection.auth.service.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Endpoint de autenticação. É o <strong>único</strong> endpoint público da API: apenas delega
 * ao {@link AuthService}, sem regra de negócio.
 *
 * <p>Atende RF01-A1, RF01-A2 e RF01-A5 (specs/000-login-perfis-e-permissoes).</p>
 */
@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
@Tag(name = "Acesso")
public class AuthController {

    private final AuthService authService;

    /**
     * Autentica o usuário e devolve o token de acesso com perfil e permissões.
     *
     * @param request credenciais (e-mail e senha)
     * @return {@code 200} com {@link LoginResponse}
     */
    @PostMapping("/login")
    @Operation(
            summary = "Autentica e devolve o token",
            operationId = "post_auth_login",
            description = "Endpoint público. Credenciais válidas de usuário ativo devolvem o token "
                    + "com expiração, perfil e permissões. E-mail inexistente, senha incorreta ou "
                    + "usuário inativo respondem 401 com a mesma mensagem genérica."
    )
    @SecurityRequirements
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Sucesso",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = LoginResponse.class))),
            @ApiResponse(
                    responseCode = "400",
                    description = "Validação",
                    content = @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(
                    responseCode = "401",
                    description = "Não autenticado",
                    content = @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetail.class)))
    })
    public ResponseEntity<LoginResponse> login(@Valid @RequestBody LoginRequest request) {
        return ResponseEntity.ok(authService.autenticar(request));
    }
}
