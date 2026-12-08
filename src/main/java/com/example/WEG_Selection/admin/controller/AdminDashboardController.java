package com.example.WEG_Selection.admin.controller;

import com.example.WEG_Selection.admin.dto.AdminResumoDTO;
import com.example.WEG_Selection.admin.dto.DesempenhoDTO;
import com.example.WEG_Selection.admin.dto.FalhaEmailDTO;
import com.example.WEG_Selection.admin.dto.FalhaLoginDTO;
import com.example.WEG_Selection.admin.dto.PendenciaDTO;
import com.example.WEG_Selection.admin.dto.UsuarioProblemaDTO;
import com.example.WEG_Selection.admin.service.AdminDashboardService;
import com.example.WEG_Selection.admin.service.AdminDesempenhoService;
import io.swagger.v3.oas.annotations.Operation;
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
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Dashboard do administrador ({@code /api/v1/admin/dashboard/**}): usuários com problema,
 * falhas de login e de e-mail, pendências do processo seletivo e desempenho da API.
 *
 * <p>Somente leitura. Exige {@code USUARIO_GERENCIAR}, que pela matriz da spec 000 só o
 * administrador tem.</p>
 */
@RestController
@RequestMapping("/api/v1/admin/dashboard")
@RequiredArgsConstructor
@PreAuthorize("hasAuthority('USUARIO_GERENCIAR')")
@SecurityRequirement(name = "bearerAuth")
@Tag(name = "Administração")
public class AdminDashboardController {

    private final AdminDashboardService service;
    private final AdminDesempenhoService desempenhoService;

    /**
     * Cards do dashboard.
     *
     * @return {@code 200} com o resumo
     */
    @GetMapping("/resumo")
    @Operation(
            summary = "Resumo do dashboard do administrador",
            operationId = "get_admin_dashboard_resumo",
            description = "Permissão exigida: USUARIO_GERENCIAR. Totais de usuários (ativos, inativos, "
                    + "por perfil), falhas de login (e-mails com falha e bloqueados), falhas de envio de "
                    + "e-mail (total e últimas 24 h), pedidos de recuperação de senha (pendentes e vencidos "
                    + "sem uso), quantidade de usuários com problema e pendências do processo por tipo. "
                    + "Falhas de login e de e-mail contam desde monitoradoDesde (ficam em memória)."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Sucesso",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = AdminResumoDTO.class))),
            @ApiResponse(responseCode = "401", description = "Não autenticado",
                    content = @Content(mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "403", description = "Sem permissão",
                    content = @Content(mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetail.class)))
    })
    public ResponseEntity<AdminResumoDTO> resumo() {
        return ResponseEntity.ok(service.resumo());
    }

    /**
     * Usuários com problema.
     *
     * @return {@code 200} com a lista
     */
    @GetMapping("/usuarios-com-problema")
    @Operation(
            summary = "Usuários com problema",
            operationId = "get_admin_dashboard_usuarios_com_problema",
            description = "Permissão exigida: USUARIO_GERENCIAR. Usuários com pelo menos um problema, "
                    + "com a lista de problemas: INATIVO, SEM_UNIDADE, COORDENADOR_SEM_TURMA, "
                    + "FALHAS_LOGIN, BLOQUEADO_LOGIN, FALHA_EMAIL, RECUPERACAO_SENHA_PENDENTE e "
                    + "RECUPERACAO_SENHA_EXPIRADA. Mais problemas primeiro."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Sucesso",
                    content = @Content(mediaType = "application/json",
                            array = @ArraySchema(schema = @Schema(implementation = UsuarioProblemaDTO.class)))),
            @ApiResponse(responseCode = "401", description = "Não autenticado",
                    content = @Content(mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "403", description = "Sem permissão",
                    content = @Content(mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetail.class)))
    })
    public ResponseEntity<List<UsuarioProblemaDTO>> usuariosComProblema() {
        return ResponseEntity.ok(service.usuariosComProblema());
    }

    /**
     * Falhas de login.
     *
     * @return {@code 200} com a lista
     */
    @GetMapping("/falhas-login")
    @Operation(
            summary = "Falhas de login",
            operationId = "get_admin_dashboard_falhas_login",
            description = "Permissão exigida: USUARIO_GERENCIAR. E-mails com senha errada na janela "
                    + "atual (15 min), com o usuário dono do e-mail quando existir; e-mail sem usuário "
                    + "indica tentativa em conta que não existe. bloqueado = login barrado com 429 (NC-19)."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Sucesso",
                    content = @Content(mediaType = "application/json",
                            array = @ArraySchema(schema = @Schema(implementation = FalhaLoginDTO.class)))),
            @ApiResponse(responseCode = "401", description = "Não autenticado",
                    content = @Content(mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "403", description = "Sem permissão",
                    content = @Content(mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetail.class)))
    })
    public ResponseEntity<List<FalhaLoginDTO>> falhasLogin() {
        return ResponseEntity.ok(service.falhasLogin());
    }

    /**
     * Falhas de envio de e-mail.
     *
     * @return {@code 200} com a lista
     */
    @GetMapping("/falhas-email")
    @Operation(
            summary = "Falhas de envio de e-mail",
            operationId = "get_admin_dashboard_falhas_email",
            description = "Permissão exigida: USUARIO_GERENCIAR. Últimas falhas de envio (até 200), mais "
                    + "recentes primeiro: destinatários, assunto, template, erro resumido e os usuários do "
                    + "sistema entre os destinatários."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Sucesso",
                    content = @Content(mediaType = "application/json",
                            array = @ArraySchema(schema = @Schema(implementation = FalhaEmailDTO.class)))),
            @ApiResponse(responseCode = "401", description = "Não autenticado",
                    content = @Content(mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "403", description = "Sem permissão",
                    content = @Content(mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetail.class)))
    })
    public ResponseEntity<List<FalhaEmailDTO>> falhasEmail() {
        return ResponseEntity.ok(service.falhasEmail());
    }

    /**
     * Pendências do processo seletivo.
     *
     * @return {@code 200} com a lista
     */
    @GetMapping("/pendencias")
    @Operation(
            summary = "Pendências do processo seletivo",
            operationId = "get_admin_dashboard_pendencias",
            description = "Permissão exigida: USUARIO_GERENCIAR. Itens parados ou incompletos: "
                    + "OPORTUNIDADE_PRAZO_VENCIDO (aberta com prazo vencido), ENTREVISTA_ATRASADA (já "
                    + "passou e segue AGENDADA), INDICACAO_PARADA (INDICADA sem entrevista há mais de 15 "
                    + "dias), TURMA_SEM_RESPONSAVEL (em andamento sem coordenador ou gestor) e "
                    + "APRENDIZ_SEM_MEDIA (ativo sem média global). Cada item traz o id para o front abrir."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Sucesso",
                    content = @Content(mediaType = "application/json",
                            array = @ArraySchema(schema = @Schema(implementation = PendenciaDTO.class)))),
            @ApiResponse(responseCode = "401", description = "Não autenticado",
                    content = @Content(mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "403", description = "Sem permissão",
                    content = @Content(mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetail.class)))
    })
    public ResponseEntity<List<PendenciaDTO>> pendencias() {
        return ResponseEntity.ok(service.pendencias());
    }

    /**
     * Desempenho e saúde da API.
     *
     * @return {@code 200} com o desempenho desde a subida da API
     */
    @GetMapping("/desempenho")
    @Operation(
            summary = "Desempenho da API",
            operationId = "get_admin_dashboard_desempenho",
            description = "Permissão exigida: USUARIO_GERENCIAR. Requisições, erros 4xx e 5xx, tempo médio "
                    + "e percentil 95, logins (aceitos, recusados e bloqueados), linha do tempo dos últimos "
                    + "60 minutos, as 5 rotas mais lentas e as 5 com mais erros, situação do banco e "
                    + "memória da JVM. Contadores em memória desde monitoradoDesde (RF24-A1 a RF24-A4)."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Sucesso",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = DesempenhoDTO.class))),
            @ApiResponse(responseCode = "401", description = "Não autenticado",
                    content = @Content(mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "403", description = "Sem permissão",
                    content = @Content(mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetail.class)))
    })
    public ResponseEntity<DesempenhoDTO> desempenho() {
        return ResponseEntity.ok(desempenhoService.desempenho());
    }
}
