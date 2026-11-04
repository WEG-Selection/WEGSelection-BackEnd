package com.example.WEG_Selection.turma.controller;

import com.example.WEG_Selection.aprendiz.dto.AprendizInTurmaDTO;
import com.example.WEG_Selection.turma.dto.TurmaResumo;
import com.example.WEG_Selection.turma.dto.TurmaUpdateRequestDTO;
import com.example.WEG_Selection.turma.model.enums.Turno;
import com.example.WEG_Selection.turma.service.TurmaService;
import com.example.WEG_Selection.usuario.model.Usuario;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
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
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import com.example.WEG_Selection.compartilhado.dto.ResumoDTO;
import java.util.List;

import java.time.LocalDate;

/**
 * Endpoints de consulta e atualização parcial de turmas. Pelo contrato, a listagem e o
 * detalhe exigem apenas autenticação e a edição exige {@code TURMA_EDITAR}; o código
 * atual apenas exige autenticação em todas as operações. A listagem aplica o escopo do
 * usuário e devolve {@link TurmaResumo}, sem entidades JPA.
 *
 * <p>Atende RF04-A5, RF04-A7, RF04-A10, RF04-A12, RF04-A13 e RF04-A14
 * (specs/001-aprendizes-e-turmas).</p>
 */
@RequiredArgsConstructor
@RestController
@RequestMapping("/v1/turmas")
@Tag(name = "Aprendizes e turmas")
public class TurmaController {

    private final TurmaService turmaService;

    /**
     * Lista turmas com filtros opcionais combinados com E, dentro do escopo do usuário.
     * Turno fora de {@code MANHA_TARDE}/{@code TARDE_NOITE} ou período com
     * {@code dataDe} posterior a {@code dataAte} devolve {@code 400} (RF04-A13).
     *
     * @param usuario  usuário autenticado, usado para aplicar o escopo
     * @param turno    turno da turma ou vazio para qualquer
     * @param dataDe   início do período (AAAA-MM-DD) ou vazio
     * @param dataAte  fim do período (AAAA-MM-DD) ou vazio
     * @param pageable paginação e ordenação
     * @return {@code 200} com a página de turmas
     */
    @GetMapping
    @SecurityRequirement(name = "bearerAuth")
    @Operation(
            summary = "Lista turmas (filtros combinados com E, dentro do escopo)",
            operationId = "get_turmas",
            description = "Permissão exigida: autenticado. Filtros opcionais busca, cursoId, turno, "
                    + "dataDe, dataAte, status e unidadeId. Turno inválido ou dataDe posterior a "
                    + "dataAte devolve 400."
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Sucesso",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = Page.class))),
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
    public ResponseEntity<Page<TurmaResumo>> listAll(
            @AuthenticationPrincipal Usuario usuario,
            @Parameter(description = "Turno da turma: MANHA_TARDE ou TARDE_NOITE", example = "MANHA_TARDE")
            @RequestParam(required = false) Turno turno,
            @Parameter(description = "Início do período em que a turma estaria em andamento (AAAA-MM-DD)", example = "2026-02-01")
            @RequestParam(name = "dataDe", required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dataDe,
            @Parameter(description = "Fim do período em que a turma estaria em andamento (AAAA-MM-DD)", example = "2026-12-15")
            @RequestParam(name = "dataAte", required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dataAte,
            @ParameterObject @PageableDefault(sort = "id", direction = Sort.Direction.ASC) Pageable pageable
    ){
        return ResponseEntity.ok(turmaService.findAll(usuario, turno, dataDe, dataAte, pageable));
    }

    /**
     * Detalha uma turma pelo identificador, com coordenador e gestor como id e nome.
     *
     * @param id      identificador da turma
     * @param usuario usuário autenticado
     * @return {@code 200} com a turma
     */
    @GetMapping("/{id}")
    @SecurityRequirement(name = "bearerAuth")
    @Operation(
            summary = "Detalha turma",
            operationId = "get_turmas_id",
            description = "Permissão exigida: autenticado. Turma fora do escopo do usuário "
                    + "devolve 403."
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Sucesso",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = TurmaResumo.class))),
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
    public ResponseEntity<TurmaResumo> findById(
            @ParameterObject @Parameter(description = "Id da turma", example = "1")
            @PathVariable Long id,
            @AuthenticationPrincipal Usuario usuario
    ){
        return ResponseEntity.ok(turmaService.findById(usuario, id));
    }

    /**
     * Atualiza parcialmente uma turma (sem alterar coordenador e gestor).
     *
     * <p>O contrato declara a permissão {@code TURMA_EDITAR} e aceita também
     * {@code dataInicio}, {@code dataFim}, {@code coordenadorId} e {@code gestorId}; o
     * código atual apenas exige autenticação e não troca os responsáveis.</p>
     *
     * @param id      identificador da turma
     * @param request campos a alterar (parcial)
     * @param usuario usuário autenticado
     * @return {@code 200} com a turma atualizada
     */
    @PatchMapping("/{id}")
    @SecurityRequirement(name = "bearerAuth")
    @Operation(
            summary = "Atualiza parcialmente uma turma",
            operationId = "patch_turmas_id",
            description = "Permissão exigida: TURMA_EDITAR. Turma fora do escopo do usuário "
                    + "devolve 403. O código atual apenas exige autenticação e não altera "
                    + "coordenador e gestor (RF04-A7)."
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Sucesso",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = TurmaResumo.class))),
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
    public ResponseEntity<TurmaResumo> partialUpdate(
            @Parameter(description = "Id da turma", example = "1")
            @PathVariable Long id,
            @io.swagger.v3.oas.annotations.parameters.RequestBody(
                    description = "Campos da turma a atualizar", required = true)
            @RequestBody TurmaUpdateRequestDTO request,
            @AuthenticationPrincipal Usuario usuario

    ){
        return ResponseEntity.ok(turmaService.partialUpdate(usuario, id, request));
    }

    /**
     * Lista os aprendizes vinculados a uma turma.
     *
     * @param id      identificador da turma
     * @param usuario usuário autenticado
     * @return {@code 200} com os aprendizes (id e nome)
     */
    @GetMapping("/{id}/aprendizes")
    @SecurityRequirement(name = "bearerAuth")
    @Operation(
            summary = "Lista os aprendizes da turma",
            operationId = "get_turmas_id_aprendizes",
            description = "Permissão exigida: autenticado. Rota ausente no contrato OpenAPI, "
                    + "documentada conforme implementada. Turma fora do escopo do usuário devolve 403."
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Sucesso",
                    content = @Content(
                            mediaType = "application/json",
                            array = @io.swagger.v3.oas.annotations.media.ArraySchema(
                                    schema = @Schema(implementation = AprendizInTurmaDTO.class)))),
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
    public ResponseEntity<List<AprendizInTurmaDTO>> findAprendizes(
            @Parameter(description = "Id da turma", example = "1")
            @PathVariable Long id,
            @AuthenticationPrincipal Usuario usuario
    ){
        return ResponseEntity.ok(turmaService.findAprendizesByTurmaId(usuario, id));
    }
}
