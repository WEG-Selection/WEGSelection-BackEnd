package com.example.WEG_Selection.entrevista.controller;

import java.net.URI;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;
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
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * Endpoints de consulta, agendamento, atualização e registro de resultado de entrevistas.
 * O código diverge do contrato: usa {@code POST /entrevistas} (o contrato usa
 * {@code POST /indicacoes/{id}/entrevista}), {@code PUT /entrevistas/{id}} (contrato
 * {@code PATCH}) e {@code POST /entrevistas/{id}/resultado} (contrato {@code PUT}); a
 * consulta por id não existe no contrato.
 *
 * <p>Atende RF16-A1, RF16-A2 e RF16-A3
 * (specs/005-indicacoes-entrevistas-alocacao).</p>
 */
@RestController
@RequestMapping("/api/v1/entrevistas")
@RequiredArgsConstructor
@Tag(name = "Indicações, entrevistas e alocação")
public class EntrevistaController {

    private final EntrevistaService entrevistaService;

    /**
     * Lista entrevistas de forma paginada.
     *
     * <p>O contrato prevê os filtros {@code oportunidadeId} e {@code status}; o código
     * atual aplica apenas a paginação.</p>
     *
     * @param pageable paginação ({@code page}/{@code size}) e ordenação
     * @return {@code 200} com a página de entrevistas
     */
    @GetMapping
    @PreAuthorize("hasAuthority('ENTREVISTA_VISUALIZAR')")
    @SecurityRequirement(name = "bearerAuth")
    @Operation(
            summary = "Lista entrevistas",
            operationId = "get_entrevistas",
            description = "Permissão exigida: ENTREVISTA_VISUALIZAR. O contrato prevê os filtros "
                    + "oportunidadeId e status; o código atual aplica apenas a paginação."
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
            @ParameterObject Pageable pageable) {
        return ResponseEntity.ok(entrevistaService.findAll(pageable));
    }

    /**
     * Detalha uma entrevista pelo identificador.
     *
     * @param id identificador da entrevista
     * @return {@code 200} com a entrevista
     */
    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('ENTREVISTA_VISUALIZAR')")
    @SecurityRequirement(name = "bearerAuth")
    @Operation(
            summary = "Detalha entrevista",
            operationId = "get_entrevistas_id",
            description = "Permissão exigida: ENTREVISTA_VISUALIZAR. Rota ausente no contrato "
                    + "OpenAPI; documentada conforme implementada."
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
            @Parameter(description = "Id da entrevista", example = "1")
            @PathVariable Long id) {
        return ResponseEntity.ok(entrevistaService.findById(id));
    }

    /**
     * Agenda uma entrevista para uma indicação. A indicação é informada no corpo da
     * requisição, diferentemente do contrato.
     *
     * @param request dados da entrevista
     * @return {@code 201} com a entrevista criada
     */
    @PostMapping
    @PreAuthorize("hasAuthority('ENTREVISTA_CRIAR')")
    @SecurityRequirement(name = "bearerAuth")
    @Operation(
            summary = "Agenda entrevista",
            operationId = "post_entrevistas",
            description = "Permissão exigida: ENTREVISTA_CRIAR. O contrato usa "
                    + "POST /indicacoes/{id}/entrevista; o código usa POST /entrevistas com "
                    + "indicacaoId no corpo. A indicação deve estar INDICADA, ter no máximo uma "
                    + "entrevista e passa a EM_ENTREVISTA (RF16-A1)."
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "201",
                    description = "Criado; o cabeçalho Location aponta para o recurso (RFC 9110)",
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
                            schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(
                    responseCode = "422",
                    description = "Indicação fora de INDICADA ou já possui entrevista",
                    content = @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetail.class)))
    })
    public ResponseEntity<EntrevistaResponseDTO> create(
            @io.swagger.v3.oas.annotations.parameters.RequestBody(
                    description = "Dados da entrevista a agendar", required = true)
            @Valid @RequestBody EntrevistaRequestDTO request) {
        EntrevistaResponseDTO response = entrevistaService.create(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(response.id())
                .toUri();
        return ResponseEntity.created(location).body(response);
    }

    /**
     * Atualiza os dados do agendamento; estados finais vêm do registro do resultado.
     *
     * @param id      identificador da entrevista
     * @param request dados da entrevista
     * @return {@code 200} com a entrevista atualizada
     */
    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('ENTREVISTA_EDITAR')")
    @SecurityRequirement(name = "bearerAuth")
    @Operation(
            summary = "Atualiza entrevista",
            operationId = "put_entrevistas_id",
            description = "Permissão exigida: ENTREVISTA_EDITAR. O contrato usa "
                    + "PATCH /entrevistas/{id} (operationId patch_entrevistas_id); o código "
                    + "implementa PUT com o mesmo caminho (RF16-A2)."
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
            @Parameter(description = "Id da entrevista", example = "1")
            @PathVariable Long id,
            @io.swagger.v3.oas.annotations.parameters.RequestBody(
                    description = "Dados da entrevista a atualizar", required = true)
            @Valid @RequestBody EntrevistaRequestDTO request
    ) {
        return ResponseEntity.ok(entrevistaService.update(id, request));
    }

    /**
     * Registra o resultado de uma entrevista e marca a entrevista como concluída.
     *
     * @param id      identificador da entrevista
     * @param request resultado e observação
     * @return {@code 200} com a entrevista atualizada
     */
    @PostMapping("/{id}/resultado")
    @PreAuthorize("hasAuthority('RESULTADO_REGISTRAR')")
    @SecurityRequirement(name = "bearerAuth")
    @Operation(
            summary = "Registra o retorno da entrevista",
            operationId = "post_entrevistas_id_resultado",
            description = "Permissão exigida: RESULTADO_REGISTRAR. Caminho mantido para o front; o "
                    + "contrato usa PUT /entrevistas/{id}/resultado, que também responde. O resultado é "
                    + "gravado, a entrevista passa a "
                    + "APROVADO ou REPROVADO e a indicação acompanha o resultado; "
                    + "ou permanece inalterada (PENDENTE) (RF16-A3)."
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
                            schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(
                    responseCode = "422",
                    description = "Resultado diferente de APROVADO, REPROVADO ou PENDENTE",
                    content = @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetail.class)))
    })
    public ResponseEntity<EntrevistaResponseDTO> registrarResultado(
            @Parameter(description = "Id da entrevista", example = "1")
            @PathVariable Long id,
            @io.swagger.v3.oas.annotations.parameters.RequestBody(
                    description = "Resultado da entrevista", required = true)
            @Valid @RequestBody ResultadoEntrevistaRequestDTO request
    ) {
        return ResponseEntity.ok(entrevistaService.registrarResultado(id, request));
    }

    /**
     * Registra o resultado da entrevista pelo método do contrato ({@code PUT}). Mesmo
     * comportamento do {@code POST}, que continua respondendo para o front.
     *
     * @param id      identificador da entrevista
     * @param request resultado e observação
     * @return {@code 200} com a entrevista atualizada
     */
    @PutMapping("/{id}/resultado")
    @PreAuthorize("hasAuthority('RESULTADO_REGISTRAR')")
    @SecurityRequirement(name = "bearerAuth")
    @Operation(
            summary = "Registra o retorno da entrevista",
            operationId = "put_entrevistas_id_resultado",
            description = "Permissão exigida: RESULTADO_REGISTRAR. APROVADO define entrevista APROVADO e "
                    + "indicação APROVADA; REPROVADO define REPROVADO e REPROVADA; PENDENTE mantém a "
                    + "entrevista AGENDADA e não muda a indicação. Só em entrevista AGENDADA e com a "
                    + "indicação EM_ENTREVISTA (422) (RF16-A3, RF16-A5)."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Sucesso",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = EntrevistaResponseDTO.class))),
            @ApiResponse(responseCode = "400", description = "Validação",
                    content = @Content(mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "401", description = "Não autenticado",
                    content = @Content(mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "403", description = "Sem permissão ou fora do escopo",
                    content = @Content(mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "404", description = "Entrevista ou usuário não encontrado",
                    content = @Content(mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "422", description = "Resultado inválido ou estado não permite",
                    content = @Content(mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetail.class)))
    })
    public ResponseEntity<EntrevistaResponseDTO> registrarResultadoPeloContrato(
            @Parameter(description = "Id da entrevista", example = "1") @PathVariable Long id,
            @Valid @RequestBody ResultadoEntrevistaRequestDTO request) {
        return ResponseEntity.ok(entrevistaService.registrarResultado(id, request));
    }
}
