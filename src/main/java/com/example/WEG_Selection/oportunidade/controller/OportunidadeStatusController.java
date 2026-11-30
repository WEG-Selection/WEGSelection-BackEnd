package com.example.WEG_Selection.oportunidade.controller;

import com.example.WEG_Selection.oportunidade.dto.AlterarStatusOportunidadeRequestDTO;
import com.example.WEG_Selection.oportunidade.dto.OportunidadeResponseDTO;
import com.example.WEG_Selection.oportunidade.service.OportunidadeStatusService;
import com.example.WEG_Selection.usuario.model.Usuario;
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
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Situação da oportunidade: {@code PATCH /api/v1/oportunidades/{id}/status}.
 *
 * <p>Atende RF11-A1 e RF11-A2 (specs/003-oportunidades-e-requisitos).</p>
 */
@RestController
@RequestMapping("/api/v1/oportunidades")
@RequiredArgsConstructor
@Tag(name = "Oportunidades")
public class OportunidadeStatusController {

    private final OportunidadeStatusService oportunidadeStatusService;

    /**
     * Altera o status da oportunidade.
     *
     * @param id      identificador da oportunidade
     * @param request novo status
     * @param usuario usuário autenticado
     * @return {@code 200} com a oportunidade atualizada
     */
    @PatchMapping("/{id}/status")
    @PreAuthorize("hasAuthority('OPORTUNIDADE_ALTERAR_STATUS')")
    @SecurityRequirement(name = "bearerAuth")
    @Operation(
            summary = "Altera status (transições válidas)",
            operationId = "patch_oportunidades_id_status",
            description = "Permissão exigida: OPORTUNIDADE_ALTERAR_STATUS. De ABERTA para FINALIZADA "
                    + "ou CANCELADA; FINALIZADA e CANCELADA são finais. Transição inválida → 422 "
                    + "(RF11-A1). Toda transição grava auditoria (RF11-A2)."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Sucesso",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = OportunidadeResponseDTO.class))),
            @ApiResponse(responseCode = "400", description = "Status ausente ou desconhecido",
                    content = @Content(mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "401", description = "Não autenticado",
                    content = @Content(mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "403", description = "Sem permissão ou fora do escopo",
                    content = @Content(mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "404", description = "Oportunidade não encontrada",
                    content = @Content(mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "422", description = "Transição inválida",
                    content = @Content(mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetail.class)))
    })
    public ResponseEntity<OportunidadeResponseDTO> alterarStatus(
            @Parameter(description = "Id da oportunidade", example = "1") @PathVariable Long id,
            @Valid @RequestBody AlterarStatusOportunidadeRequestDTO request,
            @Parameter(hidden = true) @AuthenticationPrincipal Usuario usuario) {
        return ResponseEntity.ok(oportunidadeStatusService.alterarStatus(id, request.status(), usuario));
    }
}
