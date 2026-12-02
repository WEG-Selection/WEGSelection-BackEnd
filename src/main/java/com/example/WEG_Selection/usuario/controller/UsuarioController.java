package com.example.WEG_Selection.usuario.controller;

import java.net.URI;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;
import com.example.WEG_Selection.usuario.dto.UsuarioPermissoesResponseDTO;
import com.example.WEG_Selection.usuario.dto.UsuarioRequestDTO;
import com.example.WEG_Selection.usuario.dto.UsuarioResponseDTO;
import com.example.WEG_Selection.usuario.dto.UsuarioUpdateRequestDTO;
import com.example.WEG_Selection.usuario.service.UsuarioService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

/**
 * Endpoints de gerenciamento de colaboradores (spec 000, RF02). Apenas expõe as operações e
 * delega as regras ao {@link UsuarioService}, sem lógica de negócio própria.
 *
 * <p>Atende RF02-A1, RF02-A2, RF02-A3, RF02-A4 e RF02-A5
 * (specs/000-login-perfis-e-permissoes). Todas as rotas exigem {@code USUARIO_GERENCIAR}
 * (RF02-A8; NC-03).</p>
 */
@RestController
@RequestMapping("/api/v1/usuarios")
@PreAuthorize("hasAuthority('USUARIO_GERENCIAR')")
@RequiredArgsConstructor
@Tag(name = "Acesso")
public class UsuarioController {

    private final UsuarioService usuarioService;

    /**
     * Lista colaboradores de forma paginada.
     *
     * @param pageable paginação e ordenação ({@code page}/{@code size})
     * @return {@code 200} com a página de usuários
     */
    @GetMapping
    @Operation(
            summary = "Lista colaboradores",
            operationId = "get_usuarios",
            description = "Permissão exigida: USUARIO_GERENCIAR. Lista colaboradores de forma "
                    + "paginada, usando os parâmetros page e size. O contrato prevê também os "
                    + "filtros busca, role e ativo."
    )
    @SecurityRequirement(name = "bearerAuth")
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Sucesso",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = Page.class))),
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
    public ResponseEntity<Page<UsuarioResponseDTO>> findAll(Pageable pageable) {
        return ResponseEntity.ok(usuarioService.findAll(pageable));
    }

    /**
     * Detalha um colaborador pelo identificador.
     *
     * @param id identificador do usuário
     * @return {@code 200} com o usuário encontrado
     */
    @GetMapping("/{id}")
    @Operation(
            summary = "Detalha colaborador",
            operationId = "get_usuarios_id",
            description = "Permissão exigida: USUARIO_GERENCIAR. Devolve os dados cadastrais do "
                    + "colaborador informado, sem senha nem hash."
    )
    @SecurityRequirement(name = "bearerAuth")
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Sucesso",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = UsuarioResponseDTO.class))),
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
                            schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(
                    responseCode = "404",
                    description = "Não encontrado",
                    content = @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetail.class)))
    })
    public ResponseEntity<UsuarioResponseDTO> findById(
            @Parameter(description = "Identificador do usuário.", example = "1")
            @PathVariable Long id) {
        return ResponseEntity.ok(usuarioService.findById(id));
    }

    /**
     * Cadastra um colaborador, gravando a senha apenas como hash BCrypt.
     *
     * @param request dados do cadastro
     * @return {@code 201} com o colaborador criado
     */
    @PostMapping
    @Operation(
            summary = "Cria colaborador",
            operationId = "post_usuarios",
            description = "Permissão exigida: USUARIO_GERENCIAR. Cadastra um colaborador com nome, "
                    + "e-mail e matrícula únicos, perfil, unidade e turmas. A senha é gravada apenas "
                    + "como hash BCrypt (RF01-A5) e nunca retorna na resposta."
    )
    @SecurityRequirement(name = "bearerAuth")
    @ApiResponses({
            @ApiResponse(
                    responseCode = "201",
                    description = "Criado; o cabeçalho Location aponta para o recurso (RFC 9110)",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = UsuarioResponseDTO.class))),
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
                    responseCode = "403",
                    description = "Sem permissão ou fora do escopo",
                    content = @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(
                    responseCode = "409",
                    description = "Conflito (duplicidade ou estado inválido)",
                    content = @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetail.class)))
    })
    public ResponseEntity<UsuarioResponseDTO> create(@Valid @RequestBody UsuarioRequestDTO request) {
        UsuarioResponseDTO response = usuarioService.create(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(response.id())
                .toUri();
        return ResponseEntity.created(location).body(response);
    }

    /**
     * Substitui os dados de um colaborador.
     *
     * <p>Operação existente no código, mas <strong>não prevista</strong> em
     * {@code specs/openapi.yaml}; documentada como está, sem inventar permissão de contrato.</p>
     *
     * @param id identificador do usuário
     * @param request dados completos do usuário
     * @return {@code 200} com o usuário atualizado
     */
    @PutMapping("/{id}")
    @Operation(
            summary = "Substitui os dados de um colaborador",
            description = "Operação não prevista no contrato OpenAPI (o contrato define PATCH para "
                    + "edição). Mantida como está; não há x-permission de contrato associada. "
                    + "Substitui os dados do colaborador informado."
    )
    @SecurityRequirement(name = "bearerAuth")
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Sucesso",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = UsuarioResponseDTO.class))),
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
                    responseCode = "403",
                    description = "Sem permissão ou fora do escopo",
                    content = @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(
                    responseCode = "404",
                    description = "Não encontrado",
                    content = @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetail.class)))
    })
    public ResponseEntity<UsuarioResponseDTO> fullUpdate(
            @Parameter(description = "Identificador do usuário.", example = "1")
            @PathVariable Long id,
            @Valid @RequestBody UsuarioUpdateRequestDTO request
    ) {
        return ResponseEntity.ok(usuarioService.fullUpdate(id, request));
    }

    /**
     * Edita parcialmente os dados, o perfil ou a ativação de um colaborador.
     *
     * @param id identificador do usuário
     * @param partialRequest campos a atualizar (os nulos são ignorados)
     * @return {@code 200} com o usuário atualizado
     */
    @PatchMapping("/{id}")
    @Operation(
            summary = "Edita dados, perfil ou ativa/desativa",
            operationId = "patch_usuarios_id",
            description = "Permissão exigida: USUARIO_GERENCIAR. Atualiza apenas os campos "
                    + "informados. A troca de perfil grava auditoria (RF02-A5) e não é permitida "
                    + "para o último ADMINISTRADOR ativo (RF02-A7, resposta 422)."
    )
    @SecurityRequirement(name = "bearerAuth")
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Sucesso",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = UsuarioResponseDTO.class))),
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
                    responseCode = "403",
                    description = "Sem permissão ou fora do escopo",
                    content = @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(
                    responseCode = "404",
                    description = "Não encontrado",
                    content = @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(
                    responseCode = "422",
                    description = "Regra de negócio violada",
                    content = @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetail.class)))
    })
    public ResponseEntity<UsuarioResponseDTO> partialUpdate(
            @Parameter(description = "Identificador do usuário.", example = "1")
            @PathVariable Long id,
            @Valid @RequestBody UsuarioUpdateRequestDTO partialRequest
    ) {
        return ResponseEntity.ok(usuarioService.partialUpdate(id, partialRequest));
    }

    /**
     * Devolve as permissões do perfil do usuário (somente leitura).
     *
     * @param id identificador do usuário
     * @return {@code 200} com perfil e escopo do usuário
     */
    @GetMapping("/{id}/permissoes")
    @Operation(
            summary = "Permissões do perfil do usuário (somente leitura)",
            operationId = "get_usuarios_id_permissoes",
            description = "Permissão exigida: USUARIO_GERENCIAR. Devolve as permissões do perfil "
                    + "do usuário, conforme a matriz fixa perfil -> permissões (RF02-A4)."
    )
    @SecurityRequirement(name = "bearerAuth")
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Sucesso",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = UsuarioPermissoesResponseDTO.class))),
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
                            schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(
                    responseCode = "404",
                    description = "Não encontrado",
                    content = @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetail.class)))
    })
    public ResponseEntity<UsuarioPermissoesResponseDTO> findPermissoesByUsuarioId(
            @Parameter(description = "Identificador do usuário.", example = "1")
            @PathVariable Long id) {
        return ResponseEntity.ok(usuarioService.findPermissoesByUsuarioId(id));
    }

    /**
     * Desativa um colaborador (não apaga o registro), preservando o histórico.
     *
     * @param id identificador do usuário
     * @return {@code 204} sem conteúdo quando desativado
     */
    @DeleteMapping("/{id}")
    @Operation(
            summary = "Desativa colaborador",
            operationId = "delete_usuarios_id",
            description = "Permissão exigida: USUARIO_GERENCIAR. Desativa o colaborador informado: ele não "
                    + "faz mais login e o histórico é preservado (RF02-A3). "
                    + "Não é permitido desativar o último ADMINISTRADOR ativo (RF02-A7, resposta 422)."
    )
    @SecurityRequirement(name = "bearerAuth")
    @ApiResponses({
            @ApiResponse(
                    responseCode = "204",
                    description = "Desativado com sucesso"),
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
                            schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(
                    responseCode = "404",
                    description = "Não encontrado",
                    content = @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(
                    responseCode = "422",
                    description = "Regra de negócio violada",
                    content = @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetail.class)))
    })
    public ResponseEntity<Void> delete(
            @Parameter(description = "Identificador do usuário.", example = "1")
            @PathVariable Long id) {
        usuarioService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
