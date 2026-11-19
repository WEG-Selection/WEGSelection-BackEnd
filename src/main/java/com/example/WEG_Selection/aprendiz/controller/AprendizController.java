package com.example.WEG_Selection.aprendiz.controller;

import com.example.WEG_Selection.aprendiz.dto.AprendizRequestDTO;
import com.example.WEG_Selection.aprendiz.dto.AprendizResponseDTO;
import com.example.WEG_Selection.aprendiz.model.enums.Materia;
import com.example.WEG_Selection.aprendiz.service.AprendizService;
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
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.math.BigDecimal;
import java.net.URI;
import java.util.List;
import java.util.Map;

/**
 * Endpoints de cadastro, consulta, atualização, importação e ranking de aprendizes.
 * A listagem, o detalhe e o cadastro seguem o contrato da spec 001; os endpoints de
 * ranking e de importação por planilha não constam do contrato e são documentados
 * conforme implementados. Base {@code /api/v1}, como o restante do contrato.
 *
 * <p>Atende RF03-A1 a RF03-A4, RF04-A1, RF04-A2, RF07 e RF19 (specs/001-aprendizes-e-turmas)
 * e, nos rankings, RF13 (specs/004-matching).</p>
 */
@RestController
@RequestMapping("/api/v1/aprendizes")
@RequiredArgsConstructor
@Tag(name = "Aprendizes e turmas")
public class AprendizController {

    private final AprendizService aprendizService;

    /**
     * Lista aprendizes de forma paginada. O contrato prevê filtros por nome, turma,
     * curso, situação e status, mas o código atual aceita apenas a paginação.
     *
     * @param pageable paginação ({@code page}/{@code size}) e ordenação
     * @return {@code 200} com a página de aprendizes
     */
    @GetMapping
    @PreAuthorize("hasAuthority('APRENDIZ_VISUALIZAR')")
    @SecurityRequirement(name = "bearerAuth")
    @Operation(
            summary = "Lista aprendizes (no escopo)",
            operationId = "get_aprendizes",
            description = "Permissão exigida: APRENDIZ_VISUALIZAR. Lista aprendizes de forma "
                    + "paginada. Escopo: coordenador vê só os aprendizes dos cursos das suas "
                    + "turmas (sem turmas, lista vazia); Gestão CTW e administrador veem todos; "
                    + "fora do escopo, os itens são omitidos (RF04-A3). No código atual os filtros "
                    + "do contrato (nome, turmaId, cursoId, situacao e status) ainda não são aplicados."
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Sucesso",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = Page.class))),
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
    public ResponseEntity<Page<AprendizResponseDTO>> findAll(
            @Parameter(description = "Paginação: page (base 0) e size")
            @ParameterObject Pageable pageable,
            @Parameter(hidden = true) @AuthenticationPrincipal Usuario usuario) {
        return ResponseEntity.ok(aprendizService.findAll(pageable, usuario));
    }


    /**
     * Detalha um aprendiz pelo identificador.
     *
     * @param id identificador do aprendiz
     * @return {@code 200} com o aprendiz
     */
    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('APRENDIZ_VISUALIZAR')")
    @SecurityRequirement(name = "bearerAuth")
    @Operation(
            summary = "Detalha aprendiz (CPF mascarado)",
            operationId = "get_aprendizes_id",
            description = "Permissão exigida: APRENDIZ_VISUALIZAR. O CPF deve ser sempre "
                    + "apresentado mascarado (RF04-A2). Aprendiz fora do escopo do usuário "
                    + "(coordenador: curso que não é de nenhuma das suas turmas) → 403 (RF04-A3)."
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Sucesso",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = AprendizResponseDTO.class))),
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
                            schema = @Schema(implementation = ProblemDetail.class)))
    })
    public ResponseEntity<AprendizResponseDTO> findById(
            @Parameter(description = "Id do aprendiz", example = "1")
            @PathVariable Long id,
            @Parameter(hidden = true) @AuthenticationPrincipal Usuario usuario) {
        return ResponseEntity.ok(aprendizService.findById(id, usuario));
    }

    /**
     * Cadastra um aprendiz manualmente (formulário do front), na turma informada.
     *
     * @param request dados do aprendiz
     * @param usuario usuário autenticado, usado para conferir o escopo da turma
     * @return {@code 201} com o aprendiz criado (CPF mascarado) e o cabeçalho {@code Location}
     */
    @PostMapping
    @PreAuthorize("hasAuthority('APRENDIZ_EDITAR')")
    @SecurityRequirement(name = "bearerAuth")
    @Operation(
            summary = "Cadastra aprendiz",
            operationId = "post_aprendizes",
            description = "Permissão exigida: APRENDIZ_EDITAR. Obrigatórios: nomeCompleto, matricula "
                    + "e turmaId. CPF é opcional; se enviado, aceita com ou sem pontuação, precisa ter "
                    + "11 dígitos válidos e é gravado só com dígitos. CPF e matrícula únicos → 409 "
                    + "(RF03-A2). Turma inexistente → 400; turma CANCELADA/FINALIZADA → 409 (RF03-A3); "
                    + "turma fora do escopo do usuário → 403 (RF03-A4). Área de interesse inexistente "
                    + "→ 400. Sem status, o aprendiz nasce ATIVO. A resposta traz o CPF mascarado."
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "201",
                    description = "Sucesso",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = AprendizResponseDTO.class))),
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
                    responseCode = "409",
                    description = "Conflito (duplicidade ou estado inválido)",
                    content = @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetail.class)))
    })
    public ResponseEntity<AprendizResponseDTO> create(
            @io.swagger.v3.oas.annotations.parameters.RequestBody(
                    description = "Dados do aprendiz a cadastrar", required = true)
            @Valid @RequestBody AprendizRequestDTO request,
            @AuthenticationPrincipal Usuario usuario) {
        AprendizResponseDTO response = aprendizService.create(request, usuario);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(response.id())
                .toUri();
        return ResponseEntity.created(location).body(response);
    }

    /**
     * Atualiza os dados de um aprendiz. O contrato define este recurso como {@code PATCH},
     * enquanto o código expõe {@code PUT}; a divergência de método é registrada.
     *
     * @param id      identificador do aprendiz
     * @param request dados do aprendiz
     * @return {@code 200} com o aprendiz atualizado
     */
    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('APRENDIZ_EDITAR')")
    @SecurityRequirement(name = "bearerAuth")
    @Operation(
            summary = "Atualiza dados do aprendiz",
            operationId = "put_aprendizes_id",
            description = "Permissão exigida: APRENDIZ_EDITAR. O contrato define PATCH "
                    + "/aprendizes/{id} (operationId patch_aprendizes_id); o código implementa "
                    + "PUT com o mesmo caminho. Como o CPF volta sempre mascarado, CPF omitido "
                    + "mantém o atual. CPF ou matrícula de outro aprendiz → 409."
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Sucesso",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = AprendizResponseDTO.class))),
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
                    responseCode = "409",
                    description = "Conflito (CPF ou matrícula de outro aprendiz)",
                    content = @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetail.class)))
    })
    public ResponseEntity<AprendizResponseDTO> update(
            @Parameter(description = "Id do aprendiz", example = "1")
            @PathVariable Long id,
            @io.swagger.v3.oas.annotations.parameters.RequestBody(
                    description = "Dados do aprendiz a atualizar", required = true)
            @Valid @RequestBody AprendizRequestDTO request
    ) {
        return ResponseEntity.ok(aprendizService.update(id, request));
    }

    /**
     * Importa os aprendizes de uma turma a partir da planilha cadastrada na turma.
     *
     * <p>Rota ausente do contrato OpenAPI (a importação em lote é dúvida em aberto na
     * spec 001); documentada conforme implementada.</p>
     *
     * @param turmaId identificador da turma
     * @return {@code 200} com os aprendizes importados
     * @throws Exception se a leitura da planilha falhar
     */
    @PostMapping("/importar/turma/{turmaId}")
    @PreAuthorize("hasAuthority('APRENDIZ_EDITAR')")
    @SecurityRequirement(name = "bearerAuth")
    @Operation(
            summary = "Importa aprendizes da planilha de uma turma",
            description = "Permissão exigida: APRENDIZ_EDITAR, a mesma do cadastro de aprendiz "
                    + "(a operação não consta do contrato). Lê a planilha apontada por turma.urlPlanilha, cria ou atualiza os aprendizes "
                    + "pela matrícula e recalcula a média global. Turma fora do escopo → 403. A URL "
                    + "precisa ser https para host público; sem URL, URL não permitida ou falha no "
                    + "download → 400 (N-05)."
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Sucesso",
                    content = @Content(
                            mediaType = "application/json",
                            array = @ArraySchema(schema = @Schema(implementation = AprendizResponseDTO.class)))),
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
                    responseCode = "400",
                    description = "Turma sem URL, URL não permitida (não https ou endereço interno) ou falha no download",
                    content = @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(
                    responseCode = "404",
                    description = "Turma não encontrada",
                    content = @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetail.class)))
    })
    public ResponseEntity<List<AprendizResponseDTO>> importarPlanilhaPorTurma(
            @Parameter(description = "Id da turma", example = "1")
            @PathVariable Long turmaId,
            @Parameter(hidden = true) @AuthenticationPrincipal Usuario usuario) throws Exception {
        return ResponseEntity.ok(aprendizService.importarPlanilhaPorTurma(turmaId, usuario));
    }

    /**
     * Calcula o ranking de aprendizes por pesos de matérias informados.
     *
     * <p>Rota ausente do contrato OpenAPI, que prevê o ranking por meio de
     * {@code POST /oportunidades/{id}/candidatos}; documentada conforme implementada.</p>
     *
     * @param pesosVaga pesos por matéria usados no cálculo
     * @return {@code 200} com os aprendizes ordenados por score
     */
    @PostMapping("/ranking")
    @SecurityRequirement(name = "bearerAuth")
    @Operation(
            summary = "Ranking de aprendizes por pesos de matérias",
            description = "Permissão exigida: não declarada no contrato (operação ausente). "
                    + "Calcula o score ponderado pelas notas das matérias e ordena de forma "
                    + "decrescente, só com os aprendizes no escopo do usuário."
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Sucesso",
                    content = @Content(
                            mediaType = "application/json",
                            array = @ArraySchema(schema = @Schema(implementation = AprendizResponseDTO.class)))),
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
    public ResponseEntity<List<AprendizResponseDTO>> buscarRanking(
            @io.swagger.v3.oas.annotations.parameters.RequestBody(
                    description = "Pesos por matéria; a chave é a matéria e o valor é o peso",
                    required = true)
            @RequestBody Map<Materia, BigDecimal> pesosVaga,
            @Parameter(hidden = true) @AuthenticationPrincipal Usuario usuario) {
        return ResponseEntity.ok(aprendizService.buscarRankingComPesos(pesosVaga, usuario));
    }

    /**
     * Calcula o ranking de aprendizes pela média global decrescente.
     *
     * <p>Rota ausente do contrato OpenAPI; o contrato prevê o ranking da turma em
     * {@code GET /turmas/{id}/ranking} (spec 004). Documentada conforme implementada.</p>
     *
     * @return {@code 200} com os aprendizes ordenados pela média global
     */
    @GetMapping("/ranking-media-global")
    @SecurityRequirement(name = "bearerAuth")
    @Operation(
            summary = "Ranking de aprendizes pela média global",
            description = "Permissão exigida: não declarada no contrato (operação ausente). "
                    + "Ordena os aprendizes no escopo do usuário pela média global decrescente."
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Sucesso",
                    content = @Content(
                            mediaType = "application/json",
                            array = @ArraySchema(schema = @Schema(implementation = AprendizResponseDTO.class)))),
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
    public ResponseEntity<List<AprendizResponseDTO>> buscarRankingPorMediaGlobal(
            @Parameter(hidden = true) @AuthenticationPrincipal Usuario usuario) {
        return ResponseEntity.ok(aprendizService.buscarRankingPorMediaGlobal(usuario));
    }
}
