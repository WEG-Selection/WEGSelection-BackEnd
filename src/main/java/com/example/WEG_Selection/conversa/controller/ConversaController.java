package com.example.WEG_Selection.conversa.controller;

import com.example.WEG_Selection.conversa.dto.ConversaRequestDTO;
import com.example.WEG_Selection.conversa.dto.ConversaResponseDTO;
import com.example.WEG_Selection.conversa.service.ConversaService;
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
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

/**
 * Registro e consulta das conversas com o aprendiz (spec 002).
 *
 * <p>A conversa é imutável: existem apenas as rotas de registro e de consulta,
 * sem edição nem exclusão — a correção é o registro de uma nova conversa
 * (RF05-A3). O texto da conversa só é devolvido a quem tem a permissão
 * {@code CONVERSA_VISUALIZAR} (constituição, regra 4).</p>
 *
 * <p>Atende RF05-A1, RF05-A2, RF05-A3, RF05-A4, RF05-A5, RF05-A8, RF06-A1,
 * RF06-A2 e RF06-A3 (specs/002-conversas-e-interesses).</p>
 */
@RestController
@RequestMapping("/api/v1/aprendizes/{id}/conversas")
@RequiredArgsConstructor
@Tag(name = "Conversas e interesses")
public class ConversaController {

    private final ConversaService conversaService;

    /**
     * Lista o histórico de conversas do aprendiz, mais recentes primeiro.
     *
     * <p>Aprendiz sem histórico devolve {@code 200} com lista vazia; aprendiz
     * inexistente devolve {@code 404} e aprendiz fora do escopo do usuário
     * devolve {@code 403}.</p>
     *
     * @param id            id do aprendiz
     * @param de            início do período ({@code AAAA-MM-DD} ou data e hora ISO-8601), opcional
     * @param ate           fim do período ({@code AAAA-MM-DD} ou data e hora ISO-8601), opcional
     * @param competenciaId competência que a conversa precisa ter marcada, opcional
     * @param page          número da página (zero-based)
     * @param size          tamanho da página
     * @param autor         usuário logado que faz a consulta
     * @return {@code 200} com a página de conversas
     */
    @GetMapping
    @PreAuthorize("hasAuthority('CONVERSA_VISUALIZAR')")
    @SecurityRequirement(name = "bearerAuth")
    @Operation(
            summary = "Histórico de conversas",
            operationId = "get_aprendizes_id_conversas",
            description = "Permissão exigida: CONVERSA_VISUALIZAR. Lista paginada das conversas do "
                    + "aprendiz, mais recentes primeiro, com filtros opcionais de período (de, ate) e de "
                    + "competência (competenciaId). Aprendiz sem histórico devolve 200 com lista vazia; "
                    + "aprendiz fora do escopo do usuário devolve 403."
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Sucesso",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = Page.class))),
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
                            schema = @Schema(implementation = ProblemDetail.class)))
    })
    public ResponseEntity<Page<ConversaResponseDTO>> listar(
            @Parameter(description = "Id do aprendiz", example = "7")
            @PathVariable Long id,
            @Parameter(description = "Início do período filtro (AAAA-MM-DD ou data e hora ISO-8601)", example = "2026-02-01")
            @RequestParam(required = false) String de,
            @Parameter(description = "Fim do período filtro (AAAA-MM-DD ou data e hora ISO-8601)", example = "2026-02-28")
            @RequestParam(required = false) String ate,
            @Parameter(description = "Só conversas marcadas com esta competência", example = "1")
            @RequestParam(required = false) Long competenciaId,
            @Parameter(description = "Número da página (começa em zero)", example = "0")
            @RequestParam(defaultValue = "0") int page,
            @Parameter(description = "Tamanho da página", example = "20")
            @RequestParam(defaultValue = "20") int size,
            @AuthenticationPrincipal Usuario autor
    ) {
        return ResponseEntity.ok(conversaService.listar(id, de, ate, competenciaId, page, size, autor));
    }

    /**
     * Registra uma conversa com o aprendiz.
     *
     * <p>O autor é o usuário logado; o conteúdo é obrigatório e tem no máximo
     * 5000 caracteres; as competências marcadas precisam existir e estar ativas
     * no catálogo. Aprendiz inexistente devolve {@code 404} e aprendiz fora do
     * escopo do usuário devolve {@code 403}.</p>
     *
     * @param id      id do aprendiz
     * @param request assunto (opcional), conteúdo (obrigatório) e competências marcadas
     * @param autor   usuário logado que registra a conversa
     * @return {@code 201} com a conversa registrada
     */
    @PostMapping
    @PreAuthorize("hasAuthority('CONVERSA_CRIAR')")
    @SecurityRequirement(name = "bearerAuth")
    @Operation(
            summary = "Registra conversa",
            operationId = "post_aprendizes_id_conversas",
            description = "Permissão exigida: CONVERSA_CRIAR. O autor é sempre o usuário logado. "
                    + "Conteúdo obrigatório (até 5000 caracteres); assunto e competências são opcionais. "
                    + "Competência inexistente ou inativa no catálogo devolve 400. A conversa é imutável: "
                    + "não há edição nem exclusão."
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "201",
                    description = "Sucesso",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = ConversaResponseDTO.class))),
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
                            schema = @Schema(implementation = ProblemDetail.class)))
    })
    public ResponseEntity<ConversaResponseDTO> registrar(
            @Parameter(description = "Id do aprendiz", example = "7")
            @PathVariable Long id,
            @Valid @RequestBody ConversaRequestDTO request,
            @AuthenticationPrincipal Usuario autor
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(conversaService.registrar(id, request, autor));
    }

    /**
     * Busca uma conversa específica do aprendiz.
     *
     * <p>A conversa precisa pertencer ao aprendiz informado; a turma do aprendiz
     * precisa estar no escopo do usuário, senão a conversa não é revelada. O texto
     * é dado sensível e deve ser lido apenas por quem tem conversa visível
     * (constituição, regras 2 e 4).</p>
     *
     * <p>Rota do contrato: {@code GET /api/v1/aprendizes/{id}/conversas/{conversaId}}
     * (NC-10). Antes, por causa do mapeamento da classe, o caminho efetivo era
     * {@code /api/v1/aprendizes/{id}/conversas/{aprendizId}/conversas/{conversaId}}; esse
     * caminho antigo continua respondendo em {@link #findConversaByIdCaminhoAntigo} até o
     * front migrar. Exige {@code CONVERSA_VISUALIZAR}, porque o texto da conversa é dado
     * sensível (constituição, regra 4; NC-03).</p>
     *
     * @param id         id do aprendiz
     * @param conversaId id da conversa
     * @param usuario    usuário logado que faz a consulta
     * @return {@code 200} com a conversa encontrada
     */
    @GetMapping("/{conversaId}")
    @PreAuthorize("hasAuthority('CONVERSA_VISUALIZAR')")
    @SecurityRequirement(name = "bearerAuth")
    @Operation(
            summary = "Detalha uma conversa do aprendiz",
            operationId = "get_aprendizes_id_conversas_id",
            description = "Permissão exigida: CONVERSA_VISUALIZAR. Devolve uma conversa do aprendiz; "
                    + "a turma precisa estar no escopo do usuário, senão a conversa não é revelada. "
                    + "O texto é dado sensível (constituição, regra 4)."
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Sucesso",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = ConversaResponseDTO.class))),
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
                    description = "Conversa não encontrada para o aprendiz",
                    content = @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetail.class)))
    })
    public ResponseEntity<ConversaResponseDTO> findConversaById(
            @Parameter(description = "Id do aprendiz", example = "1")
            @PathVariable Long id,
            @Parameter(description = "Id da conversa", example = "1")
            @PathVariable Long conversaId,
            @Parameter(hidden = true) @AuthenticationPrincipal Usuario usuario
    ){
        return ResponseEntity.ok(conversaService.findById(usuario, id, conversaId));
    }

    /**
     * Caminho antigo do detalhe da conversa, com o trecho {@code /conversas} repetido
     * (NC-10). Mantido só para o front não quebrar enquanto migra para
     * {@code GET /api/v1/aprendizes/{id}/conversas/{conversaId}}; depois, remover.
     *
     * @param aprendizId id do aprendiz
     * @param conversaId id da conversa
     * @param usuario    usuário logado que faz a consulta
     * @return {@code 200} com a conversa encontrada
     * @deprecated use {@link #findConversaById}
     */
    @Deprecated(forRemoval = true)
    @GetMapping("/{aprendizId}/conversas/{conversaId}")
    @PreAuthorize("hasAuthority('CONVERSA_VISUALIZAR')")
    @SecurityRequirement(name = "bearerAuth")
    @Operation(
            summary = "Detalha uma conversa do aprendiz (caminho antigo)",
            operationId = "get_aprendizes_id_conversas_id_caminho_antigo",
            deprecated = true,
            description = "Caminho antigo, com /conversas repetido (NC-10). Use "
                    + "GET /api/v1/aprendizes/{id}/conversas/{conversaId}."
    )
    public ResponseEntity<ConversaResponseDTO> findConversaByIdCaminhoAntigo(
            @PathVariable Long aprendizId,
            @PathVariable Long conversaId,
            @Parameter(hidden = true) @AuthenticationPrincipal Usuario usuario
    ){
        return ResponseEntity.ok(conversaService.findById(usuario, aprendizId, conversaId));
    }
}
