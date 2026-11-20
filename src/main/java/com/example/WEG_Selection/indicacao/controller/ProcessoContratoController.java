package com.example.WEG_Selection.indicacao.controller;

import com.example.WEG_Selection.entrevista.dto.EntrevistaRequestDTO;
import com.example.WEG_Selection.entrevista.dto.EntrevistaResponseDTO;
import com.example.WEG_Selection.entrevista.service.EntrevistaService;
import com.example.WEG_Selection.indicacao.dto.AgendarEntrevistaRequestDTO;
import com.example.WEG_Selection.indicacao.dto.IndicacaoRequestDTO;
import com.example.WEG_Selection.indicacao.dto.IndicacaoResponseDTO;
import com.example.WEG_Selection.indicacao.dto.IndicarAprendizRequestDTO;
import com.example.WEG_Selection.indicacao.service.IndicacaoService;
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
import org.springframework.web.util.UriComponentsBuilder;

import java.net.URI;

/**
 * Rotas de criação no formato do contrato, que usam o recurso pai no caminho:
 * {@code POST /api/v1/oportunidades/{id}/indicacoes} e
 * {@code POST /api/v1/indicacoes/{id}/entrevista}.
 *
 * <p>As regras são as mesmas de {@code POST /indicacoes} e {@code POST /entrevistas}, que
 * continuam respondendo para o front. Atende RF14-A1 e RF16-A1
 * (specs/005-indicacoes-entrevistas-alocacao).</p>
 */
@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
@Tag(name = "Indicações e alocação")
public class ProcessoContratoController {

    private final IndicacaoService indicacaoService;
    private final EntrevistaService entrevistaService;

    /**
     * Indica um aprendiz para a oportunidade do caminho.
     *
     * @param id      identificador da oportunidade
     * @param request aprendiz indicado
     * @return {@code 201} com a indicação e o cabeçalho {@code Location}
     */
    @PostMapping("/oportunidades/{id}/indicacoes")
    @PreAuthorize("hasAuthority('INDICACAO_CRIAR')")
    @SecurityRequirement(name = "bearerAuth")
    @Operation(
            summary = "Registra indicação",
            operationId = "post_oportunidades_id_indicacoes",
            description = "Permissão exigida: INDICACAO_CRIAR. Oportunidade indisponível ou aprendiz já "
                    + "indicado → 409; aprendiz não elegível ou inativo → 422; fora do escopo → 403; "
                    + "aprendiz ou oportunidade inexistente → 404 (RF14-A1 a A6)."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Criado; Location aponta para a indicação",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = IndicacaoResponseDTO.class))),
            @ApiResponse(responseCode = "400", description = "Validação",
                    content = @Content(mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "401", description = "Não autenticado",
                    content = @Content(mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "403", description = "Sem permissão ou fora do escopo",
                    content = @Content(mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "404", description = "Aprendiz ou oportunidade não encontrado",
                    content = @Content(mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "409", description = "Oportunidade indisponível ou indicação repetida",
                    content = @Content(mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "422", description = "Aprendiz não elegível",
                    content = @Content(mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetail.class)))
    })
    public ResponseEntity<IndicacaoResponseDTO> indicar(
            @Parameter(description = "Id da oportunidade", example = "1") @PathVariable Long id,
            @Valid @RequestBody IndicarAprendizRequestDTO request,
            UriComponentsBuilder uri) {
        IndicacaoResponseDTO criada = indicacaoService.criarIndicacao(new IndicacaoRequestDTO(id, request.aprendizId()));
        URI location = uri.path("/api/v1/indicacoes/{id}").buildAndExpand(criada.id()).toUri();
        return ResponseEntity.created(location).body(criada);
    }

    /**
     * Agenda a entrevista da indicação do caminho.
     *
     * @param id      identificador da indicação
     * @param request dados do agendamento
     * @param usuario usuário autenticado, registrado como quem agendou
     * @param uri     base para o cabeçalho {@code Location}
     * @return {@code 201} com a entrevista e o cabeçalho {@code Location}
     */
    @PostMapping("/indicacoes/{id}/entrevista")
    @PreAuthorize("hasAuthority('ENTREVISTA_CRIAR')")
    @SecurityRequirement(name = "bearerAuth")
    @Operation(
            summary = "Agenda entrevista",
            operationId = "post_indicacoes_id_entrevista",
            description = "Permissão exigida: ENTREVISTA_CRIAR. Só com indicação INDICADA e uma "
                    + "entrevista por indicação (422); a indicação passa a EM_ENTREVISTA. Sem gestor, "
                    + "usa o responsável da vaga (RF16-A1)."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Criado; Location aponta para a entrevista",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = EntrevistaResponseDTO.class))),
            @ApiResponse(responseCode = "400", description = "Validação",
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
            @ApiResponse(responseCode = "422", description = "Indicação não está INDICADA ou já tem entrevista",
                    content = @Content(mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetail.class)))
    })
    public ResponseEntity<EntrevistaResponseDTO> agendarEntrevista(
            @Parameter(description = "Id da indicação", example = "1") @PathVariable Long id,
            @Valid @RequestBody AgendarEntrevistaRequestDTO request,
            @Parameter(hidden = true) @AuthenticationPrincipal Usuario usuario,
            UriComponentsBuilder uri) {
        EntrevistaResponseDTO criada = entrevistaService.create(new EntrevistaRequestDTO(
                id, usuario == null ? null : usuario.getId(), request.dataHora(), request.local(),
                request.gestor(), request.observacao(), null));
        URI location = uri.path("/api/v1/entrevistas/{id}").buildAndExpand(criada.id()).toUri();
        return ResponseEntity.created(location).body(criada);
    }
}
