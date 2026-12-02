package com.example.WEG_Selection.aprendiz.controller;

import com.example.WEG_Selection.aprendiz.dto.AreaInteresseDTO;
import com.example.WEG_Selection.aprendiz.dto.ContadorVagasAprendizDTO;
import com.example.WEG_Selection.aprendiz.dto.InteressesAprendizRequestDTO;
import com.example.WEG_Selection.aprendiz.service.AprendizInteressesService;
import com.example.WEG_Selection.usuario.model.Usuario;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Áreas de interesse do aprendiz ({@code /api/v1/aprendizes/{id}/interesses}) e contador de
 * vagas ({@code /api/v1/aprendizes/{id}/vagas/contador}).
 *
 * <p>O catálogo de áreas continua em {@code /api/v1/areas-interesse}. Atende RF05-A7
 * (specs/002-conversas-e-interesses).</p>
 */
@RestController
@RequestMapping("/api/v1/aprendizes")
@RequiredArgsConstructor
@Tag(name = "Aprendizes e turmas")
public class AprendizInteressesController {

    private final AprendizInteressesService service;

    /**
     * Lista as áreas de interesse do aprendiz.
     *
     * @param id      id do aprendiz
     * @param usuario usuário autenticado
     * @return {@code 200} com as áreas
     */
    @GetMapping("/{id}/interesses")
    @PreAuthorize("hasAuthority('APRENDIZ_VISUALIZAR')")
    @SecurityRequirement(name = "bearerAuth")
    @Operation(
            summary = "Lista as áreas de interesse do aprendiz",
            operationId = "get_aprendizes_id_interesses",
            description = "Permissão exigida: APRENDIZ_VISUALIZAR. Áreas de interesse do aprendiz, em "
                    + "ordem de nome. Aprendiz fora do escopo → 403; inexistente → 404."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Sucesso",
                    content = @Content(mediaType = "application/json",
                            array = @ArraySchema(schema = @Schema(implementation = AreaInteresseDTO.class)))),
            @ApiResponse(responseCode = "401", description = "Não autenticado",
                    content = @Content(mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "403", description = "Sem permissão ou fora do escopo",
                    content = @Content(mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "404", description = "Aprendiz não encontrado",
                    content = @Content(mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetail.class)))
    })
    public ResponseEntity<List<AreaInteresseDTO>> listar(
            @Parameter(description = "Id do aprendiz", example = "1") @PathVariable Long id,
            @Parameter(hidden = true) @AuthenticationPrincipal Usuario usuario) {
        return ResponseEntity.ok(service.listar(id, usuario));
    }

    /**
     * Adiciona áreas de interesse ao aprendiz.
     *
     * @param id      id do aprendiz
     * @param request áreas a adicionar
     * @param usuario usuário autenticado
     * @return {@code 200} com todas as áreas do aprendiz
     */
    @PostMapping("/{id}/interesses")
    @PreAuthorize("hasAuthority('APRENDIZ_EDITAR')")
    @SecurityRequirement(name = "bearerAuth")
    @Operation(
            summary = "Adiciona áreas de interesse ao aprendiz",
            operationId = "post_aprendizes_id_interesses",
            description = "Permissão exigida: APRENDIZ_EDITAR. Inclui as áreas informadas e mantém as que "
                    + "o aprendiz já tem; área repetida é ignorada. Área inexistente ou inativa → 400. "
                    + "Devolve todas as áreas do aprendiz."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Sucesso",
                    content = @Content(mediaType = "application/json",
                            array = @ArraySchema(schema = @Schema(implementation = AreaInteresseDTO.class)))),
            @ApiResponse(responseCode = "400", description = "Área inexistente ou inativa, ou lista ausente",
                    content = @Content(mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "401", description = "Não autenticado",
                    content = @Content(mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "403", description = "Sem permissão ou fora do escopo",
                    content = @Content(mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "404", description = "Aprendiz não encontrado",
                    content = @Content(mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetail.class)))
    })
    public ResponseEntity<List<AreaInteresseDTO>> adicionar(
            @Parameter(description = "Id do aprendiz", example = "1") @PathVariable Long id,
            @Valid @RequestBody InteressesAprendizRequestDTO request,
            @Parameter(hidden = true) @AuthenticationPrincipal Usuario usuario) {
        return ResponseEntity.ok(service.adicionar(id, request.areasInteresseIds(), usuario));
    }

    /**
     * Substitui as áreas de interesse do aprendiz (rota do contrato).
     *
     * @param id      id do aprendiz
     * @param request conjunto completo de áreas
     * @param usuario usuário autenticado
     * @return {@code 200} com as áreas do aprendiz
     */
    @PutMapping("/{id}/interesses")
    @PreAuthorize("hasAuthority('APRENDIZ_EDITAR')")
    @SecurityRequirement(name = "bearerAuth")
    @Operation(
            summary = "Substitui as áreas de interesse do aprendiz",
            operationId = "put_aprendizes_id_interesses",
            description = "Permissão exigida: APRENDIZ_EDITAR. Substitui o conjunto inteiro; lista vazia "
                    + "remove todas (RF05-A7). Área inexistente ou inativa → 400."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Sucesso",
                    content = @Content(mediaType = "application/json",
                            array = @ArraySchema(schema = @Schema(implementation = AreaInteresseDTO.class)))),
            @ApiResponse(responseCode = "400", description = "Área inexistente ou inativa, ou lista ausente",
                    content = @Content(mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "401", description = "Não autenticado",
                    content = @Content(mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "403", description = "Sem permissão ou fora do escopo",
                    content = @Content(mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "404", description = "Aprendiz não encontrado",
                    content = @Content(mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetail.class)))
    })
    public ResponseEntity<List<AreaInteresseDTO>> substituir(
            @Parameter(description = "Id do aprendiz", example = "1") @PathVariable Long id,
            @Valid @RequestBody InteressesAprendizRequestDTO request,
            @Parameter(hidden = true) @AuthenticationPrincipal Usuario usuario) {
        return ResponseEntity.ok(service.substituir(id, request.areasInteresseIds(), usuario));
    }

    /**
     * Conta as vagas do aprendiz pelas indicações.
     *
     * @param id      id do aprendiz
     * @param usuario usuário autenticado
     * @return {@code 200} com o contador
     */
    @GetMapping("/{id}/vagas/contador")
    @PreAuthorize("hasAuthority('APRENDIZ_VISUALIZAR')")
    @SecurityRequirement(name = "bearerAuth")
    @Operation(
            summary = "Contador de vagas do aprendiz",
            operationId = "get_aprendizes_id_vagas_contador",
            description = "Permissão exigida: APRENDIZ_VISUALIZAR. Quantas vagas o aprendiz tem, pelas "
                    + "indicações dele: vagas = todas as indicações menos as RETIRADA; também traz em "
                    + "andamento (INDICADA ou EM_ENTREVISTA), aprovadas e a contagem por status. Aprendiz "
                    + "fora do escopo → 403; inexistente → 404."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Sucesso",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ContadorVagasAprendizDTO.class))),
            @ApiResponse(responseCode = "401", description = "Não autenticado",
                    content = @Content(mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "403", description = "Sem permissão ou fora do escopo",
                    content = @Content(mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "404", description = "Aprendiz não encontrado",
                    content = @Content(mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetail.class)))
    })
    public ResponseEntity<ContadorVagasAprendizDTO> contarVagas(
            @Parameter(description = "Id do aprendiz", example = "1") @PathVariable Long id,
            @Parameter(hidden = true) @AuthenticationPrincipal Usuario usuario) {
        return ResponseEntity.ok(service.contarVagas(id, usuario));
    }
}
