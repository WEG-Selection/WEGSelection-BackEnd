package com.example.WEG_Selection.indicacao.controller;

import com.example.WEG_Selection.indicacao.dto.AlterarStatusIndicacaoRequestDTO;
import com.example.WEG_Selection.indicacao.dto.CancelarIndicacaoRequestDTO;
import com.example.WEG_Selection.indicacao.dto.IndicacaoResponseDTO;
import com.example.WEG_Selection.indicacao.model.enums.StatusIndicacao;
import com.example.WEG_Selection.indicacao.service.IndicacaoAcompanhamentoService;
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
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Acompanhamento das indicações: listagem, mudança de status e cancelamento.
 *
 * <p>Atende RF14-A7, RF15-A1, RF15-A2 e RF15-A3 (specs/005-indicacoes-entrevistas-alocacao).</p>
 */
@RestController
@RequestMapping("/api/v1/indicacoes")
@RequiredArgsConstructor
@Tag(name = "Indicações e alocação")
public class IndicacaoAcompanhamentoController {

    private final IndicacaoAcompanhamentoService service;

    /**
     * Lista indicações com filtros, paginado e no escopo do usuário.
     *
     * @param oportunidadeId filtro opcional por oportunidade
     * @param aprendizId     filtro opcional por aprendiz
     * @param status         filtro opcional por status
     * @param pageable       paginação
     * @param usuario        usuário autenticado
     * @return {@code 200} com a página de indicações
     */
    @GetMapping
    @PreAuthorize("hasAuthority('INDICACAO_VISUALIZAR')")
    @SecurityRequirement(name = "bearerAuth")
    @Operation(
            summary = "Lista e acompanha indicações",
            operationId = "get_indicacoes",
            description = "Permissão exigida: INDICACAO_VISUALIZAR. Filtros opcionais oportunidadeId, "
                    + "aprendizId e status, combinados com E; paginado. Só indicações de aprendizes no "
                    + "escopo do usuário (coordenador: cursos das suas turmas) (RF15-A1)."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Sucesso"),
            @ApiResponse(responseCode = "400", description = "Status desconhecido",
                    content = @Content(mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "401", description = "Não autenticado",
                    content = @Content(mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "403", description = "Sem permissão ou fora do escopo",
                    content = @Content(mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetail.class)))
    })
    public ResponseEntity<Page<IndicacaoResponseDTO>> listar(
            @Parameter(description = "Id da oportunidade") @RequestParam(required = false) Long oportunidadeId,
            @Parameter(description = "Id do aprendiz") @RequestParam(required = false) Long aprendizId,
            @Parameter(description = "Status da indicação") @RequestParam(required = false) StatusIndicacao status,
            @ParameterObject Pageable pageable,
            @Parameter(hidden = true) @AuthenticationPrincipal Usuario usuario) {
        return ResponseEntity.ok(service.listar(oportunidadeId, aprendizId, status, pageable, usuario));
    }

    /**
     * Muda o status da indicação pela máquina de estados.
     *
     * @param id      identificador da indicação
     * @param request novo status
     * @param usuario usuário autenticado
     * @return {@code 200} com a indicação atualizada
     */
    @PatchMapping("/{id}/status")
    @PreAuthorize("hasAuthority('INDICACAO_ALTERAR_STATUS')")
    @SecurityRequirement(name = "bearerAuth")
    @Operation(
            summary = "Altera status da indicação",
            operationId = "patch_indicacoes_id_status",
            description = "Permissão exigida: INDICACAO_ALTERAR_STATUS. Só transições da máquina: "
                    + "INDICADA → EM_ENTREVISTA | RETIRADA; EM_ENTREVISTA → APROVADA | REPROVADA | "
                    + "RETIRADA. Outra transição → 422 (RF15-A2). Com entrevista AGENDADA, APROVADA e "
                    + "REPROVADA vêm só do registro do resultado (422). Grava auditoria (RF15-A3)."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Sucesso",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = IndicacaoResponseDTO.class))),
            @ApiResponse(responseCode = "400", description = "Status ausente ou desconhecido",
                    content = @Content(mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "401", description = "Não autenticado",
                    content = @Content(mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "403", description = "Sem permissão ou fora do escopo",
                    content = @Content(mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "404", description = "Indicação não encontrada",
                    content = @Content(mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "422", description = "Transição inválida",
                    content = @Content(mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetail.class)))
    })
    public ResponseEntity<IndicacaoResponseDTO> alterarStatus(
            @Parameter(description = "Id da indicação", example = "1") @PathVariable Long id,
            @Valid @RequestBody AlterarStatusIndicacaoRequestDTO request,
            @Parameter(hidden = true) @AuthenticationPrincipal Usuario usuario) {
        return ResponseEntity.ok(service.alterarStatus(id, request.status(), usuario));
    }

    /**
     * Cancela a indicação ({@code RETIRADA}) com motivo.
     *
     * @param id      identificador da indicação
     * @param request motivo do cancelamento
     * @param usuario usuário autenticado
     * @return {@code 200} com a indicação cancelada
     */
    @PostMapping("/{id}/cancelar")
    @PreAuthorize("hasAuthority('INDICACAO_CANCELAR')")
    @SecurityRequirement(name = "bearerAuth")
    @Operation(
            summary = "Cancela a indicação (RETIRADA)",
            operationId = "post_indicacoes_id_cancelar",
            description = "Permissão exigida: INDICACAO_CANCELAR. Motivo obrigatório (400). Só "
                    + "indicação INDICADA ou EM_ENTREVISTA (422); aprendiz fora do escopo → 403. A "
                    + "indicação vai a RETIRADA e o aprendiz volta a ficar sem oportunidade (RF14-A7)."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Sucesso",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = IndicacaoResponseDTO.class))),
            @ApiResponse(responseCode = "400", description = "Motivo ausente",
                    content = @Content(mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "401", description = "Não autenticado",
                    content = @Content(mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "403", description = "Sem permissão ou fora do escopo",
                    content = @Content(mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "404", description = "Indicação não encontrada",
                    content = @Content(mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "422", description = "Indicação já em estado final",
                    content = @Content(mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetail.class)))
    })
    public ResponseEntity<IndicacaoResponseDTO> cancelar(
            @Parameter(description = "Id da indicação", example = "1") @PathVariable Long id,
            @Valid @RequestBody CancelarIndicacaoRequestDTO request,
            @Parameter(hidden = true) @AuthenticationPrincipal Usuario usuario) {
        return ResponseEntity.ok(service.cancelar(id, request.motivo(), usuario));
    }
}
