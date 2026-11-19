package com.example.WEG_Selection.compartilhado.security;

import com.example.WEG_Selection.compartilhado.NaoConformidade;
import com.example.WEG_Selection.unidade.model.Unidade;
import com.example.WEG_Selection.unidade.repository.UnidadeRepository;
import com.example.WEG_Selection.usuario.model.Usuario;
import com.example.WEG_Selection.usuario.model.enums.Role;
import com.example.WEG_Selection.usuario.repository.UsuarioRepository;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

import java.util.stream.Stream;

import static com.example.WEG_Selection.compartilhado.MassaDeDadosFicticia.unidade;
import static com.example.WEG_Selection.compartilhado.MassaDeDadosFicticia.usuario;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Controle de acesso de ponta a ponta ({@code @SpringBootTest} + {@code MockMvc}, perfil
 * {@code test}, H2): autenticação JWT real, autorização por permissão em TODOS os
 * controllers e política de CORS (OWASP API2, API5 e API8).
 *
 * <p>Cada teste roda numa transação desfeita ao final ({@code @Transactional}), então nada
 * do que as requisições gravam no H2 vaza para outro teste.</p>
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
@DisplayName("Controle de acesso · autenticação, autorização e CORS")
class ControleDeAcessoIntegrationTest {

    /** Usuário com uma única permissão de leitura: não deve conseguir escrever em nada. */
    private static final String SOMENTE_LEITURA = "APRENDIZ_VISUALIZAR";
    private static final String SENHA_FICTICIA = "senha-ficticia-de-teste";

    private static final String APRENDIZ = "{\"nomeCompleto\": \"Aprendiz Fictício\", \"matricula\": \"FIC-SEG-1\", \"turmaId\": 1}";
    private static final String USUARIO = "{\"nome\": \"Invasor Fictício\", \"email\": \"invasor@ficticio.test\", "
            + "\"senha\": \"senha-ficticia\", \"matricula\": \"FIC-INV\", \"telefone\": \"47 90000-0000\", \"role\": \"ADMINISTRADOR\"}";
    private static final String OPORTUNIDADE = "{\"titulo\": \"Vaga Fictícia\", \"quantidadeVagas\": 1, \"turno\": \"PRIMEIRO_TURNO\", "
            + "\"statusOportunidade\": \"ABERTA\"}";
    private static final String ENTREVISTA = "{\"indicacaoId\": 1, \"localEntrevista\": \"Sala Fictícia\"}";
    private static final String TURMA = "{\"codigo\": \"FIC-SEG-T1\", \"ano\": 2026, \"cursoId\": 1, \"unidadeId\": 1}";

    @Autowired private MockMvc mockMvc;
    @Autowired private UsuarioRepository usuarioRepository;
    @Autowired private UnidadeRepository unidadeRepository;
    @Autowired private PasswordEncoder passwordEncoder;

    private static MockHttpServletRequestBuilder requisicao(HttpMethod metodo, String url, String corpo) {
        MockHttpServletRequestBuilder builder = request(metodo, url);
        return corpo == null ? builder : builder.contentType(MediaType.APPLICATION_JSON).content(corpo);
    }

    // ------------------------------------------------------------------ 401

    static Stream<Arguments> todasAsRotasDaApi() {
        return Stream.of(
                Arguments.of(HttpMethod.GET, "/api/v1/auth/me"),
                Arguments.of(HttpMethod.GET, "/api/v1/aprendizes"),
                Arguments.of(HttpMethod.GET, "/api/v1/aprendizes/1"),
                Arguments.of(HttpMethod.POST, "/api/v1/aprendizes"),
                Arguments.of(HttpMethod.PUT, "/api/v1/aprendizes/1"),
                Arguments.of(HttpMethod.POST, "/api/v1/aprendizes/importar/turma/1"),
                Arguments.of(HttpMethod.POST, "/api/v1/aprendizes/ranking"),
                Arguments.of(HttpMethod.GET, "/api/v1/aprendizes/ranking-media-global"),
                Arguments.of(HttpMethod.GET, "/api/v1/aprendizes/1/conversas"),
                Arguments.of(HttpMethod.POST, "/api/v1/aprendizes/1/conversas"),
                Arguments.of(HttpMethod.GET, "/api/v1/competencias"),
                Arguments.of(HttpMethod.GET, "/api/v1/indicacoes/aprendizes-elegiveis"),
                Arguments.of(HttpMethod.POST, "/api/v1/indicacoes"),
                Arguments.of(HttpMethod.POST, "/api/v1/indicacoes/lote"),
                Arguments.of(HttpMethod.GET, "/api/v1/indicacoes/oportunidade/1"),
                Arguments.of(HttpMethod.POST, "/api/v1/indicacoes/1/alocacao"),
                Arguments.of(HttpMethod.GET, "/api/v1/indicacoes/dashboard"),
                Arguments.of(HttpMethod.GET, "/api/v1/oportunidades/1/candidatos"),
                Arguments.of(HttpMethod.GET, "/api/v1/turmas/1/ranking"),
                Arguments.of(HttpMethod.GET, "/api/v1/aprendizes/1/ranking"),
                Arguments.of(HttpMethod.GET, "/api/v1/perfis-pesos"),
                Arguments.of(HttpMethod.PATCH, "/api/v1/alocacoes/1"),
                Arguments.of(HttpMethod.GET, "/api/v1/cursos"),
                Arguments.of(HttpMethod.POST, "/api/v1/cursos"),
                Arguments.of(HttpMethod.PUT, "/api/v1/cursos/1"),
                Arguments.of(HttpMethod.GET, "/api/v1/disciplinas"),
                Arguments.of(HttpMethod.POST, "/api/v1/disciplinas"),
                Arguments.of(HttpMethod.GET, "/api/v1/entrevistas"),
                Arguments.of(HttpMethod.POST, "/api/v1/entrevistas"),
                Arguments.of(HttpMethod.POST, "/api/v1/entrevistas/1/resultado"),
                Arguments.of(HttpMethod.GET, "/api/v1/areas-interesse"),
                Arguments.of(HttpMethod.POST, "/api/v1/areas-interesse"),
                Arguments.of(HttpMethod.DELETE, "/api/v1/areas-interesse/1"),
                Arguments.of(HttpMethod.GET, "/api/v1/oportunidades"),
                Arguments.of(HttpMethod.POST, "/api/v1/oportunidades"),
                Arguments.of(HttpMethod.PUT, "/api/v1/oportunidades/1"),
                Arguments.of(HttpMethod.GET, "/api/v1/turmas"),
                Arguments.of(HttpMethod.POST, "/api/v1/turmas"),
                Arguments.of(HttpMethod.PATCH, "/api/v1/turmas/1"),
                Arguments.of(HttpMethod.GET, "/api/v1/turmas/1/aprendizes"),
                Arguments.of(HttpMethod.GET, "/api/v1/turnos"),
                Arguments.of(HttpMethod.GET, "/api/v1/unidades"),
                Arguments.of(HttpMethod.GET, "/api/v1/usuarios"),
                Arguments.of(HttpMethod.POST, "/api/v1/usuarios"),
                Arguments.of(HttpMethod.PATCH, "/api/v1/usuarios/1"),
                Arguments.of(HttpMethod.DELETE, "/api/v1/usuarios/1"),
                Arguments.of(HttpMethod.POST, "/api/v1/usuarios/1/foto"));
    }

    @ParameterizedTest(name = "CT-SEG-01 · {0} {1} sem token → 401 problem+json")
    @MethodSource("todasAsRotasDaApi")
    void deveExigirAutenticacaoEmTodasAsRotas(HttpMethod metodo, String url) throws Exception {
        mockMvc.perform(request(metodo, url))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(401));
    }

    // ------------------------------------------------------------------ 403 (protegidas)

    static Stream<Arguments> rotasProtegidasPorPermissao() {
        return Stream.of(
                Arguments.of(HttpMethod.POST, "/api/v1/aprendizes", APRENDIZ, "APRENDIZ_EDITAR"),
                Arguments.of(HttpMethod.PUT, "/api/v1/aprendizes/1", APRENDIZ, "APRENDIZ_EDITAR"),
                Arguments.of(HttpMethod.GET, "/api/v1/aprendizes/1/conversas", null, "CONVERSA_VISUALIZAR"),
                Arguments.of(HttpMethod.POST, "/api/v1/aprendizes/1/conversas", "{\"conteudo\": \"Conversa fictícia\"}", "CONVERSA_CRIAR"),
                Arguments.of(HttpMethod.GET, "/api/v1/indicacoes/aprendizes-elegiveis", null, "INDICACAO_CRIAR"),
                Arguments.of(HttpMethod.POST, "/api/v1/indicacoes", "{\"oportunidadeId\": 1, \"aprendizId\": 1}", "INDICACAO_CRIAR"),
                Arguments.of(HttpMethod.POST, "/api/v1/indicacoes/lote", "{\"oportunidadeId\": 1, \"aprendizesIds\": [1]}", "INDICACAO_CRIAR"),
                Arguments.of(HttpMethod.GET, "/api/v1/indicacoes/oportunidade/1", null, "INDICACAO_VISUALIZAR"),
                Arguments.of(HttpMethod.POST, "/api/v1/indicacoes/1/alocacao",
                        "{\"areaDestino\": \"Manutenção\", \"dataAlocacao\": \"2027-01-10\"}", "ALOCACAO_CRIAR"),
                Arguments.of(HttpMethod.GET, "/api/v1/indicacoes/dashboard", null, "INDICACAO_VISUALIZAR"),
                Arguments.of(HttpMethod.PATCH, "/api/v1/alocacoes/1", "{\"status\": \"ENCERRADA\"}", "ALOCACAO_CRIAR"),
                Arguments.of(HttpMethod.POST, "/api/v1/turmas", TURMA, "TURMA_EDITAR"),
                Arguments.of(HttpMethod.PATCH, "/api/v1/turmas/1", "{}", "TURMA_EDITAR"));
    }

    @ParameterizedTest(name = "CT-SEG-02 · {0} {1} sem {3} → 403 problem+json")
    @MethodSource("rotasProtegidasPorPermissao")
    @WithMockUser(authorities = SOMENTE_LEITURA)
    void deveNegarRotaProtegidaQuandoFaltarPermissao(HttpMethod metodo, String url, String corpo, String permissao)
            throws Exception {
        mockMvc.perform(requisicao(metodo, url, corpo))
                .andExpect(status().isForbidden())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.title").value("Acesso negado"));
    }

    // ------------------------------------------------------------------ 403 (sem proteção: NC-03)

    static Stream<Arguments> rotasQueDeveriamExigirPermissao() {
        return Stream.of(
                Arguments.of(HttpMethod.GET, "/api/v1/usuarios", null, "USUARIO_GERENCIAR"),
                Arguments.of(HttpMethod.POST, "/api/v1/usuarios", USUARIO, "USUARIO_GERENCIAR"),
                Arguments.of(HttpMethod.PATCH, "/api/v1/usuarios/1", "{\"role\": \"ADMINISTRADOR\"}", "USUARIO_GERENCIAR"),
                Arguments.of(HttpMethod.DELETE, "/api/v1/usuarios/1", null, "USUARIO_GERENCIAR"),
                Arguments.of(HttpMethod.POST, "/api/v1/oportunidades", OPORTUNIDADE, "OPORTUNIDADE_CRIAR"),
                Arguments.of(HttpMethod.PUT, "/api/v1/oportunidades/1", OPORTUNIDADE, "OPORTUNIDADE_EDITAR"),
                Arguments.of(HttpMethod.POST, "/api/v1/entrevistas", ENTREVISTA, "ENTREVISTA_CRIAR"),
                Arguments.of(HttpMethod.PUT, "/api/v1/entrevistas/1", ENTREVISTA, "ENTREVISTA_EDITAR"),
                Arguments.of(HttpMethod.POST, "/api/v1/entrevistas/1/resultado", "{\"resultado\": \"APROVADO\"}", "RESULTADO_REGISTRAR"),
                Arguments.of(HttpMethod.GET, "/api/v1/aprendizes/1/conversas/1/conversas/1", null, "CONVERSA_VISUALIZAR"));
    }

    @ParameterizedTest(name = "CT-SEG-03 · [NC-03] {0} {1} sem {3} → 403")
    @MethodSource("rotasQueDeveriamExigirPermissao")
    @WithMockUser(authorities = SOMENTE_LEITURA)
    void deveNegarRotaSemPermissaoDeclaradaQuandoFaltarPermissao(HttpMethod metodo, String url, String corpo,
                                                                  String permissao) throws Exception {
        mockMvc.perform(requisicao(metodo, url, corpo))
                .andExpect(status().isForbidden());
    }

    // ------------------------------------------------------------------ autenticação JWT real

    @BeforeEach
    void prepararUsuariosFicticios() {
        Unidade unidade = unidadeRepository.save(unidade());
        Usuario ativo = usuario("login-ativo", Role.COORDENADOR, unidade);
        ativo.setSenhaHash(passwordEncoder.encode(SENHA_FICTICIA));
        usuarioRepository.save(ativo);

        Usuario inativo = usuario("login-inativo", Role.COORDENADOR, unidade);
        inativo.setSenhaHash(passwordEncoder.encode(SENHA_FICTICIA));
        inativo.setAtivo(false);
        usuarioRepository.save(inativo);
    }

    private static String login(String email, String senha) {
        return "{\"email\": \"" + email + "\", \"senha\": \"" + senha + "\"}";
    }

    private String obterToken() throws Exception {
        String resposta = mockMvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(login("login-ativo@ficticio.test", SENHA_FICTICIA)))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(resposta, "$.token");
    }

    @Test
    @DisplayName("CT-SEG-04 · POST /api/v1/auth/login válido → 200 com token Bearer e sem senha (RF01-A1/A5)")
    void deveEmitirTokenQuandoCredenciaisForemValidas() throws Exception {
        mockMvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(login("login-ativo@ficticio.test", SENHA_FICTICIA)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.usuario.perfil").value("COORDENADOR"))
                .andExpect(jsonPath("$.usuario.permissoes").isArray())
                .andExpect(content().string(org.hamcrest.Matchers.not(containsString(SENHA_FICTICIA))));
    }

    @Test
    @DisplayName("CT-SEG-05 · login com senha errada e com e-mail inexistente → 401 com a MESMA mensagem (RF01-A2)")
    void deveResponderMensagemIgualParaSenhaErradaEEmailInexistente() throws Exception {
        String senhaErrada = mockMvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(login("login-ativo@ficticio.test", "senha-errada")))
                .andExpect(status().isUnauthorized())
                .andReturn().getResponse().getContentAsString();

        mockMvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(login("nao-existe@ficticio.test", "senha-errada")))
                .andExpect(status().isUnauthorized())
                .andExpect(content().json(senhaErrada));
    }

    @Test
    @DisplayName("CT-SEG-06 · login de usuário inativo → 401 (RF01-A2, RF02-A3)")
    void deveNegarLoginDeUsuarioInativo() throws Exception {
        mockMvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(login("login-inativo@ficticio.test", SENHA_FICTICIA)))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));
    }

    @Test
    @DisplayName("CT-SEG-07 · login sem e-mail e senha → 400 problem+json")
    void deveRetornar400QuandoLoginVierSemCampos() throws Exception {
        mockMvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));
    }

    @Test
    @DisplayName("CT-SEG-08 · GET /api/v1/auth/me com o token emitido → 200 com perfil e permissões (RF01-A3)")
    void deveDevolverUsuarioLogadoQuandoTokenForValido() throws Exception {
        String token = obterToken();

        mockMvc.perform(get("/api/v1/auth/me").header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.perfil").value("COORDENADOR"))
                .andExpect(jsonPath("$.permissoes").isArray());
    }

    @Test
    @DisplayName("CT-SEG-09 · GET /api/v1/auth/me com token adulterado → 401 problem+json")
    void deveRetornar401QuandoTokenForAdulterado() throws Exception {
        String token = obterToken();
        String adulterado = token.substring(0, token.length() - 2) + (token.endsWith("A") ? "BB" : "AA");

        mockMvc.perform(get("/api/v1/auth/me").header(HttpHeaders.AUTHORIZATION, "Bearer " + adulterado))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));
    }

    // ------------------------------------------------------------------ CORS (NC-14)

    @Test
    @NaoConformidade("NC-14")
    @DisplayName("CT-SEG-10 · [NC-14] preflight de origem desconhecida não recebe Access-Control-Allow-Origin")
    void naoDeveLiberarCorsParaOrigemDesconhecida() throws Exception {
        mockMvc.perform(options("/api/v1/indicacoes")
                        .header(HttpHeaders.ORIGIN, "https://site-malicioso.test")
                        .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "POST"))
                .andExpect(header().doesNotExist(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN));
    }

    @Test
    @NaoConformidade("NC-14")
    @DisplayName("CT-SEG-11 · [NC-14] preflight de PATCH do front-end é aceito (rotas PATCH existem na API)")
    void deveLiberarPatchNoPreflightDoFrontEnd() throws Exception {
        mockMvc.perform(options("/api/v1/alocacoes/1")
                        .header(HttpHeaders.ORIGIN, "http://localhost:3000")
                        .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "PATCH"))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_METHODS, containsString("PATCH")));
    }
}
