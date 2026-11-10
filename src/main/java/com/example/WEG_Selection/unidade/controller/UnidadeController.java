package com.example.WEG_Selection.unidade.controller;

import com.example.WEG_Selection.unidade.dto.UnidadeResponseDTO;
import com.example.WEG_Selection.unidade.service.UnidadeService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;


/**
 * Endpoint de consulta das unidades da WEG. A rota é exposta em {@code /v1/unidades},
 * enquanto o contrato declara {@code /unidades}; a listagem é paginada e exige apenas
 * autenticação.
 *
 * <p>Atende RF03-A1 e RF03-A2 (specs/001-aprendizes-e-turmas).</p>
 */
@RequiredArgsConstructor
@RestController
@RequestMapping("/v1/unidades")
@Tag(name = "Aprendizes e turmas")
public class UnidadeController {

    private final UnidadeService unidadeService;

    /**
     * Lista as unidades de forma paginada.
     *
     * @param pageable paginação ({@code page}/{@code size}) e ordenação
     * @return {@code 200} com a página de unidades
     */
    @GetMapping
    @SecurityRequirement(name = "bearerAuth")
    @Operation(
            summary = "Lista unidades",
            operationId = "get_unidades",
            description = "Permissão exigida: autenticado. Lista as unidades de forma paginada. "
                    + "Rota implementada em /v1/unidades (o contrato prevê /unidades)."
    )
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
    public ResponseEntity<Page<UnidadeResponseDTO>> findAll(
            @ParameterObject Pageable pageable
    ){
        return ResponseEntity.ok(unidadeService.findAll(pageable));
    }

}
