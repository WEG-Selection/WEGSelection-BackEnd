package com.example.WEG_Selection.acesso.controller;

import com.example.WEG_Selection.acesso.model.enums.Permissao;
import com.example.WEG_Selection.acesso.service.MatrizPermissoes;
import com.example.WEG_Selection.usuario.model.enums.Role;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Arrays;
import java.util.List;

/**
 * Perfis e suas permissões (matriz fixa): {@code GET /api/v1/perfis}.
 *
 * <p>Somente leitura; a matriz vem de {@link MatrizPermissoes}, a fonte única da verdade
 * (constituição, regra 3). Atende a tela de permissões da spec 000.</p>
 */
@RestController
@RequestMapping("/api/v1/perfis")
@RequiredArgsConstructor
@Tag(name = "Acesso")
public class PerfisController {

    private final MatrizPermissoes matrizPermissoes;

    /**
     * Um perfil e as permissões dele.
     *
     * @param perfil     perfil do usuário
     * @param permissoes permissões do perfil, em ordem alfabética
     */
    @Schema(description = "Perfil e suas permissões")
    public record PerfilResponseDTO(Role perfil, List<String> permissoes) {
    }

    /**
     * Lista os perfis com as permissões.
     *
     * @return {@code 200} com um item por perfil
     */
    @GetMapping
    @PreAuthorize("hasAuthority('USUARIO_GERENCIAR')")
    @SecurityRequirement(name = "bearerAuth")
    @Operation(
            summary = "Perfis e suas permissões (matriz fixa)",
            operationId = "get_perfis",
            description = "Permissão exigida: USUARIO_GERENCIAR. Devolve cada perfil com o conjunto fixo "
                    + "de permissões da matriz (spec 000, seção 4)."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Sucesso",
                    content = @Content(mediaType = "application/json",
                            array = @ArraySchema(schema = @Schema(implementation = PerfilResponseDTO.class)))),
            @ApiResponse(responseCode = "401", description = "Não autenticado",
                    content = @Content(mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "403", description = "Sem permissão ou fora do escopo",
                    content = @Content(mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetail.class)))
    })
    public ResponseEntity<List<PerfilResponseDTO>> listar() {
        List<PerfilResponseDTO> perfis = Arrays.stream(Role.values())
                .map(perfil -> new PerfilResponseDTO(perfil, matrizPermissoes.permissoesDe(perfil).stream()
                        .map(Permissao::name)
                        .sorted()
                        .toList()))
                .toList();
        return ResponseEntity.ok(perfis);
    }
}
