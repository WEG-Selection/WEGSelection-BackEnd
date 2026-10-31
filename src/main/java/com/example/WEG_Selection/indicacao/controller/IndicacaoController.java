package com.example.WEG_Selection.indicacao.controller;

import com.example.WEG_Selection.alocacao.dto.AlocacaoResponseDTO;
import com.example.WEG_Selection.indicacao.dto.CriarAlocacaoRequestDTO;
import com.example.WEG_Selection.indicacao.dto.IndicacaoBatchRequestDTO;
import com.example.WEG_Selection.indicacao.dto.IndicacaoRequestDTO;
import com.example.WEG_Selection.indicacao.dto.IndicacaoResponseDTO;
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
 * Endpoint de indicações e alocação. Delega ao {@link IndicacaoService}.
 *
 * <p>Atende RF14 e RF17-A1 (specs/005-indicacoes-entrevistas-alocacao).</p>
 */
@RestController
@RequestMapping("/api/v1/indicacoes")
@RequiredArgsConstructor
@Tag(name = "Indicações, entrevistas e alocação")
public class IndicacaoController {

    private final IndicacaoService indicacaoService;

    /**
     * Cria uma indicação individual de aprendiz para uma oportunidade.
     *
     * @param request dados da indicação (oportunidadeId e aprendizId)
     * @return {@code 201} com a indicação criada
     */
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
                    description = "Aprendiz não encontrado",
                    content = @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(
                    responseCode = "422",
                    description = "Regra de negócio violada (ex: aprendiz já indicado)",
                    content = @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetail.class)))
    })
    public ResponseEntity<IndicacaoResponseDTO> criarIndicacao(
            @Valid @RequestBody IndicacaoRequestDTO request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(indicacaoService.criarIndicacao(request));
    }

    /**
     * Cria indicações em lote para múltiplos aprendizes em uma oportunidade.
     *
     * @param request oportunidadeId e lista de aprendizesIds
     * @return {@code 201} com a lista de indicações criadas
     */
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

    /**
     * Lista todas as indicações associadas a uma oportunidade.
     *
     * @param oportunidadeId id da oportunidade
     * @return {@code 200} com a lista de indicações
     */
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

    /**
     * Aloca o aprendiz de uma indicação aprovada.
     *
     * @param id id da indicação
     * @param request área de destino, data e responsável (opcional)
     * @return {@code 201} com a alocação criada
     */
    @PostMapping("/{id}/alocacao")
    @PreAuthorize("hasAuthority('ALOCACAO_CRIAR')")
    @SecurityRequirement(name = "bearerAuth")
    @Operation(
            summary = "Aloca o aprendiz aprovado",
            operationId = "post_indicacoes_id_alocacao",
            description = "Permissão exigida: ALOCACAO_CRIAR. Só para indicação APROVADA; uma "
                    + "alocação por indicação; o aprendiz passa (situação derivada) a ALOCADO."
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
}