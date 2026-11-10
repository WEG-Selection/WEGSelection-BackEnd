package com.example.WEG_Selection.curso.controller;

import com.example.WEG_Selection.curso.dto.CursoRequestDTO;
import com.example.WEG_Selection.curso.dto.CursoResponseDTO;
import com.example.WEG_Selection.curso.service.CursoService;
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
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * Endpoints de consulta e manutenção de cursos. O contrato OpenAPI prevê apenas a
 * listagem ({@code GET /cursos}, acesso autenticado); a consulta por id, a criação e a
 * edição são operações implementadas e documentadas conforme o código.
 *
 * <p>Atende RF08-A1 e RF08-A2 (specs/003-oportunidades-e-requisitos) no que diz
 * respeito ao cadastro de cursos e disciplinas usados nos requisitos das vagas.</p>
 */
@RestController
@RequestMapping("/cursos")
@RequiredArgsConstructor
@Tag(name = "Cursos e disciplinas")
public class CursoController {

    private final CursoService cursoService;

    /**
     * Lista cursos de forma paginada.
     *
     * @param pageable paginação ({@code page}/{@code size}) e ordenação
     * @return {@code 200} com a página de cursos
     */
    @GetMapping
    @SecurityRequirement(name = "bearerAuth")
    @Operation(
            summary = "Lista cursos",
            operationId = "get_cursos",
            description = "Permissão exigida: autenticado. Lista os cursos de forma paginada."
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
                            schema = @Schema(implementation = ProblemDetail.class)))
    })
    public ResponseEntity<Page<CursoResponseDTO>> findAll(
            @Parameter(description = "Paginação: page (base 0) e size")
            @ParameterObject Pageable pageable) {
        return ResponseEntity.ok(cursoService.findAll(pageable));
    }

    /**
     * Detalha um curso pelo identificador.
     *
     * <p>Operação ausente do contrato OpenAPI; documentada conforme implementada.</p>
     *
     * @param id identificador do curso
     * @return {@code 200} com o curso
     */
    @GetMapping("/{id}")
    @SecurityRequirement(name = "bearerAuth")
    @Operation(
            summary = "Detalha curso",
            description = "Permissão exigida: autenticado (operação ausente do contrato)."
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Sucesso",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = CursoResponseDTO.class))),
            @ApiResponse(
                    responseCode = "401",
                    description = "Não autenticado",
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
    public ResponseEntity<CursoResponseDTO> findById(
            @Parameter(description = "Id do curso", example = "2")
            @PathVariable Long id) {
        return ResponseEntity.ok(cursoService.findById(id));
    }

    /**
     * Cadastra um curso.
     *
     * <p>Operação ausente do contrato OpenAPI; documentada conforme implementada.</p>
     *
     * @param request dados do curso
     * @return {@code 201} com o curso criado
     */
    @PostMapping
    @SecurityRequirement(name = "bearerAuth")
    @Operation(
            summary = "Cadastra curso",
            description = "Permissão exigida: autenticado (operação ausente do contrato)."
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "201",
                    description = "Sucesso",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = CursoResponseDTO.class))),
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
    public ResponseEntity<CursoResponseDTO> create(
            @io.swagger.v3.oas.annotations.parameters.RequestBody(
                    description = "Dados do curso a cadastrar", required = true)
            @Valid @RequestBody CursoRequestDTO request) {
        CursoResponseDTO response = cursoService.create(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    /**
     * Atualiza os dados de um curso.
     *
     * <p>Operação ausente do contrato OpenAPI; documentada conforme implementada.</p>
     *
     * @param id      identificador do curso
     * @param request dados do curso
     * @return {@code 200} com o curso atualizado
     */
    @PutMapping("/{id}")
    @SecurityRequirement(name = "bearerAuth")
    @Operation(
            summary = "Atualiza curso",
            description = "Permissão exigida: autenticado (operação ausente do contrato)."
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Sucesso",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = CursoResponseDTO.class))),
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
                    responseCode = "404",
                    description = "Não encontrado",
                    content = @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetail.class)))
    })
    public ResponseEntity<CursoResponseDTO> update(
            @Parameter(description = "Id do curso", example = "2")
            @PathVariable Long id,
            @io.swagger.v3.oas.annotations.parameters.RequestBody(
                    description = "Dados do curso a atualizar", required = true)
            @Valid @RequestBody CursoRequestDTO request
    ) {
        return ResponseEntity.ok(cursoService.update(id, request));
    }
}
