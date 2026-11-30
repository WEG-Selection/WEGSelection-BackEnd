package com.example.WEG_Selection.disciplina.controller;

import com.example.WEG_Selection.disciplina.dto.DisciplinaRequestDTO;
import com.example.WEG_Selection.disciplina.dto.DisciplinaResponseDTO;
import com.example.WEG_Selection.disciplina.service.DisciplinaService;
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
 * Endpoints de consulta e manutenção de disciplinas. O contrato define apenas
 * {@code GET /disciplinas}; a consulta por id e a criação/edição são operações
 * adicionais implementadas e documentadas conforme o código.
 *
 * <p>Atende RF08-A1 e RF08-A2 (specs/003-oportunidades-e-requisitos).</p>
 */
@RestController
@RequestMapping("/api/v1/disciplinas")
@RequiredArgsConstructor
@Tag(name = "Aprendizes e turmas")
public class DisciplinaController {

    private final DisciplinaService disciplinaService;

    /**
     * Lista disciplinas de forma paginada.
     *
     * <p>O contrato prevê o filtro {@code cursoId}; o código atual aplica apenas a
     * paginação.</p>
     *
     * @param pageable paginação e ordenação
     * @return {@code 200} com a página de disciplinas
     */
    @GetMapping
    @SecurityRequirement(name = "bearerAuth")
    @Operation(
            summary = "Lista disciplinas",
            operationId = "get_disciplinas",
            description = "Permissão exigida: autenticado. O contrato prevê o filtro cursoId; "
                    + "o código atual aplica apenas a paginação."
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
    public ResponseEntity<Page<DisciplinaResponseDTO>> findAll(
            @ParameterObject Pageable pageable) {
        return ResponseEntity.ok(disciplinaService.findAll(pageable));
    }

    /**
     * Detalha uma disciplina pelo identificador.
     *
     * @param id identificador da disciplina
     * @return {@code 200} com a disciplina
     */
    @GetMapping("/{id}")
    @SecurityRequirement(name = "bearerAuth")
    @Operation(
            summary = "Detalha disciplina",
            operationId = "get_disciplinas_id",
            description = "Rota ausente no contrato OpenAPI; documentada conforme implementada."
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Sucesso",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = DisciplinaResponseDTO.class))),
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
    public ResponseEntity<DisciplinaResponseDTO> findById(
            @Parameter(description = "Id da disciplina", example = "7")
            @PathVariable Long id) {
        return ResponseEntity.ok(disciplinaService.findById(id));
    }

    /**
     * Cria uma disciplina, vinculando-a ao curso informado quando houver.
     *
     * @param request dados da disciplina
     * @return {@code 201} com a disciplina criada
     */
    @PostMapping
    @SecurityRequirement(name = "bearerAuth")
    @Operation(
            summary = "Cria disciplina",
            operationId = "post_disciplinas",
            description = "Rota ausente no contrato OpenAPI; documentada conforme implementada."
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "201",
                    description = "Sucesso",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = DisciplinaResponseDTO.class))),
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
                    description = "Curso não encontrado",
                    content = @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetail.class)))
    })
    public ResponseEntity<DisciplinaResponseDTO> create(
            @io.swagger.v3.oas.annotations.parameters.RequestBody(
                    description = "Dados da disciplina a criar", required = true)
            @Valid @RequestBody DisciplinaRequestDTO request) {
        DisciplinaResponseDTO response = disciplinaService.create(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    /**
     * Atualiza uma disciplina, incluindo a troca ou remoção do curso vinculado.
     *
     * @param id      identificador da disciplina
     * @param request dados da disciplina
     * @return {@code 200} com a disciplina atualizada
     */
    @PutMapping("/{id}")
    @SecurityRequirement(name = "bearerAuth")
    @Operation(
            summary = "Atualiza disciplina",
            operationId = "put_disciplinas_id",
            description = "Rota ausente no contrato OpenAPI; documentada conforme implementada."
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Sucesso",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = DisciplinaResponseDTO.class))),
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
                    description = "Disciplina ou curso não encontrado",
                    content = @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetail.class)))
    })
    public ResponseEntity<DisciplinaResponseDTO> update(
            @Parameter(description = "Id da disciplina", example = "7")
            @PathVariable Long id,
            @io.swagger.v3.oas.annotations.parameters.RequestBody(
                    description = "Dados da disciplina a atualizar", required = true)
            @Valid @RequestBody DisciplinaRequestDTO request
    ) {
        return ResponseEntity.ok(disciplinaService.update(id, request));
    }
}
