package com.example.WEG_Selection.matching.controller;

import com.example.WEG_Selection.matching.dto.CandidatosResponseDTO;
import com.example.WEG_Selection.matching.dto.PerfilPesosDTO;
import com.example.WEG_Selection.matching.dto.RankingAprendizDTO;
import com.example.WEG_Selection.matching.dto.RankingTurmaResponseDTO;
import com.example.WEG_Selection.matching.model.enums.PerfilPesos;
import com.example.WEG_Selection.matching.service.MatchingService;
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
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.util.List;

/**
 * Endpoints do matching por critérios, sem IA: candidatos de uma oportunidade, ranking
 * técnico da turma e do aprendiz, e perfis de pesos. Todos são consultas puras: não
 * alteram estado (RF12-A11, constituição regra 1).
 *
 * <p>Atende RF12 e RF13 (specs/004-matching).</p>
 */
@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
@Tag(name = "Matching")
@SecurityRequirement(name = "bearerAuth")
public class MatchingController {

    private final MatchingService matchingService;

    /**
     * Lista os candidatos de uma oportunidade, ranqueados por score.
     *
     * @param id            id da oportunidade
     * @param perfilPesos   perfil para simular sem salvar (opcional)
     * @param frequenciaMin frequência mínima em % (opcional)
     * @param page          página, começando em 0
     * @param size          tamanho da página (1 a 100)
     * @return {@code 200} com o ranking
     */
    @GetMapping("/oportunidades/{id}/candidatos")
    @PreAuthorize("hasAuthority('CANDIDATOS_VISUALIZAR')")
    @Operation(
            summary = "Candidatos ranqueados por critérios (consulta pura, não altera estado)",
            operationId = "get_oportunidades_id_candidatos",
            description = "Permissão exigida: CANDIDATOS_VISUALIZAR. Lista os aprendizes ATIVO, sem "
                    + "oportunidade, das turmas do usuário e ainda não indicados, ordenados por score "
                    + "(0 a 100) decrescente e nome A–Z; só o 1º tem destaque. Requisito obrigatório "
                    + "NAO_ATENDE elimina; SEM_NOTA e SEM_REGISTRO geram alerta. Oportunidade "
                    + "indisponível → resultado SOMENTE_VISUALIZACAO; sem candidatos → "
                    + "NENHUMA_INDICACAO. perfilPesos simula outro perfil sem salvar. Trechos de "
                    + "conversa só com CONVERSA_VISUALIZAR. Atende RF12 (spec 004)."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Sucesso",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = CandidatosResponseDTO.class))),
            @ApiResponse(responseCode = "400", description = "Parâmetro inválido (ex.: perfilPesos fora da lista)",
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
                            schema = @Schema(implementation = ProblemDetail.class)))
    })
    public ResponseEntity<CandidatosResponseDTO> listarCandidatos(
            @Parameter(description = "Id da oportunidade.", example = "20")
            @PathVariable Long id,
            @Parameter(description = "Perfil de pesos para simular sem salvar.", example = "FOCO_DESEMPENHO")
            @RequestParam(required = false) PerfilPesos perfilPesos,
            @Parameter(description = "Frequência mínima em %.", example = "75")
            @RequestParam(required = false) BigDecimal frequenciaMin,
            @Parameter(description = "Página, começando em 0.", example = "0")
            @RequestParam(defaultValue = "0") int page,
            @Parameter(description = "Tamanho da página (1 a 100).", example = "20")
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(matchingService.listarCandidatos(id, perfilPesos, frequenciaMin, page, size));
    }

    /**
     * Ranking técnico da turma.
     *
     * @param id   id da turma
     * @param page página, começando em 0
     * @param size tamanho da página (1 a 100)
     * @return {@code 200} com o ranking da turma
     */
    @GetMapping("/turmas/{id}/ranking")
    @PreAuthorize("hasAuthority('RANKING_VISUALIZAR')")
    @Operation(
            summary = "Ranking técnico da turma",
            operationId = "get_turmas_id_ranking",
            description = "Permissão exigida: RANKING_VISUALIZAR. Aprendizes ATIVO da turma por média "
                    + "global decrescente (escala 0–10), desempate por nome A–Z, posição sequencial, "
                    + "paginado. Turma fora do escopo → 403. Atende RF13-A1, A3 e A4 (spec 004)."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Sucesso",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = RankingTurmaResponseDTO.class))),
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
    public ResponseEntity<RankingTurmaResponseDTO> rankingDaTurma(
            @Parameter(description = "Id da turma.", example = "1")
            @PathVariable Long id,
            @Parameter(description = "Página, começando em 0.", example = "0")
            @RequestParam(defaultValue = "0") int page,
            @Parameter(description = "Tamanho da página (1 a 100).", example = "20")
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(matchingService.rankingDaTurma(id, page, size));
    }

    /**
     * Posição do aprendiz no ranking técnico da turma.
     *
     * @param id id do aprendiz
     * @return {@code 200} com a posição e a média
     */
    @GetMapping("/aprendizes/{id}/ranking")
    @PreAuthorize("hasAuthority('RANKING_VISUALIZAR')")
    @Operation(
            summary = "Classificação técnica e posição na turma",
            operationId = "get_aprendizes_id_ranking",
            description = "Permissão exigida: RANKING_VISUALIZAR. Devolve a posição do aprendiz no "
                    + "ranking técnico da sua turma e a média global. Aprendiz fora do escopo → 403. "
                    + "Atende RF13-A2 e A4 (spec 004)."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Sucesso",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = RankingAprendizDTO.class))),
            @ApiResponse(responseCode = "401", description = "Não autenticado",
                    content = @Content(mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "403", description = "Sem permissão ou fora do escopo",
                    content = @Content(mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "404", description = "Aprendiz não encontrado",
                    content = @Content(mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetail.class)))
    })
    public ResponseEntity<RankingAprendizDTO> rankingDoAprendiz(
            @Parameter(description = "Id do aprendiz.", example = "7")
            @PathVariable Long id) {
        return ResponseEntity.ok(matchingService.rankingDoAprendiz(id));
    }

    /**
     * Lista os perfis de pesos prontos.
     *
     * @return {@code 200} com os perfis
     */
    @GetMapping("/perfis-pesos")
    @Operation(
            summary = "Perfis de pesos prontos",
            operationId = "get_perfis_pesos",
            description = "Permissão exigida: autenticado. Lista os perfis EQUILIBRADO e "
                    + "FOCO_DESEMPENHO com os pesos de cada critério (seção 3 da spec 004)."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Sucesso"),
            @ApiResponse(responseCode = "401", description = "Não autenticado",
                    content = @Content(mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetail.class)))
    })
    public ResponseEntity<List<PerfilPesosDTO>> listarPerfis() {
        return ResponseEntity.ok(matchingService.listarPerfis());
    }
}
