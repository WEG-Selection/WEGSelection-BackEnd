package com.example.WEG_Selection.indicacao.controller;

import com.example.WEG_Selection.alocacao.dto.AlocacaoResponseDTO;
import com.example.WEG_Selection.aprendiz.dto.AprendizElegivelIndicacaoDTO;
import com.example.WEG_Selection.indicacao.dto.*;
import com.example.WEG_Selection.indicacao.service.IndicacaoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Endpoint de indicações, alocação e indicadores do dashboard. Delega ao {@link IndicacaoService}.
 *
 * <p>Atende RF14, RF17-A1 (specs/005-indicacoes-entrevistas-alocacao) e specs/006-indicadores.</p>
 */
@RestController
@RequestMapping("/api/v1/indicacoes")
@RequiredArgsConstructor
@Tag(name = "Indicações e alocação")
public class IndicacaoController {

    private final IndicacaoService indicacaoService;

    @GetMapping("/aprendizes-elegiveis")
    @PreAuthorize("hasAuthority('INDICACAO_CRIAR')")
    @SecurityRequirement(name = "bearerAuth")
    @Operation(
            summary = "Lista aprendizes elegíveis para indicação",
            operationId = "get_indicacoes_aprendizes_elegiveis",
            description = "Retorna somente aprendizes das turmas do coordenador autenticado cuja conclusão do curso esteja entre hoje e os próximos 120 dias."
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Lista de aprendizes elegíveis",
                    content = @Content(
                            mediaType = "application/json",
                            array = @ArraySchema(
                                    schema = @Schema(implementation = AprendizElegivelIndicacaoDTO.class)
                            )
                    )
            ),
            @ApiResponse(
                    responseCode = "401",
                    description = "Não autenticado",
                    content = @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetail.class)
                    )
            ),
            @ApiResponse(
                    responseCode = "403",
                    description = "Sem permissão",
                    content = @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetail.class)
                    )
            )
    })
    public ResponseEntity<List<AprendizElegivelIndicacaoDTO>> listarAprendizesElegiveis() {
        return ResponseEntity.ok(
                indicacaoService.listarAprendizesElegiveisParaIndicacao()
        );
    }

    @PostMapping
    @PreAuthorize("hasAuthority('INDICACAO_CRIAR')")
    @SecurityRequirement(name = "bearerAuth")
    @Operation(
            summary = "Cria uma indicação individual",
            operationId = "post_indicacoes",
            description = "Permissão exigida: INDICACAO_CRIAR. Vincula um aprendiz a uma oportunidade com status PENDENTE."
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "201",
                    description = "Sucesso",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = IndicacaoResponseDTO.class))),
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
                    description = "Aprendiz ou oportunidade não encontrados (RF14-A6)",
                    content = @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(
                    responseCode = "409",
                    description = "Oportunidade indisponível ou aprendiz já indicado (RF14-A2/A3)",
                    content = @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(
                    responseCode = "422",
                    description = "Aprendiz fora do período de indicação (RF14-A4)",
                    content = @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetail.class)))
    })
    public ResponseEntity<IndicacaoResponseDTO> criarIndicacao(
            @Valid @RequestBody IndicacaoRequestDTO request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(indicacaoService.criarIndicacao(request));
    }

    @PostMapping("/lote")
    @PreAuthorize("hasAuthority('INDICACAO_CRIAR')")
    @SecurityRequirement(name = "bearerAuth")
    @Operation(
            summary = "Cria indicações em lote",
            operationId = "post_indicacoes_lote",
            description = "Permissão exigida: INDICACAO_CRIAR. Recebe uma lista de aprendizes e os indica para a mesma oportunidade."
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "201",
                    description = "Sucesso",
                    content = @Content(
                            mediaType = "application/json",
                            array = @ArraySchema(schema = @Schema(implementation = IndicacaoResponseDTO.class)))),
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
    public ResponseEntity<List<IndicacaoResponseDTO>> criarIndicacoesEmLote(
            @Valid @RequestBody IndicacaoBatchRequestDTO request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(indicacaoService.criarIndicacoesEmLote(request));
    }

    @GetMapping("/oportunidade/{oportunidadeId}")
    @PreAuthorize("hasAuthority('INDICACAO_VISUALIZAR')")
    @SecurityRequirement(name = "bearerAuth")
    @Operation(
            summary = "Lista as indicações de uma oportunidade",
            operationId = "get_indicacoes_oportunidade_id",
            description = "Permissão exigida: INDICACAO_VISUALIZAR."
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Sucesso",
                    content = @Content(
                            mediaType = "application/json",
                            array = @ArraySchema(schema = @Schema(implementation = IndicacaoResponseDTO.class)))),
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
    public ResponseEntity<List<IndicacaoResponseDTO>> buscarPorOportunidade(
            @Parameter(description = "Id da oportunidade", example = "10")
            @PathVariable Long oportunidadeId) {
        return ResponseEntity.ok(indicacaoService.buscarPorOportunidade(oportunidadeId));
    }

    @PostMapping("/{id}/alocacao")
    @PreAuthorize("hasAuthority('ALOCACAO_CRIAR')")
    @SecurityRequirement(name = "bearerAuth")
    @Operation(
            summary = "Aloca o aprendiz aprovado",
            operationId = "post_indicacoes_id_alocacao",
            description = "Permissão exigida: ALOCACAO_CRIAR. Só para indicação APROVADA; uma alocação por indicação; o aprendiz passa a ALOCADO."
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "201",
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
    public ResponseEntity<AlocacaoResponseDTO> alocar(
            @Parameter(description = "Id da indicação", example = "5")
            @PathVariable Long id,
            @Valid @RequestBody CriarAlocacaoRequestDTO request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(indicacaoService.alocar(id, request));
    }

    @GetMapping("/dashboard")
    @PreAuthorize("hasAuthority('INDICACAO_VISUALIZAR')")
    @SecurityRequirement(name = "bearerAuth")
    @Operation(
            summary = "Obtém os dados consolidados do Dashboard",
            operationId = "get_indicacoes_dashboard",
            description = "Permissão exigida: INDICACAO_VISUALIZAR. Retorna métricas gerais, situação dos aprendizes, comparativo por turma e resumo de oportunidades."
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Sucesso",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = DashboardResponseDTO.class))),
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
    public ResponseEntity<DashboardResponseDTO> obterDashboard(
            @Parameter(description = "ID da turma para filtragem (opcional)", example = "1")
            @RequestParam(required = false) Long turmaId,
            @Parameter(description = "Unidade CTW (opcional)", example = "CTW")
            @RequestParam(required = false) String unidade) {
        return ResponseEntity.ok(indicacaoService.obterDadosDashboard(turmaId, unidade));
    }
}