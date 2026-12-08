package com.example.WEG_Selection.admin.controller;

import com.example.WEG_Selection.admin.dto.CorrecaoResponseDTO;
import com.example.WEG_Selection.admin.dto.CorrigirResultadoRequestDTO;
import com.example.WEG_Selection.admin.dto.DesfazerIndicacaoRequestDTO;
import com.example.WEG_Selection.admin.service.AdminCorrecaoService;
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
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Correções do administrador ({@code /api/v1/admin/correcoes/**}): corrigir o resultado de
 * uma entrevista e desfazer uma indicação feita por engano.
 *
 * <p>Exige {@code PROCESSO_CORRIGIR}, que pela matriz da spec 000 só o administrador tem.
 * Atende RF23 (specs/009-correcoes-do-administrador).</p>
 */
@RestController
@RequestMapping("/api/v1/admin/correcoes")
@RequiredArgsConstructor
@PreAuthorize("hasAuthority('PROCESSO_CORRIGIR')")
@SecurityRequirement(name = "bearerAuth")
@Tag(name = "Administração")
public class AdminCorrecaoController {

    private final AdminCorrecaoService service;

    /**
     * Corrige o resultado de uma entrevista já decidida.
     *
     * @param id      id da entrevista
     * @param request novo resultado, motivo e se o aprendiz deve ser avisado
     * @param usuario administrador autenticado
     * @return {@code 200} com o que mudou
     */
    @PostMapping("/entrevistas/{id}/resultado")
    @Operation(
            summary = "Corrige o resultado de uma entrevista",
            operationId = "post_admin_correcoes_entrevistas_id_resultado",
            description = "Permissão exigida: PROCESSO_CORRIGIR. Só em entrevista APROVADO ou REPROVADO "
                    + "(422). Novo resultado APROVADO, REPROVADO ou PENDENTE (volta para AGENDADA e a "
                    + "indicação para EM_ENTREVISTA). Ao tirar uma seleção, devolve as indicações anuladas "
                    + "por ela e reabre a oportunidade finalizada por vagas preenchidas. Ao virar seleção, "
                    + "aplica as regras do registro normal (422 se o aprendiz já está selecionado em outra "
                    + "vaga ou se as vagas estão preenchidas). Motivo obrigatório (400). E-mail ao aprendiz "
                    + "só com notificarAprendiz = true. Grava histórico (RF23-A1 a RF23-A5)."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Corrigido",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = CorrecaoResponseDTO.class))),
            @ApiResponse(responseCode = "400", description = "Dados inválidos",
                    content = @Content(mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "401", description = "Não autenticado",
                    content = @Content(mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "403", description = "Sem permissão",
                    content = @Content(mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "404", description = "Entrevista não encontrada",
                    content = @Content(mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "422", description = "Correção não permitida",
                    content = @Content(mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetail.class)))
    })
    public ResponseEntity<CorrecaoResponseDTO> corrigirResultado(
            @Parameter(description = "Id da entrevista", example = "12") @PathVariable Long id,
            @Valid @RequestBody CorrigirResultadoRequestDTO request,
            @Parameter(hidden = true) @AuthenticationPrincipal Usuario usuario) {
        return ResponseEntity.ok(service.corrigirResultadoEntrevista(id, request.resultado(), request.motivo(),
                Boolean.TRUE.equals(request.notificarAprendiz()), usuario));
    }

    /**
     * Desfaz uma indicação feita por engano.
     *
     * @param id      id da indicação
     * @param request motivo
     * @param usuario administrador autenticado
     * @return {@code 200} com o que mudou
     */
    @PostMapping("/indicacoes/{id}/desfazer")
    @Operation(
            summary = "Desfaz uma indicação feita por engano",
            operationId = "post_admin_correcoes_indicacoes_id_desfazer",
            description = "Permissão exigida: PROCESSO_CORRIGIR. Só indicação INDICADA ou EM_ENTREVISTA "
                    + "(422; com resultado, corrija antes para PENDENTE). A indicação vai para RETIRADA e "
                    + "as entrevistas AGENDADA dela viram CANCELADA. Motivo obrigatório (400). Grava "
                    + "histórico (RF23-A6)."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Desfeita",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = CorrecaoResponseDTO.class))),
            @ApiResponse(responseCode = "400", description = "Dados inválidos",
                    content = @Content(mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "401", description = "Não autenticado",
                    content = @Content(mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "403", description = "Sem permissão",
                    content = @Content(mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "404", description = "Indicação não encontrada",
                    content = @Content(mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "422", description = "Indicação não está em aberto",
                    content = @Content(mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetail.class)))
    })
    public ResponseEntity<CorrecaoResponseDTO> desfazerIndicacao(
            @Parameter(description = "Id da indicação", example = "30") @PathVariable Long id,
            @Valid @RequestBody DesfazerIndicacaoRequestDTO request,
            @Parameter(hidden = true) @AuthenticationPrincipal Usuario usuario) {
        return ResponseEntity.ok(service.desfazerIndicacao(id, request.motivo(), usuario));
    }
}
