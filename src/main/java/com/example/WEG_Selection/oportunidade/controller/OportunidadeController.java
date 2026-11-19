package com.example.WEG_Selection.oportunidade.controller;

import java.net.URI;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;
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
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * Endpoints de cadastro, consulta e edição de oportunidades. A listagem aplica os filtros
 * do código atual ({@code termo}, {@code local}, {@code status} e {@code area}), que diferem
 * dos filtros do contrato ({@code busca}, {@code unidadeId}, {@code disponivel}, {@code status}
 * e {@code area}). As rotas de alteração de status e de coordenadores previstas no contrato
 * ainda não estão implementadas.
 *
 * <p>Atende RF08-A1, RF10-A1 e RF10-A2 (specs/003-oportunidades-e-requisitos).</p>
 */
@RestController
@RequestMapping("/api/v1/oportunidades")
@RequiredArgsConstructor
@Tag(name = "Oportunidades")
public class OportunidadeController {

    private final OportunidadeService oportunidadeService;

    /**
     * Lista oportunidades de forma paginada com filtros opcionais combinados com E.
     *
     * <p>O contrato prevê os filtros {@code status}, {@code area}, {@code unidadeId},
     * {@code disponivel} e {@code busca}; o código implementa {@code termo} (título e
     * descrição), {@code local}, {@code status} e {@code area} (RF10-A1).</p>
     *
     * @param termo    trecho do título ou da descrição, ou vazio
     * @param local    trecho do local de trabalho, ou vazio
     * @param status   status exato da oportunidade, ou vazio
     * @param area     trecho da área, ou vazio
     * @param pageable paginação e ordenação
     * @return {@code 200} com a página de oportunidades
     */
    @GetMapping
    @PreAuthorize("hasAuthority('OPORTUNIDADE_VISUALIZAR')")
    @SecurityRequirement(name = "bearerAuth")
    @Operation(
            summary = "Lista oportunidades",
            operationId = "get_oportunidades",
            description = "Permissão exigida: OPORTUNIDADE_VISUALIZAR. Filtros opcionais "
                    + "combinados com E. O código usa termo, local, status e area; o contrato "
                    + "prevê status, area, unidadeId, disponivel e busca (RF10-A1)."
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
            @Parameter(description = "Trecho do título ou da descrição", example = "desenvolvedor")
            @RequestParam(required = false) String termo,
            @Parameter(description = "Trecho do local de trabalho", example = "Jaraguá do Sul")
            @RequestParam(required = false) String local,
            @Parameter(description = "Status exato da oportunidade", example = "ABERTA")
            @RequestParam(required = false) String status,
            @Parameter(description = "Trecho da área", example = "Tecnologia")
            @RequestParam(required = false) String area,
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
    @PreAuthorize("hasAuthority('OPORTUNIDADE_VISUALIZAR')")
    @SecurityRequirement(name = "bearerAuth")
    @Operation(
            summary = "Detalha oportunidade",
            operationId = "get_oportunidades_id",
            description = "Permissão exigida: OPORTUNIDADE_VISUALIZAR. Traz os dados da vaga, "
                    + "os requisitos (obrigatório/desejável) e os coordenadores (RF10-A2)."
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
            @Parameter(description = "Id da oportunidade", example = "1")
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
    @PreAuthorize("hasAuthority('OPORTUNIDADE_CRIAR')")
    @SecurityRequirement(name = "bearerAuth")
    @Operation(
            summary = "Cadastra oportunidade",
            operationId = "post_oportunidades",
            description = "Permissão exigida: OPORTUNIDADE_CRIAR. Título é obrigatório e "
                    + "limitado a 200 caracteres; requisitos, criador e coordenadores são "
                    + "vinculados quando informados (RF08-A1)."
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "201",
                    description = "Criado; o cabeçalho Location aponta para o recurso (RFC 9110)",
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
                            schema = @Schema(implementation = ProblemDetail.class)))
    })
    public ResponseEntity<OportunidadeResponseDTO> create(
            @io.swagger.v3.oas.annotations.parameters.RequestBody(
                    description = "Dados da oportunidade a cadastrar", required = true)
            @Valid @RequestBody OportunidadeRequestDTO request) {
        OportunidadeResponseDTO response = oportunidadeService.create(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(response.id())
                .toUri();
        return ResponseEntity.created(location).body(response);
    }

    /**
     * Atualiza uma oportunidade, substituindo os requisitos existentes pelos informados.
     *
     * @param id      identificador da oportunidade
     * @param request dados da oportunidade
     * @return {@code 200} com a oportunidade atualizada
     */
    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('OPORTUNIDADE_EDITAR')")
    @SecurityRequirement(name = "bearerAuth")
    @Operation(
            summary = "Edita oportunidade",
            operationId = "put_oportunidades_id",
            description = "Permissão exigida: OPORTUNIDADE_EDITAR. Os requisitos atuais são "
                    + "removidos e recriados a partir do corpo da requisição (RF08-A1)."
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
                    description = "Não encontrado",
                    content = @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetail.class)))
    })
    public ResponseEntity<OportunidadeResponseDTO> update(
            @Parameter(description = "Id da oportunidade", example = "1")
            @PathVariable Long id,
            @io.swagger.v3.oas.annotations.parameters.RequestBody(
                    description = "Dados da oportunidade a atualizar", required = true)
            @Valid @RequestBody OportunidadeRequestDTO request
    ) {
        return ResponseEntity.ok(oportunidadeService.update(id, request));
    }


}
