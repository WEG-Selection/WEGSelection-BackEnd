package com.example.WEG_Selection.oportunidade.controller;

import com.example.WEG_Selection.oportunidade.dto.OportunidadeRequestDTO;
import com.example.WEG_Selection.oportunidade.dto.OportunidadeResponseDTO;
import com.example.WEG_Selection.oportunidade.service.OportunidadeService;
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
 * Endpoints de cadastro, consulta e edição de oportunidades. As rotas e permissões
 * espelham o contrato da spec 003.
 *
 * <p>Atende RF08 (cadastro), RF09 (validação) e RF10 (consulta e filtragem)
 * (specs/003-oportunidades-e-requisitos).</p>
 */
@RestController
@RequestMapping("/oportunidades")
@RequiredArgsConstructor
@Tag(name = "Oportunidades e requisitos")
public class OportunidadeController {

    private final OportunidadeService oportunidadeService;

    /**
     * Lista oportunidades com filtros opcionais. O contrato prevê {@code status},
     * {@code area}, {@code unidadeId}, {@code disponivel} e {@code busca}; o código atual
     * aplica {@code termo}, {@code local}, {@code status} e {@code area}.
     *
     * @param termo    filtro por título ou descrição (opcional)
     * @param local    filtro por local de trabalho (opcional)
     * @param status   filtro por status (opcional)
     * @param area     filtro por área (opcional)
     * @param pageable paginação e ordenação
     * @return {@code 200} com a página de oportunidades
     */
    @GetMapping
    @SecurityRequirement(name = "bearerAuth")
    @Operation(
            summary = "Lista oportunidades (com filtros)",
            operationId = "get_oportunidades",
            description = "Permissão exigida: OPORTUNIDADE_VISUALIZAR. Filtros implementados: "
                    + "termo (título/descrição), local, status e area. Os filtros unidadeId, "
                    + "disponivel e busca do contrato ainda não são aplicados."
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
    public ResponseEntity<Page<OportunidadeResponseDTO>> findAll(
            @Parameter(description = "Busca por título ou descrição", example = "desenvolvedor")
            @RequestParam(required = false) String termo,
            @Parameter(description = "Filtro por local de trabalho", example = "Jaraguá do Sul")
            @RequestParam(required = false) String local,
            @Parameter(description = "Filtro por status", example = "ABERTA")
            @RequestParam(required = false) String status,
            @Parameter(description = "Filtro por área", example = "Tecnologia")
            @RequestParam(required = false) String area,
            @Parameter(description = "Paginação: page (base 0) e size")
            @ParameterObject Pageable pageable
    ) {
        return ResponseEntity.ok(oportunidadeService.buscar(termo, local, status, area, pageable));
    }

    /**
     * Detalha uma oportunidade pelo identificador, incluindo requisitos e coordenadores.
     *
     * @param id identificador da oportunidade
     * @return {@code 200} com a oportunidade
     */
    @GetMapping("/{id}")
    @SecurityRequirement(name = "bearerAuth")
    @Operation(
            summary = "Detalha oportunidade",
            operationId = "get_oportunidades_id",
            description = "Permissão exigida: OPORTUNIDADE_VISUALIZAR. Retorna detalhes, "
                    + "requisitos, perfil de pesos e coordenadores."
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Sucesso",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = OportunidadeResponseDTO.class))),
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
    public ResponseEntity<OportunidadeResponseDTO> findById(
            @Parameter(description = "Id da oportunidade", example = "10")
            @PathVariable Long id) {
        return ResponseEntity.ok(oportunidadeService.findById(id));
    }

    /**
     * Cadastra uma oportunidade com seus requisitos e coordenadores.
     *
     * @param request dados da oportunidade
     * @return {@code 201} com a oportunidade criada
     */
    @PostMapping
    @SecurityRequirement(name = "bearerAuth")
    @Operation(
            summary = "Cadastra oportunidade",
            operationId = "post_oportunidades",
            description = "Permissão exigida: OPORTUNIDADE_CRIAR. Cria a vaga com requisitos "
                    + "(técnicos/comportamentais), perfil de pesos e coordenadores."
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "201",
                    description = "Sucesso",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = OportunidadeResponseDTO.class))),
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
                    description = "Usuário ou disciplina não encontrado",
                    content = @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetail.class)))
    })
    public ResponseEntity<OportunidadeResponseDTO> create(
            @io.swagger.v3.oas.annotations.parameters.RequestBody(
                    description = "Dados da oportunidade a cadastrar", required = true)
            @Valid @RequestBody OportunidadeRequestDTO request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(oportunidadeService.create(request));
    }

    /**
     * Atualiza uma oportunidade, substituindo a lista de requisitos.
     *
     * @param id      identificador da oportunidade
     * @param request dados da oportunidade
     * @return {@code 200} com a oportunidade atualizada
     */
    @PutMapping("/{id}")
    @SecurityRequirement(name = "bearerAuth")
    @Operation(
            summary = "Atualiza oportunidade",
            operationId = "put_oportunidades_id",
            description = "Permissão exigida: OPORTUNIDADE_EDITAR. Os requisitos informados "
                    + "substituem os anteriores."
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Sucesso",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = OportunidadeResponseDTO.class))),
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
                    description = "Oportunidade, usuário ou disciplina não encontrado",
                    content = @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetail.class)))
    })
    public ResponseEntity<OportunidadeResponseDTO> update(
            @Parameter(description = "Id da oportunidade", example = "10")
            @PathVariable Long id,
            @io.swagger.v3.oas.annotations.parameters.RequestBody(
                    description = "Dados da oportunidade a atualizar", required = true)
            @Valid @RequestBody OportunidadeRequestDTO request
    ) {
        return ResponseEntity.ok(oportunidadeService.update(id, request));
    }
}
