package com.example.WEG_Selection.admin.controller;

import com.example.WEG_Selection.aprendiz.model.Aprendiz;
import com.example.WEG_Selection.aprendiz.repository.AprendizRepository;
import com.example.WEG_Selection.auth.model.RecuperacaoSenha;
import com.example.WEG_Selection.auth.repository.RecuperacaoSenhaRepository;
import com.example.WEG_Selection.auth.service.LimiteTentativasLogin;
import com.example.WEG_Selection.curso.model.Curso;
import com.example.WEG_Selection.curso.repository.CursoRepository;
import com.example.WEG_Selection.entrevista.model.Entrevista;
import com.example.WEG_Selection.entrevista.model.enums.StatusEntrevista;
import com.example.WEG_Selection.entrevista.repository.EntrevistaRepository;
import com.example.WEG_Selection.indicacao.model.Indicacao;
import com.example.WEG_Selection.indicacao.model.enums.StatusIndicacao;
import com.example.WEG_Selection.indicacao.repository.IndicacaoRepository;
import com.example.WEG_Selection.notificacao.service.RegistroFalhasEmail;
import com.example.WEG_Selection.oportunidade.model.Oportunidade;
import com.example.WEG_Selection.oportunidade.repository.OportunidadeRepository;
import com.example.WEG_Selection.turma.model.Turma;
import com.example.WEG_Selection.turma.repository.TurmaRepository;
import com.example.WEG_Selection.unidade.model.Unidade;
import com.example.WEG_Selection.unidade.repository.UnidadeRepository;
import com.example.WEG_Selection.usuario.model.Usuario;
import com.example.WEG_Selection.usuario.model.enums.Role;
import com.example.WEG_Selection.usuario.repository.UsuarioRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mail.MailSendException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.Arrays;
import java.util.List;

import static com.example.WEG_Selection.compartilhado.MassaDeDadosFicticia.*;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.everyItem;
import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasItems;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Dashboard do administrador com o H2 do perfil {@code test} e massa 100% fictícia: usuários
 * com problema, falhas de login e de e-mail e pendências do processo.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@DisplayName("Admin · dashboard de usuários com problema e pendências")
class AdminDashboardIntegrationTest {

    private static final String GERENCIAR = "USUARIO_GERENCIAR";
    private static final String EMAIL_FANTASMA = "conta-inexistente-adm@ficticio.test";

    @Autowired private MockMvc mockMvc;
    @Autowired private TransactionTemplate transacao;
    @Autowired private JdbcTemplate jdbc;
    @Autowired private UnidadeRepository unidadeRepository;
    @Autowired private CursoRepository cursoRepository;
    @Autowired private UsuarioRepository usuarioRepository;
    @Autowired private TurmaRepository turmaRepository;
    @Autowired private AprendizRepository aprendizRepository;
    @Autowired private OportunidadeRepository oportunidadeRepository;
    @Autowired private IndicacaoRepository indicacaoRepository;
    @Autowired private EntrevistaRepository entrevistaRepository;
    @Autowired private RecuperacaoSenhaRepository recuperacaoSenhaRepository;
    @Autowired private LimiteTentativasLogin limiteTentativasLogin;
    @Autowired private RegistroFalhasEmail registroFalhasEmail;

    private Usuario admin;
    private Usuario coordenador;
    private Usuario coordenadorSemTurma;
    private Usuario inativo;
    private Usuario gestorSemUnidade;
    private Turma turmaSemGestor;
    private Aprendiz aprendizSemMedia;
    private Oportunidade vagaVencida;
    private Indicacao indicacaoParada;
    private Entrevista entrevistaAtrasada;

    @BeforeEach
    void prepararMassaFicticia() {
        Unidade unidade = unidadeRepository.save(unidade());
        Curso curso = cursoRepository.save(curso());

        admin = usuarioRepository.save(usuario("adm-dash", Role.ADMINISTRADOR, null));
        coordenador = usuarioRepository.save(usuario("adm-coord", Role.COORDENADOR, unidade));
        coordenadorSemTurma = usuarioRepository.save(usuario("adm-coord-vazio", Role.COORDENADOR, unidade));
        inativo = usuario("adm-inativo", Role.COORDENADOR, unidade);
        inativo.setAtivo(false);
        inativo = usuarioRepository.save(inativo);
        gestorSemUnidade = usuarioRepository.save(usuario("adm-gestor", Role.GESTAO_CTW, null));

        turmaSemGestor = turmaRepository.save(turma("ADM-SEM-GESTOR", curso, unidade, coordenador));
        Aprendiz comMedia = aprendizRepository.save(aprendizElegivel("ADM-01", turmaSemGestor));
        Aprendiz semMedia = aprendizElegivel("ADM-02", turmaSemGestor);
        semMedia.setMediaGlobal(null);
        aprendizSemMedia = aprendizRepository.save(semMedia);

        Oportunidade vencida = oportunidadeAberta();
        vencida.setPrazoIndicacao(LocalDate.now().minusDays(2));
        vagaVencida = oportunidadeRepository.save(vencida);

        indicacaoParada = indicacaoRepository.save(indicacao(vagaVencida.getId(), comMedia, coordenador, StatusIndicacao.INDICADA));
        jdbc.update("UPDATE indicacao SET criada_em = ? WHERE id = ?", OffsetDateTime.now().minusDays(20), indicacaoParada.getId());

        Indicacao emEntrevista = indicacaoRepository.save(indicacao(vagaVencida.getId(), semMedia, coordenador, StatusIndicacao.EM_ENTREVISTA));
        entrevistaAtrasada = entrevistaRepository.save(Entrevista.builder()
                .indicacao(emEntrevista)
                .dataHora(OffsetDateTime.now().minusDays(1))
                .localEntrevista("Sala Fictícia")
                .status(StatusEntrevista.AGENDADA)
                .build());

        RecuperacaoSenha pedido = new RecuperacaoSenha();
        pedido.setUsuario(coordenador);
        pedido.setCodigoHash("hash-ficticio");
        pedido.setExpiraEm(OffsetDateTime.now().minusMinutes(5));
        recuperacaoSenhaRepository.save(pedido);

        for (int i = 0; i < 5; i++) {
            limiteTentativasLogin.registrarFalha(coordenadorSemTurma.getEmail());
        }
        limiteTentativasLogin.registrarFalha(EMAIL_FANTASMA);
        registroFalhasEmail.registrar(List.of(gestorSemUnidade.getEmail()), "Bem-vindo(a) ao WEG Selection",
                "apresentacao-weg-selection.html", new MailSendException("SMTP fictício fora do ar"));
    }

    @AfterEach
    void limparBanco() {
        limiteTentativasLogin.registrarSucesso(coordenadorSemTurma.getEmail());
        limiteTentativasLogin.registrarSucesso(EMAIL_FANTASMA);
        recuperacaoSenhaRepository.deleteAllInBatch();
        entrevistaRepository.deleteAllInBatch();
        indicacaoRepository.deleteAllInBatch();
        transacao.executeWithoutResult(s -> oportunidadeRepository.deleteAll());
        transacao.executeWithoutResult(s -> aprendizRepository.deleteAll());
        turmaRepository.deleteAllInBatch();
        usuarioRepository.deleteAllInBatch();
        cursoRepository.deleteAllInBatch();
        unidadeRepository.deleteAllInBatch();
    }

    private RequestPostProcessor como(Usuario usuario, String... permissoes) {
        return authentication(new UsernamePasswordAuthenticationToken(usuario, null,
                Arrays.stream(permissoes).map(SimpleGrantedAuthority::new).toList()));
    }

    private static String problemasDe(Usuario usuario) {
        return "$[?(@.id == " + usuario.getId() + ")].problemas[*].tipo";
    }

    @Test
    @DisplayName("CT-ADM-10 · usuários com problema: bloqueio, sem turma, inativo, sem unidade, e-mail e recuperação")
    void usuariosComProblema() throws Exception {
        mockMvc.perform(get("/api/v1/admin/dashboard/usuarios-com-problema").with(como(admin, GERENCIAR)))
                .andExpect(status().isOk())
                .andExpect(jsonPath(problemasDe(coordenadorSemTurma), hasItems("COORDENADOR_SEM_TURMA", "BLOQUEADO_LOGIN")))
                .andExpect(jsonPath(problemasDe(inativo), hasItem("INATIVO")))
                .andExpect(jsonPath(problemasDe(gestorSemUnidade), hasItems("SEM_UNIDADE", "FALHA_EMAIL")))
                .andExpect(jsonPath(problemasDe(coordenador), contains("RECUPERACAO_SENHA_EXPIRADA")))
                .andExpect(jsonPath("$[*].id", not(hasItem(admin.getId().intValue()))));
    }

    @Test
    @DisplayName("CT-ADM-11 · falhas de login: e-mail sem conta vem sem usuário; o bloqueado vem marcado")
    void falhasDeLogin() throws Exception {
        mockMvc.perform(get("/api/v1/admin/dashboard/falhas-login").with(como(admin, GERENCIAR)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.email == '" + EMAIL_FANTASMA + "')].usuarioId", contains((Object) null)))
                .andExpect(jsonPath("$[?(@.email == '" + coordenadorSemTurma.getEmail() + "')].bloqueado", contains(true)))
                .andExpect(jsonPath("$[?(@.email == '" + coordenadorSemTurma.getEmail() + "')].nome",
                        contains(coordenadorSemTurma.getNome())));
    }

    @Test
    @DisplayName("CT-ADM-12 · falhas de e-mail trazem o usuário do sistema entre os destinatários")
    void falhasDeEmail() throws Exception {
        mockMvc.perform(get("/api/v1/admin/dashboard/falhas-email").with(como(admin, GERENCIAR)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].template").value("apresentacao-weg-selection.html"))
                .andExpect(jsonPath("$[0].erro").value("MailSendException: SMTP fictício fora do ar"))
                .andExpect(jsonPath("$[0].usuariosIds", contains(gestorSemUnidade.getId().intValue())));
    }

    @Test
    @DisplayName("CT-ADM-13 · pendências: prazo vencido, entrevista atrasada, indicação parada, turma sem gestor, aprendiz sem média")
    void pendenciasDoProcesso() throws Exception {
        mockMvc.perform(get("/api/v1/admin/dashboard/pendencias").with(como(admin, GERENCIAR)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.tipo == 'OPORTUNIDADE_PRAZO_VENCIDO')].entidadeId", contains(vagaVencida.getId().intValue())))
                .andExpect(jsonPath("$[?(@.tipo == 'ENTREVISTA_ATRASADA')].entidadeId", contains(entrevistaAtrasada.getId().intValue())))
                .andExpect(jsonPath("$[?(@.tipo == 'INDICACAO_PARADA')].entidadeId", contains(indicacaoParada.getId().intValue())))
                .andExpect(jsonPath("$[?(@.tipo == 'TURMA_SEM_RESPONSAVEL')].titulo", contains("ADM-SEM-GESTOR")))
                .andExpect(jsonPath("$[?(@.tipo == 'APRENDIZ_SEM_MEDIA')].entidadeId", contains(aprendizSemMedia.getId().intValue())));
    }

    @Test
    @DisplayName("CT-ADM-14 · resumo: usuários por perfil, falhas, recuperação e pendências por tipo")
    void resumo() throws Exception {
        mockMvc.perform(get("/api/v1/admin/dashboard/resumo").with(como(admin, GERENCIAR)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.monitoradoDesde").exists())
                .andExpect(jsonPath("$.usuarios.total").value(5))
                .andExpect(jsonPath("$.usuarios.inativos").value(1))
                .andExpect(jsonPath("$.usuarios.porPerfil.COORDENADOR").value(3))
                .andExpect(jsonPath("$.login.emailsComFalha", greaterThanOrEqualTo(2)))
                .andExpect(jsonPath("$.login.bloqueados", greaterThanOrEqualTo(1)))
                .andExpect(jsonPath("$.emails.falhas", greaterThanOrEqualTo(1)))
                .andExpect(jsonPath("$.recuperacaoSenha.expiradosSemUso").value(1))
                .andExpect(jsonPath("$.usuariosComProblema").value(4))
                .andExpect(jsonPath("$.pendenciasPorTipo.*", everyItem(greaterThanOrEqualTo(1))));
    }

    @Test
    @DisplayName("CT-ADM-15 · sem USUARIO_GERENCIAR (ex.: coordenador) → 403 em todas as rotas")
    void semPermissaoRetorna403() throws Exception {
        for (String rota : List.of("resumo", "usuarios-com-problema", "falhas-login", "falhas-email", "pendencias")) {
            mockMvc.perform(get("/api/v1/admin/dashboard/" + rota).with(como(coordenador, "INDICADORES_VISUALIZAR")))
                    .andExpect(status().isForbidden());
        }
    }
}
