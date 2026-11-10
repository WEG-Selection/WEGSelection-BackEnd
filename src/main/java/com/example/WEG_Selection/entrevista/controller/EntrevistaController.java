package com.example.WEG_Selection.entrevista.controller;

import com.example.WEG_Selection.entrevista.dto.EntrevistaRequestDTO;
import com.example.WEG_Selection.entrevista.dto.EntrevistaResponseDTO;
import com.example.WEG_Selection.entrevista.dto.ResultadoEntrevistaRequestDTO;
import com.example.WEG_Selection.entrevista.service.EntrevistaService;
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
 * Endpoints de entrevistas e registro de resultado. O contrato prevê a listagem, a
 * alteração e o resultado; a consulta por id e a criação direta são implementadas e
 * documentadas conforme o código.
 *
 * <p>Atende RF16-A1, RF16-A2 e RF16-A3 (specs/005-indicacoes-entrevistas-alocacao).</p>
 */
@RestController
@RequestMapping("/entrevistas")
@RequiredArgsConstructor
@Tag(name = "Indicações, entrevistas e alocação")
public class EntrevistaController {

    private final EntrevistaService entrevistaService;

    /**
     * Lista entrevistas de forma paginada.
     *
     * @param pageable paginação ({@code page}/{@code size}) e ordenação
     * @return {@code 200} com a página de entrevistas
     */
    @GetMapping
    @SecurityRequirement(name = "bearerAuth")
    @Operation(
            summary = "Lista entrevistas",
            operationId = "get_entrevistas",
            description = "Permissão exigida: ENTREVISTA_VISUALIZAR. Lista as entrevistas de "
                    + "forma paginada."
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
    public ResponseEntity<Page<EntrevistaResponseDTO>> findAll(
            @Parameter(description = "Paginação: page (base 0) e size")
            @ParameterObject Pageable pageable) {
        return ResponseEntity.ok(entrevistaService.findAll(pageable));
    }

    /**
     * Detalha uma entrevista pelo identificador.
     *
     * <p>Operação ausente do contrato OpenAPI; documentada conforme implementada.</p>
     *
     * @param id identificador da entrevista
     * @return {@code 200} com a entrevista
     */
    @GetMapping("/{id}")
    @SecurityRequirement(name = "bearerAuth")
    @Operation(
            summary = "Detalha entrevista",
            description = "Permissão exigida: ENTREVISTA_VISUALIZAR (operação ausente do contrato)."
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Sucesso",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = EntrevistaResponseDTO.class))),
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
    public ResponseEntity<EntrevistaResponseDTO> findById(
            @Parameter(description = "Id da entrevista", example = "15")
            @PathVariable Long id) {
        return ResponseEntity.ok(entrevistaService.findById(id));
    }

    /**
     * Agenda uma entrevista. Quando o status resultante é {@code AGENDADA}, dispara a
     * notificação por e-mail.
     *
     * <p>O contrato prevê o agendamento em {@code POST /indicacoes/{id}/entrevista}
     * (RF16-A1); esta rota é uma alternativa implementada e documentada conforme o código.</p>
     *
     * @param request dados da entrevista
     * @return {@code 201} com a entrevista criada
     */
    @PostMapping
    @SecurityRequirement(name = "bearerAuth")
    @Operation(
            summary = "Agenda entrevista",
            operationId = "post_entrevistas",
            description = "Permissão exigida: ENTREVISTA_CRIAR. Cria a entrevista para uma "
                    + "indicação existente e, se o status for AGENDADA, notifica o aprendiz."
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "201",
                    description = "Sucesso",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = EntrevistaResponseDTO.class))),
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
                    description = "Indicação ou usuário não encontrado",
                    content = @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetail.class)))
    })
    public ResponseEntity<EntrevistaResponseDTO> create(
            @io.swagger.v3.oas.annotations.parameters.RequestBody(
                    description = "Dados da entrevista a agendar", required = true)
            @Valid @RequestBody EntrevistaRequestDTO request) {
        EntrevistaResponseDTO response = entrevistaService.create(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    /**
     * Atualiza ou reagenda uma entrevista.
     *
     * <p>O contrato define {@code PATCH /entrevistas/{id}}; o código implementa
     * {@code PUT} com o mesmo caminho.</p>
     *
     * @param id      identificador da entrevista
     * @param request dados da entrevista
     * @return {@code 200} com a entrevista atualizada
     */
    @PutMapping("/{id}")
    @SecurityRequirement(name = "bearerAuth")
    @Operation(
            summary = "Atualiza ou reagenda entrevista",
            operationId = "patch_entrevistas_id",
            description = "Permissão exigida: ENTREVISTA_EDITAR. O contrato define PATCH; o "
                    + "código implementa PUT com o mesmo caminho."
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Sucesso",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = EntrevistaResponseDTO.class))),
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
                    description = "Entrevista, indicação ou usuário não encontrado",
                    content = @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetail.class)))
    })
    public ResponseEntity<EntrevistaResponseDTO> update(
            @Parameter(description = "Id da entrevista", example = "15")
            @PathVariable Long id,
            @io.swagger.v3.oas.annotations.parameters.RequestBody(
                    description = "Dados da entrevista a atualizar", required = true)
            @Valid @RequestBody EntrevistaRequestDTO request
    ) {
        return ResponseEntity.ok(entrevistaService.update(id, request));
    }

    /**
     * Registra o resultado da entrevista e a marca como {@code CONCLUIDA}.
     *
     * <p>O contrato define {@code PUT /entrevistas/{id}/resultado}; o código implementa
     * {@code POST} com o mesmo caminho.</p>
     *
     * @param id      identificador da entrevista
     * @param request resultado e observação
     * @return {@code 200} com a entrevista atualizada
     */
    @PostMapping("/{id}/resultado")
    @SecurityRequirement(name = "bearerAuth")
    @Operation(
            summary = "Registra resultado da entrevista",
            operationId = "put_entrevistas_id_resultado",
            description = "Permissão exigida: RESULTADO_REGISTRAR. O contrato define PUT; o "
                    + "código implementa POST com o mesmo caminho."
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Sucesso",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = EntrevistaResponseDTO.class))),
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
                    description = "Entrevista ou usuário não encontrado",
                    content = @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetail.class)))
    })
    public ResponseEntity<EntrevistaResponseDTO> registrarResultado(
            @Parameter(description = "Id da entrevista", example = "15")
            @PathVariable Long id,
            @io.swagger.v3.oas.annotations.parameters.RequestBody(
                    description = "Resultado e observação da entrevista", required = true)
            @Valid @RequestBody ResultadoEntrevistaRequestDTO request
    ) {
        return ResponseEntity.ok(entrevistaService.registrarResultado(id, request));
    }
}
