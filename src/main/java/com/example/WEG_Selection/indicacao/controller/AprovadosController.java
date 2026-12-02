package com.example.WEG_Selection.indicacao.controller;

import com.example.WEG_Selection.indicacao.dto.AprovadoDetalheDTO;
import com.example.WEG_Selection.indicacao.dto.AprovadoResumoDTO;
import com.example.WEG_Selection.indicacao.service.AprovadosService;
import com.example.WEG_Selection.turma.model.enums.Turno;
import com.example.WEG_Selection.usuario.model.Usuario;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Tela "Aprendizes Aprovados": {@code GET /api/v1/aprovados} e
 * {@code GET /api/v1/aprovados/{id}}.
 *
 * <p>Atende RF15-A4 (specs/005-indicacoes-entrevistas-alocacao).</p>
 */
@RestController
@RequestMapping("/api/v1/aprovados")
@RequiredArgsConstructor
@Tag(name = "Indicações e alocação")
public class AprovadosController {

    private final AprovadosService aprovadosService;

    /**
     * Lista os aprendizes aprovados.
     *
     * @param busca    trecho do nome do aprendiz ou do título da vaga
     * @param turmaId  filtro opcional por turma
     * @param cursoId  filtro opcional por curso
     * @param turno    filtro opcional pelo turno da turma
     * @param pageable paginação
     * @param usuario  usuário autenticado
     * @return {@code 200} com a página de aprovados
     */
    @GetMapping
    @PreAuthorize("hasAuthority('APROVADOS_VISUALIZAR')")
    @SecurityRequirement(name = "bearerAuth")
    @Operation(
            summary = "Lista aprendizes aprovados",
            operationId = "get_aprovados",
            description = "Permissão exigida: APROVADOS_VISUALIZAR. Indicações APROVADA com o título da "
                    + "vaga e o nome do aprendiz, mais recentes primeiro. Filtros opcionais busca (nome do "
                    + "aprendiz ou título da vaga, sem diferenciar acento), turmaId, cursoId e turno da "
                    + "turma. O 4º filtro da tela segue [CONFIRMAR] (RF15-A4)."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Sucesso"),
            @ApiResponse(responseCode = "400", description = "Turno desconhecido",
                    content = @Content(mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "401", description = "Não autenticado",
                    content = @Content(mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "403", description = "Sem permissão ou fora do escopo",
                    content = @Content(mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetail.class)))
    })
    public ResponseEntity<Page<AprovadoResumoDTO>> listar(
            @Parameter(description = "Nome do aprendiz ou título da vaga") @RequestParam(required = false) String busca,
            @Parameter(description = "Id da turma") @RequestParam(required = false) Long turmaId,
            @Parameter(description = "Id do curso") @RequestParam(required = false) Long cursoId,
            @Parameter(description = "Turno da turma") @RequestParam(required = false) Turno turno,
            @ParameterObject Pageable pageable,
            @Parameter(hidden = true) @AuthenticationPrincipal Usuario usuario) {
        return ResponseEntity.ok(aprovadosService.listar(busca, turmaId, cursoId, turno, pageable, usuario));
    }

    /**
     * Detalha um aprovado.
     *
     * @param id      id da indicação aprovada
     * @param usuario usuário autenticado
     * @return {@code 200} com o detalhe
     */
    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('APROVADOS_VISUALIZAR')")
    @SecurityRequirement(name = "bearerAuth")
    @Operation(
            summary = "Detalhe do aprovado, vaga e contratação",
            operationId = "get_aprovados_id",
            description = "Permissão exigida: APROVADOS_VISUALIZAR. Traz o aprendiz (CPF mascarado), a "
                    + "vaga, a contratação (alocação, se houver) e o bloco porQueIndicado (score, perfil, "
                    + "composição, quem indicou e quando). Indicação inexistente ou não aprovada → 404."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Sucesso",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = AprovadoDetalheDTO.class))),
            @ApiResponse(responseCode = "401", description = "Não autenticado",
                    content = @Content(mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "403", description = "Sem permissão ou fora do escopo",
                    content = @Content(mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "404", description = "Aprovado não encontrado",
                    content = @Content(mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetail.class)))
    })
    public ResponseEntity<AprovadoDetalheDTO> detalhar(
            @Parameter(description = "Id da indicação aprovada", example = "1") @PathVariable Long id,
            @Parameter(hidden = true) @AuthenticationPrincipal Usuario usuario) {
        return ResponseEntity.ok(aprovadosService.detalhar(id, usuario));
    }
}
