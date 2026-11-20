package com.example.WEG_Selection.auth.controller;

import com.example.WEG_Selection.auth.dto.LoginRequest;
import com.example.WEG_Selection.auth.dto.UsuarioLogadoResponse;
import com.example.WEG_Selection.auth.dto.LoginResponse;
import com.example.WEG_Selection.auth.dto.ForgotPasswordRequest;
import com.example.WEG_Selection.auth.dto.ForgotPasswordResponse;
import com.example.WEG_Selection.auth.dto.ResetPasswordRequest;
import com.example.WEG_Selection.auth.service.AuthService;
import com.example.WEG_Selection.auth.service.RecuperacaoSenhaService;
import com.example.WEG_Selection.auth.service.TokenRevogacaoService;
import com.example.WEG_Selection.usuario.model.Usuario;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ProblemDetail;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

/**
 * Endpoints públicos de autenticação e recuperação de senha, além do perfil autenticado.
 * As regras de negócio ficam no {@link AuthService}.
 *
 * <p>Atende RF01-A1, RF01-A2, RF01-A3, RF01-A4, RF01-A5, RF01-A6 e RF03-A1 a RF03-A6
 * (specs/000-login-perfis-e-permissoes).</p>
 */
@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
@Tag(name = "Acesso")
public class AuthController {

    private final AuthService authService;
    private final RecuperacaoSenhaService recuperacaoSenhaService;
    private final TokenRevogacaoService tokenRevogacaoService;

    /**
     * Encerra a sessão revogando o bearer token apresentado na requisição.
     * @param cabecalhoAuthorization cabeçalho Bearer validado pelo filtro JWT
     * @return status 204 sem conteúdo
     */
    @PostMapping("/logout")
    @Operation(summary = "Encerra a sessão e revoga o token atual", operationId = "post_auth_logout",
            description = "Permissão exigida: autenticado. Revoga imediatamente o bearer token desta chamada até sua expiração.")
    @SecurityRequirement(name = "bearerAuth")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Sessão encerrada e token revogado"),
            @ApiResponse(responseCode = "401", description = "Não autenticado", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "403", description = "Sem permissão", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    })
    public ResponseEntity<Void> logout(@RequestHeader(HttpHeaders.AUTHORIZATION) String cabecalhoAuthorization) {
        String token = cabecalhoAuthorization.substring("Bearer ".length()).trim();
        tokenRevogacaoService.revogar(token);
        return ResponseEntity.noContent().build();
    }

    /**
     * Solicita a criação e entrega assíncrona de um código de recuperação.
     * @param request e-mail informado pelo usuário
     * @return confirmação genérica com status 202
     */
    @PostMapping("/forgot-password")
    @Operation(summary = "Solicita código de recuperação de senha", operationId = "post_auth_forgot_password",
            description = "Endpoint público. Responde sempre de forma genérica para não revelar se o e-mail está cadastrado.")
    @SecurityRequirements
    @ApiResponses({
            @ApiResponse(responseCode = "202", description = "Solicitação aceita"),
            @ApiResponse(responseCode = "400", description = "Validação", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    })
    public ResponseEntity<ForgotPasswordResponse> solicitarRecuperacao(@Valid @RequestBody ForgotPasswordRequest request) {
        recuperacaoSenhaService.solicitar(request);
        return ResponseEntity.status(HttpStatus.ACCEPTED).body(new ForgotPasswordResponse(
                "Se o e-mail estiver cadastrado, você receberá instruções para redefinir sua senha."));
    }

    /**
     * Redefine a senha quando o código recebido por e-mail ainda é válido.
     * @param request e-mail, código e nova senha
     * @return status 204 sem conteúdo
     */
    @PostMapping("/reset-password")
    @Operation(summary = "Redefine senha com código de recuperação", operationId = "post_auth_reset_password",
            description = "Endpoint público. Código de uso único válido por 15 minutos.")
    @SecurityRequirements
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Senha redefinida"),
            @ApiResponse(responseCode = "400", description = "Validação ou código inválido/expirado/utilizado", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    })
    public ResponseEntity<Void> redefinirSenha(@Valid @RequestBody ResetPasswordRequest request) {
        recuperacaoSenhaService.redefinir(request);
        return ResponseEntity.noContent().build();
    }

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
                    + "usuário inativo respondem 401 com a mesma mensagem genérica. Depois de 5 "
                    + "falhas seguidas em 15 minutos para o mesmo e-mail, o login responde 429 com "
                    + "Retry-After até a janela vencer (NC-19)."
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
                            schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(
                    responseCode = "429",
                    description = "Muitas tentativas; tente de novo após Retry-After segundos",
                    content = @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetail.class)))
    })
    public ResponseEntity<LoginResponse> login(@Valid @RequestBody LoginRequest request) {
        return ResponseEntity.ok(authService.autenticar(request));
    }

    /**
     * Devolve o usuário logado com perfil, permissões efetivas e escopo. Exige autenticação
     * (permissão {@code autenticado}) e apenas delega ao {@link AuthService}; perfil e permissões
     * são relidos do banco a cada chamada, e não do token.
     *
     * @param usuario usuário autenticado, resolvido a partir do filtro JWT (vem do banco)
     * @return {@code 200} com {@link UsuarioLogadoResponse}
     */
    @GetMapping("/me")
    @Operation(
            summary = "Usuário logado",
            operationId = "get_auth_me",
            description = "Permissão exigida: autenticado. Devolve id, nome, perfil, permissões "
                    + "efetivas e escopo do usuário autenticado. Perfil e permissões são lidos do "
                    + "banco a cada requisição, então a troca de perfil vale imediatamente. Nunca "
                    + "devolve senha, hash nem token."
    )
    @SecurityRequirement(name = "bearerAuth")
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Sucesso",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = UsuarioLogadoResponse.class))),
            @ApiResponse(
                    responseCode = "401",
                    description = "Não autenticado",
                    content = @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(
                    responseCode = "403",
                    description = "Sem permissão ou fora do escopo",
                    content = @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetail.class)))
    })
    public ResponseEntity<UsuarioLogadoResponse> me(@AuthenticationPrincipal Usuario usuario) {
        return ResponseEntity.ok(authService.usuarioLogado(usuario.getId()));
    }
}
