package com.example.WEG_Selection.turma.controller;

import com.example.WEG_Selection.turma.dto.TurnoResponseDTO;
import com.example.WEG_Selection.turma.service.TurmaService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.ArraySchema;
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
 * Catálogo estático de turnos de turma: devolve os dois valores previstos na spec
 * com o rótulo de exibição (RF04-A13). Exige apenas autenticação. Base {@code /api/v1}
 * do contrato.
 *
 * <p>Atende RF04-A13 (specs/001-aprendizes-e-turmas).</p>
 */
@RequiredArgsConstructor
@RestController
@RequestMapping("/api/v1/turnos")
@Tag(name = "Aprendizes e turmas")
public class TurnoController {

    private final TurmaService turmaService;

    /**
     * Lista os turnos disponíveis com valor e rótulo de exibição
     * (MANHA_TARDE — "Manhã/Tarde"; TARDE_NOITE — "Tarde/Noite").
     *
     * @return {@code 200} com os dois turnos e seus rótulos
     */
    @GetMapping
    @SecurityRequirement(name = "bearerAuth")
    @Operation(
            summary = "Lista turnos",
            operationId = "get_turnos",
            description = "Permissão exigida: autenticado. Devolve os turnos previstos "
                    + "(MANHA_TARDE, TARDE_NOITE) com o rótulo de exibição."
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Sucesso",
                    content = @Content(
                            mediaType = "application/json",
                            array = @ArraySchema(schema = @Schema(implementation = TurnoResponseDTO.class)))),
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
    public ResponseEntity<List<TurnoResponseDTO>> listar() {
        return ResponseEntity.ok(turmaService.findTurnos());
    }
}
