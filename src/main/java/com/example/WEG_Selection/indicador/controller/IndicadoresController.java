package com.example.WEG_Selection.indicador.controller;

import com.example.WEG_Selection.indicador.dto.IndicadoresOportunidadesDTO;
import com.example.WEG_Selection.indicador.dto.PainelTurmaDTO;
import com.example.WEG_Selection.indicador.dto.ResumoPainelDTO;
import com.example.WEG_Selection.indicador.service.IndicadoresService;
import com.example.WEG_Selection.usuario.model.Usuario;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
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
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Indicadores do dashboard: {@code GET /api/v1/dashboard/resumo},
 * {@code GET /api/v1/dashboard/turmas} e {@code GET /api/v1/indicadores/oportunidades}.
 *
 * <p>Atende RF18 e RF20 (specs/006-indicadores). Exige {@code INDICADORES_VISUALIZAR}
 * (RF18-A5).</p>
 */
@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
@Tag(name = "Indicadores")
public class IndicadoresController {

    private final IndicadoresService indicadoresService;

    /**
     * Resumo do painel.
     *
     * @param turmaId   filtro opcional por turma
     * @param unidadeId filtro opcional por unidade
     * @param usuario   usuário autenticado
     * @return {@code 200} com o resumo
     */
    @GetMapping("/dashboard/resumo")
    @PreAuthorize("hasAuthority('INDICADORES_VISUALIZAR')")
    @SecurityRequirement(name = "bearerAuth")
    @Operation(
            summary = "Totais, taxa de alocação e situação",
            operationId = "get_dashboard_resumo",
            description = "Permissão exigida: INDICADORES_VISUALIZAR. Total de aprendizes, taxa de "
                    + "alocação (%) e distribuição alocados / emProcesso / semOportunidade, que sempre "
                    + "soma o total (RF18-A1, RF18-A3). Gestão vê todo o CTW; coordenador, só suas "
                    + "turmas; turma fora do escopo → 403 (RF18-A5)."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Sucesso",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ResumoPainelDTO.class))),
            @ApiResponse(responseCode = "401", description = "Não autenticado",
                    content = @Content(mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "403", description = "Sem permissão ou fora do escopo",
                    content = @Content(mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "404", description = "Turma não encontrada",
                    content = @Content(mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetail.class)))
    })
    public ResponseEntity<ResumoPainelDTO> resumo(
            @Parameter(description = "Id da turma") @RequestParam(required = false) Long turmaId,
            @Parameter(description = "Id da unidade") @RequestParam(required = false) Long unidadeId,
            @Parameter(hidden = true) @AuthenticationPrincipal Usuario usuario) {
        return ResponseEntity.ok(indicadoresService.resumo(turmaId, unidadeId, usuario));
    }

    /**
     * Situação por turma.
     *
     * @param unidadeId filtro opcional por unidade
     * @param usuario   usuário autenticado
     * @return {@code 200} com uma linha por turma
     */
    @GetMapping("/dashboard/turmas")
    @PreAuthorize("hasAuthority('INDICADORES_VISUALIZAR')")
    @SecurityRequirement(name = "bearerAuth")
    @Operation(
            summary = "Comparativo por turma",
            operationId = "get_dashboard_turmas",
            description = "Permissão exigida: INDICADORES_VISUALIZAR. Por turma do escopo, o total e as "
                    + "três situações (barras empilhadas); turma sem aprendizes aparece com zeros "
                    + "(RF18-A2, RF18-A4)."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Sucesso",
                    content = @Content(mediaType = "application/json",
                            array = @ArraySchema(schema = @Schema(implementation = PainelTurmaDTO.class)))),
            @ApiResponse(responseCode = "401", description = "Não autenticado",
                    content = @Content(mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "403", description = "Sem permissão ou fora do escopo",
                    content = @Content(mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetail.class)))
    })
    public ResponseEntity<List<PainelTurmaDTO>> turmas(
            @Parameter(description = "Id da unidade") @RequestParam(required = false) Long unidadeId,
            @Parameter(hidden = true) @AuthenticationPrincipal Usuario usuario) {
        return ResponseEntity.ok(indicadoresService.turmas(unidadeId, usuario));
    }

    /**
     * Indicadores de oportunidades.
     *
     * @param unidadeId reservado para filtro por unidade
     * @param usuario   usuário autenticado
     * @return {@code 200} com os indicadores
     */
    @GetMapping("/indicadores/oportunidades")
    @PreAuthorize("hasAuthority('INDICADORES_VISUALIZAR')")
    @SecurityRequirement(name = "bearerAuth")
    @Operation(
            summary = "Vagas abertas x cadastradas e por status",
            operationId = "get_indicadores_oportunidades",
            description = "Permissão exigida: INDICADORES_VISUALIZAR. Vagas abertas (livres nas "
                    + "oportunidades ABERTA e no prazo), vagas cadastradas, percentual inteiro "
                    + "(denominador zero → 0) e contagem por status (RF20-A1, RF20-A2). O autor do "
                    + "processo vê só as oportunidades que cadastrou. unidadeId ainda não filtra "
                    + "[CONFIRMAR]."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Sucesso",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = IndicadoresOportunidadesDTO.class))),
            @ApiResponse(responseCode = "401", description = "Não autenticado",
                    content = @Content(mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "403", description = "Sem permissão ou fora do escopo",
                    content = @Content(mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetail.class)))
    })
    public ResponseEntity<IndicadoresOportunidadesDTO> oportunidades(
            @Parameter(description = "Id da unidade (ainda não aplicado)") @RequestParam(required = false) Long unidadeId,
            @Parameter(hidden = true) @AuthenticationPrincipal Usuario usuario) {
        return ResponseEntity.ok(indicadoresService.oportunidades(unidadeId, usuario));
    }
}
