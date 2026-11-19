package com.example.WEG_Selection.compartilhado.historico.controller;

import com.example.WEG_Selection.compartilhado.historico.dto.HistoricoResponse;
import com.example.WEG_Selection.compartilhado.historico.dto.HistoricoCoordenacaoItem;
import com.example.WEG_Selection.compartilhado.historico.service.HistoricoService;
import com.example.WEG_Selection.usuario.model.Usuario;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.ProblemDetail;
import java.util.List;

/** Endpoints de consulta do histórico de alterações dos recursos do processo seletivo.
 * Atende RF21-A4 (specs/007-historico-e-carga-de-dados).
 */
@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
@Tag(name = "Histórico", description = "Consulta cronológica de alterações do processo")
@SecurityRequirement(name = "bearerAuth")
public class HistoricoController {
    private final HistoricoService historicoService;

    /** Consulta aprovados/vagas ou entrevistas e resultados das turmas no escopo.
     * @param tipo categoria explícita: APROVADOS ou ENTREVISTAS
     * @param turmaId filtro opcional de turma
     * @param usuario usuário autenticado
     * @return itens do histórico em ordem cronológica, sem ordenação definida pelo cliente
     */
    @GetMapping("/historico-coordenacao")
    @PreAuthorize("hasAuthority('HISTORICO_COORDENADOR')")
    @Operation(summary = "Histórico da coordenação", operationId = "get_historico_coordenacao",
            description = "Exige HISTORICO_VISUALIZAR. Filtros explícitos tipo e turmaId; respeita somente as turmas vinculadas ao usuário.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Itens do histórico",
                    content = @Content(array = @io.swagger.v3.oas.annotations.media.ArraySchema(schema = @Schema(implementation = HistoricoCoordenacaoItem.class)))),
            @ApiResponse(responseCode = "422", description = "Filtro inválido",
                    content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "401", description = "Não autenticado",
                    content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "403", description = "Turma fora do escopo ou sem permissão",
                    content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    })
    public List<HistoricoCoordenacaoItem> coordenacao(
            @Parameter(description = "Categoria do histórico: APROVADOS ou ENTREVISTAS", required = true, example = "ENTREVISTAS")
            @RequestParam String tipo,
            @Parameter(description = "Turma a filtrar; deve estar vinculada ao usuário", example = "12")
            @RequestParam(required = false) Long turmaId,
            @AuthenticationPrincipal Usuario usuario) {
        return historicoService.daCoordenacao(tipo, turmaId, usuario);
    }

    /** Retorna o histórico de uma oportunidade, mais recentes primeiro.
     * @param id id da oportunidade; @param usuario usuário autenticado
     * @return registros do histórico
     */
    @GetMapping("/oportunidades/{id}/historico")
    @PreAuthorize("hasAuthority('HISTORICO_VISUALIZAR')")
    @Operation(summary = "Histórico de alterações da oportunidade", operationId = "get_oportunidades_id_historico", description = "Exige HISTORICO_VISUALIZAR e respeita o escopo do usuário.")
    @ApiResponses({@ApiResponse(responseCode = "200", description = "Sucesso", content = @Content(array = @io.swagger.v3.oas.annotations.media.ArraySchema(schema = @Schema(implementation = HistoricoResponse.class)))),
            @ApiResponse(responseCode = "401", description = "Não autenticado", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "403", description = "Sem permissão ou fora do escopo", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "404", description = "Oportunidade não encontrada", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))})
    public List<HistoricoResponse> oportunidade(@Parameter(description = "Identificador da oportunidade") @PathVariable Long id,
                                                @AuthenticationPrincipal Usuario usuario) {
        return historicoService.daOportunidade(id, usuario);
    }

    /** Retorna o histórico de uma indicação, mais recentes primeiro.
     * @param id id da indicação; @param usuario usuário autenticado
     * @return registros do histórico
     */
    @GetMapping("/indicacoes/{id}/historico")
    @PreAuthorize("hasAuthority('HISTORICO_VISUALIZAR')")
    @Operation(summary = "Histórico de alterações da indicação", operationId = "get_indicacoes_id_historico", description = "Exige HISTORICO_VISUALIZAR e respeita o escopo do usuário.")
    @ApiResponses({@ApiResponse(responseCode = "200", description = "Sucesso", content = @Content(array = @io.swagger.v3.oas.annotations.media.ArraySchema(schema = @Schema(implementation = HistoricoResponse.class)))),
            @ApiResponse(responseCode = "401", description = "Não autenticado", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "403", description = "Sem permissão ou fora do escopo", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "404", description = "Indicação não encontrada", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))})
    public List<HistoricoResponse> indicacao(@Parameter(description = "Identificador da indicação") @PathVariable Long id,
                                             @AuthenticationPrincipal Usuario usuario) {
        return historicoService.daIndicacao(id, usuario);
    }

    /** Retorna o histórico de um aprendiz, mais recentes primeiro.
     * @param id id do aprendiz; @param usuario usuário autenticado
     * @return registros do histórico
     */
    @GetMapping("/aprendizes/{id}/historico")
    @PreAuthorize("hasAuthority('HISTORICO_VISUALIZAR')")
    @Operation(summary = "Histórico de alterações do aprendiz", operationId = "get_aprendizes_id_historico", description = "Exige HISTORICO_VISUALIZAR e respeita o escopo do usuário.")
    @ApiResponses({@ApiResponse(responseCode = "200", description = "Sucesso", content = @Content(array = @io.swagger.v3.oas.annotations.media.ArraySchema(schema = @Schema(implementation = HistoricoResponse.class)))),
            @ApiResponse(responseCode = "401", description = "Não autenticado", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "403", description = "Sem permissão ou fora do escopo", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "404", description = "Aprendiz não encontrado", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))})
    public List<HistoricoResponse> aprendiz(@Parameter(description = "Identificador do aprendiz") @PathVariable Long id,
                                            @AuthenticationPrincipal Usuario usuario) {
        return historicoService.doAprendiz(id, usuario);
    }
}
