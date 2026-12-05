package com.example.WEG_Selection.aprendiz.controller;

import com.example.WEG_Selection.aprendiz.dto.processo.AprendizProcessoDTO;
import com.example.WEG_Selection.aprendiz.service.AprendizProcessoService;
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
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Aprendizes a até 120 dias da formatura, na visão do autor do processo
 * ({@code /api/v1/aprendizes/proximos-formatura}).
 *
 * <p>Atende RF22 (specs/008-aprendizes-do-autor-do-processo).</p>
 */
@RestController
@RequestMapping("/api/v1/aprendizes")
@RequiredArgsConstructor
@Tag(name = "Aprendizes e turmas")
public class AprendizProcessoController {

    private final AprendizProcessoService service;

    /**
     * Lista os aprendizes que se formam nos próximos 120 dias, com situação e resumo.
     *
     * @param usuario usuário autenticado
     * @return {@code 200} com os aprendizes
     */
    @GetMapping("/proximos-formatura")
    @PreAuthorize("hasAuthority('APRENDIZ_VISUALIZAR')")
    @SecurityRequirement(name = "bearerAuth")
    @Operation(
            summary = "Lista os aprendizes a até 120 dias da formatura, com situação no processo",
            operationId = "get_aprendizes_proximos_formatura",
            description = "Permissão exigida: APRENDIZ_VISUALIZAR. Aprendizes ATIVO que se formam entre hoje "
                    + "e os próximos 120 dias, de todos os cursos no escopo do usuário (o autor do processo vê "
                    + "todos), ordenados pela formatura mais próxima. Cada um traz a situação calculada "
                    + "(SELECIONADO, EM_ENTREVISTA, INDICADO, NAO_SELECIONADO ou DISPONIVEL), as áreas de "
                    + "interesse, as competências marcadas nas conversas com a contagem e o histórico de "
                    + "indicações e entrevistas, e a última conversa 'Vagas de interesse' (provisório, RF22-A6). "
                    + "Não traz notas, CPF nem o texto das outras conversas (RF22)."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Sucesso",
                    content = @Content(mediaType = "application/json",
                            array = @ArraySchema(schema = @Schema(implementation = AprendizProcessoDTO.class)))),
            @ApiResponse(responseCode = "401", description = "Não autenticado",
                    content = @Content(mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "403", description = "Sem permissão",
                    content = @Content(mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetail.class)))
    })
    public ResponseEntity<List<AprendizProcessoDTO>> listar(
            @Parameter(hidden = true) @AuthenticationPrincipal Usuario usuario) {
        return ResponseEntity.ok(service.listar(usuario));
    }
}
