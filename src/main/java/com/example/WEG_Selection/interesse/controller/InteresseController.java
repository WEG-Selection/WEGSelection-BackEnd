package com.example.WEG_Selection.interesse.controller;

import jakarta.validation.Valid;
import com.example.WEG_Selection.interesse.dto.InteresseRequestDTO;
import com.example.WEG_Selection.interesse.dto.InteresseResponseDTO;
import com.example.WEG_Selection.interesse.service.InteresseService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Manutenção das áreas de interesse ({@code area_interesse}).
 *
 * <p>Expõe o cadastro e a consulta usados na spec 002. A rota implementada aqui
 * ({@code /interesse}) não corresponde ao contrato de {@code specs/openapi.yaml},
 * que prevê {@code GET /areas-interesse} e {@code PUT /aprendizes/{id}/interesses};
 * a divergência foi registrada e o código foi apenas documentado, sem alteração
 * de rota (Atende RF05-A7, specs/002-conversas-e-interesses).</p>
 */
@RestController
@RequestMapping("/interesse")
@Tag(name = "Conversas e interesses")
public class InteresseController {

    private final InteresseService service;

    public InteresseController(InteresseService service) {
        this.service = service;
    }

    /**
     * Cadastra uma nova área de interesse ativa.
     *
     * @param dto nome (obrigatório) e descrição (opcional) da área
     * @return {@code 201} com a área cadastrada
     */
    @PostMapping
    @SecurityRequirement(name = "bearerAuth")
    @Operation(
            summary = "Cadastra área de interesse",
            description = "Permissão exigida: autenticado (o código não declara permissão específica). "
                    + "Rota não prevista em specs/openapi.yaml: o contrato prevê apenas GET /areas-interesse "
                    + "e PUT /aprendizes/{id}/interesses. Atende RF05-A7 (specs/002-conversas-e-interesses)."
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "201",
                    description = "Sucesso",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = InteresseResponseDTO.class))),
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
                            schema = @Schema(implementation = ProblemDetail.class)))
    })
    public ResponseEntity<InteresseResponseDTO> criar (@Valid @RequestBody InteresseRequestDTO dto) {
        InteresseResponseDTO criado = service.criar(dto);
        return  ResponseEntity.status(HttpStatus.CREATED).body(criado);
    }

    /**
     * Lista as áreas de interesse ativas.
     *
     * @return {@code 200} com as áreas de interesse ativas
     */
    @GetMapping
    @SecurityRequirement(name = "bearerAuth")
    @Operation(
            summary = "Lista áreas de interesse ativas",
            description = "Permissão exigida: autenticado (o código não declara permissão específica). "
                    + "A rota implementada é /interesse; o contrato prevê GET /areas-interesse. "
                    + "Atende RF05-A7 (specs/002-conversas-e-interesses)."
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Sucesso",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = InteresseResponseDTO.class))),
            @ApiResponse(
                    responseCode = "401",
                    description = "Não autenticado",
                    content = @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetail.class)))
    })
    public ResponseEntity<List<InteresseResponseDTO>> listar(){
        return ResponseEntity.ok(service.listar());
    }

    /**
     * Busca uma área de interesse ativa pelo id.
     *
     * @param id id da área de interesse
     * @return {@code 200} com a área de interesse encontrada
     */
    @GetMapping("/{id}")
    @SecurityRequirement(name = "bearerAuth")
    @Operation(
            summary = "Detalha uma área de interesse",
            description = "Permissão exigida: autenticado (o código não declara permissão específica). "
                    + "Rota não prevista em specs/openapi.yaml; divergência registrada. "
                    + "Atende RF05-A7 (specs/002-conversas-e-interesses)."
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Sucesso",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = InteresseResponseDTO.class))),
            @ApiResponse(
                    responseCode = "400",
                    description = "Identificador inválido",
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
                    responseCode = "404",
                    description = "Área de interesse não encontrada",
                    content = @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetail.class)))
    })
    public ResponseEntity<InteresseResponseDTO> buscarPorId(
            @Parameter(description = "Id da área de interesse", example = "1")
            @PathVariable Long id) {
        return ResponseEntity.ok(service.buscarPorId(id));
    }

    /**
     * Atualiza nome e descrição de uma área de interesse ativa.
     *
     * @param id  id da área de interesse
     * @param dto nome (obrigatório) e descrição (opcional)
     * @return {@code 200} com a área de interesse atualizada
     */
    @PutMapping("/{id}")
    @SecurityRequirement(name = "bearerAuth")
    @Operation(
            summary = "Atualiza uma área de interesse",
            description = "Permissão exigida: autenticado (o código não declara permissão específica). "
                    + "Rota não prevista em specs/openapi.yaml; divergência registrada. "
                    + "Atende RF05-A7 (specs/002-conversas-e-interesses)."
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Sucesso",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = InteresseResponseDTO.class))),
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
                    responseCode = "404",
                    description = "Área de interesse não encontrada",
                    content = @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetail.class)))
    })
    public ResponseEntity<InteresseResponseDTO> atualizar(
            @Parameter(description = "Id da área de interesse", example = "1")
            @PathVariable Long id,
            @Valid @RequestBody InteresseRequestDTO dto) {
        InteresseResponseDTO atualizado = service.atualizar(id, dto);
        return ResponseEntity.ok(atualizado);
    }

    /**
     * Inativa (exclusão lógica) uma área de interesse.
     *
     * @param id id da área de interesse
     * @return {@code 204} sem conteúdo
     */
    @DeleteMapping("/{id}")
    @SecurityRequirement(name = "bearerAuth")
    @Operation(
            summary = "Inativa uma área de interesse",
            description = "Permissão exigida: autenticado (o código não declara permissão específica). "
                    + "A exclusão é lógica: a área passa a ativo=false. Rota não prevista em "
                    + "specs/openapi.yaml; divergência registrada. Atende RF05-A7 "
                    + "(specs/002-conversas-e-interesses)."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Sucesso"),
            @ApiResponse(
                    responseCode = "400",
                    description = "Identificador inválido",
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
                    responseCode = "404",
                    description = "Área de interesse não encontrada",
                    content = @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetail.class)))
    })
    public ResponseEntity<Void> excluir(
            @Parameter(description = "Id da área de interesse", example = "1")
            @PathVariable Long id) {
        service.excluir(id);

        return ResponseEntity.noContent().build();
    }
}
