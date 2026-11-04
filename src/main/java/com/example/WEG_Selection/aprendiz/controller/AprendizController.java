package com.example.WEG_Selection.aprendiz.controller;

import com.example.WEG_Selection.aprendiz.dto.AprendizRequestDTO;
import com.example.WEG_Selection.aprendiz.dto.AprendizResponseDTO;
import com.example.WEG_Selection.aprendiz.model.enums.Materia;
import com.example.WEG_Selection.aprendiz.service.AprendizService;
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
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/**
 * Endpoints de cadastro, consulta, atualização, importação e ranking de aprendizes.
 * A listagem, o detalhe e o cadastro seguem o contrato da spec 001; os endpoints de
 * ranking e de importação por planilha não constam do contrato e são documentados
 * conforme implementados.
 *
 * <p>Atende RF03-A1, RF04-A1, RF04-A2, RF07 e RF19 (specs/001-aprendizes-e-turmas)
 * e, nos rankings, RF13 (specs/004-matching).</p>
 */
@RestController
@RequestMapping("/aprendizes")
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
    @SecurityRequirement(name = "bearerAuth")
    @Operation(
            summary = "Lista aprendizes (no escopo)",
            operationId = "get_aprendizes",
            description = "Permissão exigida: APRENDIZ_VISUALIZAR. Lista aprendizes de forma "
                    + "paginada. No código atual os filtros do contrato (nome, turmaId, cursoId, "
                    + "situacao e status) ainda não são aplicados."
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
            @ParameterObject Pageable pageable) {
        return ResponseEntity.ok(aprendizService.findAll(pageable));
    }

    /**
     * Lista os aprendizes elegíveis para indicação sob um coordenador.
     *
     * <p>Rota ausente do contrato OpenAPI; documentada conforme implementada.</p>
     *
     * @param coordenadorId identificador do coordenador
     * @return {@code 200} com os aprendizes elegíveis
     */
    @GetMapping("/elegiveis/coordenador/{coordenadorId}")
    @SecurityRequirement(name = "bearerAuth")
    @Operation(
            summary = "Lista aprendizes elegíveis para indicação de um coordenador",
            description = "Permissão exigida: não declarada no contrato (operação ausente). "
                    + "Retorna aprendizes das turmas do coordenador cujo curso termina na janela "
                    + "padrão de elegibilidade."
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
    public ResponseEntity<List<AprendizResponseDTO>> buscarElegiveisParaIndicacao(
            @Parameter(description = "Id do coordenador", example = "1")
            @PathVariable Long coordenadorId) {
        return ResponseEntity.ok(aprendizService.buscarElegiveisParaIndicacao(coordenadorId));
    }

    /**
     * Detalha um aprendiz pelo identificador.
     *
     * @param id identificador do aprendiz
     * @return {@code 200} com o aprendiz
     */
    @GetMapping("/{id}")
    @SecurityRequirement(name = "bearerAuth")
    @Operation(
            summary = "Detalha aprendiz (CPF mascarado)",
            operationId = "get_aprendizes_id",
            description = "Permissão exigida: APRENDIZ_VISUALIZAR. O CPF deve ser sempre "
                    + "apresentado mascarado (RF04-A2)."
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
            @PathVariable Long id) {
        return ResponseEntity.ok(aprendizService.findById(id));
    }

    /**
     * Cadastra um aprendiz.
     *
     * @param request dados do aprendiz
     * @return {@code 201} com o aprendiz criado
     */
    @PostMapping
    @SecurityRequirement(name = "bearerAuth")
    @Operation(
            summary = "Cadastra aprendiz",
            operationId = "post_aprendizes",
            description = "Permissão exigida: APRENDIZ_EDITAR. CPF e matrícula únicos (RF03-A2); "
                    + "a turma deve existir e não estar CANCELADA/FINALIZADA (RF03-A3)."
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
            @Valid @RequestBody AprendizRequestDTO request) {
        AprendizResponseDTO response = aprendizService.create(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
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
    @SecurityRequirement(name = "bearerAuth")
    @Operation(
            summary = "Atualiza dados do aprendiz",
            operationId = "put_aprendizes_id",
            description = "Permissão exigida: APRENDIZ_EDITAR. O contrato define PATCH "
                    + "/aprendizes/{id} (operationId patch_aprendizes_id); o código implementa "
                    + "PUT com o mesmo caminho."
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
    @SecurityRequirement(name = "bearerAuth")
    @Operation(
            summary = "Importa aprendizes da planilha de uma turma",
            description = "Permissão exigida: não declarada no contrato (operação ausente). "
                    + "Lê a planilha apontada por turma.urlPlanilha, cria ou atualiza os aprendizes "
                    + "pela matrícula e recalcula a média global."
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
                    responseCode = "404",
                    description = "Turma não encontrada",
                    content = @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetail.class)))
    })
    public ResponseEntity<List<AprendizResponseDTO>> importarPlanilhaPorTurma(
            @Parameter(description = "Id da turma", example = "1")
            @PathVariable Long turmaId) throws Exception {
        return ResponseEntity.ok(aprendizService.importarPlanilhaPorTurma(turmaId));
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
                    + "decrescente."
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
            @RequestBody Map<Materia, BigDecimal> pesosVaga) {
        return ResponseEntity.ok(aprendizService.buscarRankingComPesos(pesosVaga));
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
                    + "Ordena todos os aprendizes pela média global decrescente."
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
    public ResponseEntity<List<AprendizResponseDTO>> buscarRankingPorMediaGlobal() {
        return ResponseEntity.ok(aprendizService.buscarRankingPorMediaGlobal());
    }
}
