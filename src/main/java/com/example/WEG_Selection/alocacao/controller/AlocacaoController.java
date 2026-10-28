package com.example.WEG_Selection.alocacao.controller;

import com.example.WEG_Selection.alocacao.dto.AlocacaoResponseDTO;
import com.example.WEG_Selection.alocacao.dto.AtualizarAlocacaoRequestDTO;
import com.example.WEG_Selection.alocacao.service.AlocacaoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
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
import org.springframework.web.bind.annotation.*;

/**
 * Endpoint de atualização/encerramento de alocação. A permissão {@code ALOCACAO_CRIAR} é
 * verificada pelo código da permissão (constituição, regra 3).
 *
 * <p>Atende RF17-A2 (specs/005-indicacoes-entrevistas-alocacao).</p>
 */
@RestController
@RequestMapping("/api/v1/alocacoes")
@RequiredArgsConstructor
@Tag(name = "Indicações, entrevistas e alocação")
public class AlocacaoController {

    private final AlocacaoService alocacaoService;

    /**
     * Atualiza ou encerra (encerrada/cancelada) uma alocação.
     *
     * @param id id da alocação
     * @param request campos a alterar (parcial)
     * @return {@code 200} com a alocação atualizada
     */
    @PatchMapping("/{id}")
    @PreAuthorize("hasAuthority('ALOCACAO_CRIAR')")
    @SecurityRequirement(name = "bearerAuth")
    @Operation(
            summary = "Atualiza ou encerra a alocação",
            operationId = "patch_alocacoes_id",
            description = "Permissão exigida: ALOCACAO_CRIAR. Atualiza área, data, responsável e "
                    + "status (ATIVA → ENCERRADA | CANCELADA); encerrar/cancelar devolve o aprendiz "
                    + "à situação SEM_OPORTUNIDADE."
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Sucesso",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = AlocacaoResponseDTO.class))),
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
    public ResponseEntity<AlocacaoResponseDTO> atualizar(
            @Parameter(description = "Id da alocação", example = "1")
            @PathVariable Long id,
            @RequestBody AtualizarAlocacaoRequestDTO request) {
        return ResponseEntity.ok(alocacaoService.atualizar(id, request));
    }
}
