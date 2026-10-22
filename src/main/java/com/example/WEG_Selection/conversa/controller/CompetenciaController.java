package com.example.WEG_Selection.conversa.controller;

import com.example.WEG_Selection.conversa.dto.CompetenciaResponseDTO;
import com.example.WEG_Selection.conversa.service.CompetenciaService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Consulta do catálogo fixo de competências (tags) usado para marcar as
 * conversas (spec 002).
 *
 * <p>Exige apenas autenticação. O catálogo é carregado por migração e mantido
 * pelo time: não há rota de cadastro (RF05-A9).</p>
 *
 * <p>Atende RF05-A6 e RF05-A9 (specs/002-conversas-e-interesses).</p>
 */
@RestController
@RequestMapping("/api/v1/competencias")
@RequiredArgsConstructor
@Tag(name = "Conversas e interesses")
public class CompetenciaController {

    private final CompetenciaService competenciaService;

    /**
     * Lista as competências ativas do catálogo.
     *
     * @return {@code 200} com as competências ativas (id e nome)
     */
    @GetMapping
    @SecurityRequirement(name = "bearerAuth")
    @Operation(
            summary = "Catálogo fixo de competências (tags)",
            operationId = "get_competencias",
            description = "Permissão exigida: autenticado. Devolve as competências ativas do catálogo, "
                    + "com id e nome, em ordem alfabética. Competência inativa não pode ser usada em "
                    + "conversas novas, mas continua aparecendo nas conversas antigas."
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Sucesso",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = CompetenciaResponseDTO.class))),
            @ApiResponse(
                    responseCode = "401",
                    description = "Não autenticado",
                    content = @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetail.class)))
    })
    public ResponseEntity<List<CompetenciaResponseDTO>> listar() {
        return ResponseEntity.ok(competenciaService.listarAtivas());
    }
}
