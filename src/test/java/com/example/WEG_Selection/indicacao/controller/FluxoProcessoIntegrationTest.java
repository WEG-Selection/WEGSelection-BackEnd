package com.example.WEG_Selection.indicacao.controller;

import com.example.WEG_Selection.alocacao.repository.AlocacaoRepository;
import com.example.WEG_Selection.aprendiz.model.Aprendiz;
import com.example.WEG_Selection.aprendiz.repository.AprendizRepository;
import com.example.WEG_Selection.curso.model.Curso;
import com.example.WEG_Selection.curso.repository.CursoRepository;
import com.example.WEG_Selection.entrevista.repository.EntrevistaRepository;
import com.example.WEG_Selection.entrevista.repository.ResultadoEntrevistaRepository;
import com.example.WEG_Selection.indicacao.model.Indicacao;
import com.example.WEG_Selection.indicacao.model.enums.StatusIndicacao;
import com.example.WEG_Selection.indicacao.repository.IndicacaoRepository;
import com.example.WEG_Selection.oportunidade.model.Oportunidade;
import com.example.WEG_Selection.oportunidade.model.enums.StatusOportunidade;
import com.example.WEG_Selection.oportunidade.repository.OportunidadeRepository;
import com.example.WEG_Selection.turma.model.Turma;
import com.example.WEG_Selection.turma.repository.TurmaRepository;
import com.example.WEG_Selection.unidade.model.Unidade;
import com.example.WEG_Selection.unidade.repository.UnidadeRepository;
import com.example.WEG_Selection.usuario.model.Usuario;
import com.example.WEG_Selection.usuario.model.enums.Role;
import com.example.WEG_Selection.usuario.repository.UsuarioRepository;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.Arrays;

import static com.example.WEG_Selection.compartilhado.MassaDeDadosFicticia.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Fluxo do processo seletivo pelo contrato (specs 003, 005 e 006), com o H2 do perfil
 * {@code test} e massa 100% fictícia: status da oportunidade, acompanhamento e cancelamento
 * de indicações, aprovados e indicadores.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@DisplayName("Fluxo do processo · status, indicações, aprovados e indicadores")
class FluxoProcessoIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private TransactionTemplate transacao;
    @Autowired private UnidadeRepository unidadeRepository;
    @Autowired private CursoRepository cursoRepository;
    @Autowired private UsuarioRepository usuarioRepository;
    @Autowired private TurmaRepository turmaRepository;
    @Autowired private AprendizRepository aprendizRepository;
    @Autowired private OportunidadeRepository oportunidadeRepository;
    @Autowired private IndicacaoRepository indicacaoRepository;
    @Autowired private AlocacaoRepository alocacaoRepository;
    @Autowired private EntrevistaRepository entrevistaRepository;
    @Autowired private ResultadoEntrevistaRepository resultadoEntrevistaRepository;

    private Usuario coordenador;
    private Usuario coordenadorOutroCurso;
    private Usuario gestao;
    private Usuario autor;
    private Turma turma;
    private Turma turmaVazia;
    private Aprendiz ana;
    private Aprendiz bruno;
    private Aprendiz caio;
    private Oportunidade vaga;

    @BeforeEach
    void prepararMassaFicticia() {
        Unidade unidade = unidadeRepository.save(unidade());
        Curso mecatronica = cursoRepository.save(curso());
        Curso eletrotecnica = cursoRepository.save(Curso.builder()
                .nome("Técnico Fictício em Eletrotécnica").cargaHorariaHoras(1600).ativo(true).build());

        coordenador = usuarioRepository.save(usuario("coord-flx", Role.COORDENADOR, unidade));
        coordenadorOutroCurso = usuarioRepository.save(usuario("coord-flx-ele", Role.COORDENADOR, unidade));
        gestao = usuarioRepository.save(usuario("gestao-flx", Role.GESTAO_CTW, unidade));
        autor = usuarioRepository.save(usuario("autor-flx", Role.AUTOR_PROCESSO, unidade));

        turma = turmaRepository.save(turma("FLX-MEC", mecatronica, unidade, coordenador));
        turmaVazia = turmaRepository.save(turma("FLX-VAZIA", mecatronica, unidade, coordenador));
        Turma turmaEletro = turmaRepository.save(turma("FLX-ELE", eletrotecnica, unidade, coordenadorOutroCurso));

        ana = aprendizRepository.save(comCpf(nomeado(aprendizElegivel("FLX-01", turma), "Ana Fictícia")));
        bruno = aprendizRepository.save(nomeado(aprendizElegivel("FLX-02", turma), "Bruno Fictício"));
        caio = aprendizRepository.save(nomeado(aprendizElegivel("FLX-03", turmaEletro), "Caio Fictício"));

        Oportunidade nova = oportunidadeAberta();
        nova.setCriadoPor(autor);
        vaga = oportunidadeRepository.save(nova);
    }

    @AfterEach
    void limparBanco() {
        resultadoEntrevistaRepository.deleteAllInBatch();
        entrevistaRepository.deleteAllInBatch();
        alocacaoRepository.deleteAllInBatch();
        indicacaoRepository.deleteAllInBatch();
        transacao.executeWithoutResult(s -> oportunidadeRepository.deleteAll());
        transacao.executeWithoutResult(s -> aprendizRepository.deleteAll());
        turmaRepository.deleteAllInBatch();
        usuarioRepository.deleteAllInBatch();
        cursoRepository.deleteAllInBatch();
        unidadeRepository.deleteAllInBatch();
    }

    private static Aprendiz nomeado(Aprendiz aprendiz, String nome) {
        aprendiz.setNomeCompleto(nome);
        return aprendiz;
    }

    private static Aprendiz comCpf(Aprendiz aprendiz) {
        aprendiz.setCpf("52998224725");
        return aprendiz;
    }

    private Indicacao indicar(Aprendiz aprendiz, StatusIndicacao status) {
        return indicacaoRepository.save(indicacao(vaga.getId(), aprendiz, coordenador, status));
    }

    private RequestPostProcessor como(Usuario usuario, String... permissoes) {
        return authentication(new UsernamePasswordAuthenticationToken(usuario, null,
                Arrays.stream(permissoes).map(SimpleGrantedAuthority::new).toList()));
    }

    private static String json(String campo, String valor) {
        return "{\"" + campo + "\": \"" + valor + "\"}";
    }

    // ------------------------------------------------------------ RF11 · status da oportunidade

    @Test
    @DisplayName("CT-FLX-01 · ABERTA → CANCELADA → 200; depois, estado final não muda (422) (RF11-A1)")
    void oportunidadeCanceladaEFinal() throws Exception {
        mockMvc.perform(patch("/api/v1/oportunidades/{id}/status", vaga.getId())
                        .with(como(autor, "OPORTUNIDADE_ALTERAR_STATUS"))
                        .contentType(MediaType.APPLICATION_JSON).content(json("status", "CANCELADA")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.statusOportunidade").value("CANCELADA"));

        mockMvc.perform(patch("/api/v1/oportunidades/{id}/status", vaga.getId())
                        .with(como(autor, "OPORTUNIDADE_ALTERAR_STATUS"))
                        .contentType(MediaType.APPLICATION_JSON).content(json("status", "FINALIZADA")))
                .andExpect(status().isUnprocessableContent());
    }

    @Test
    @DisplayName("CT-FLX-02 · status desconhecido → 400; sem permissão → 403; inexistente → 404")
    void oportunidadeStatusInvalido() throws Exception {
        mockMvc.perform(patch("/api/v1/oportunidades/{id}/status", vaga.getId())
                        .with(como(autor, "OPORTUNIDADE_ALTERAR_STATUS"))
                        .contentType(MediaType.APPLICATION_JSON).content(json("status", "XYZ")))
                .andExpect(status().isBadRequest());
        mockMvc.perform(patch("/api/v1/oportunidades/{id}/status", vaga.getId())
                        .with(como(coordenador, "OPORTUNIDADE_VISUALIZAR"))
                        .contentType(MediaType.APPLICATION_JSON).content(json("status", "CANCELADA")))
                .andExpect(status().isForbidden());
        mockMvc.perform(patch("/api/v1/oportunidades/{id}/status", 987_654L)
                        .with(como(autor, "OPORTUNIDADE_ALTERAR_STATUS"))
                        .contentType(MediaType.APPLICATION_JSON).content(json("status", "CANCELADA")))
                .andExpect(status().isNotFound());
    }

    // ------------------------------------------------------------ RF15 · status da indicação

    @Test
    @DisplayName("CT-FLX-03 · INDICADA → APROVADA pula a máquina → 422 (RF15-A2)")
    void indicacaoTransicaoInvalida() throws Exception {
        Indicacao indicacao = indicar(ana, StatusIndicacao.INDICADA);

        mockMvc.perform(patch("/api/v1/indicacoes/{id}/status", indicacao.getId())
                        .with(como(autor, "INDICACAO_ALTERAR_STATUS"))
                        .contentType(MediaType.APPLICATION_JSON).content(json("status", "APROVADA")))
                .andExpect(status().isUnprocessableContent());
    }

    @Test
    @DisplayName("CT-FLX-04 · INDICADA → EM_ENTREVISTA → APROVADA; com 1 vaga, a oportunidade finaliza (RF15-A2, RF17-A3)")
    void indicacaoSegueAMaquinaEFinalizaVaga() throws Exception {
        Indicacao indicacao = indicar(ana, StatusIndicacao.INDICADA);

        mockMvc.perform(patch("/api/v1/indicacoes/{id}/status", indicacao.getId())
                        .with(como(autor, "INDICACAO_ALTERAR_STATUS"))
                        .contentType(MediaType.APPLICATION_JSON).content(json("status", "EM_ENTREVISTA")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("EM_ENTREVISTA"));
        mockMvc.perform(patch("/api/v1/indicacoes/{id}/status", indicacao.getId())
                        .with(como(autor, "INDICACAO_ALTERAR_STATUS"))
                        .contentType(MediaType.APPLICATION_JSON).content(json("status", "APROVADA")))
                .andExpect(status().isOk());

        assertThat(oportunidadeRepository.findById(vaga.getId()).orElseThrow().getStatusOportunidade())
                .isEqualTo(StatusOportunidade.FINALIZADA);
    }

    // ------------------------------------------------------------ RF14-A7 · cancelamento

    @Test
    @DisplayName("CT-FLX-05 · cancelar: sem motivo → 400; outro curso → 403; ok → RETIRADA; de novo → 422 (RF14-A7)")
    void cancelamentoDaIndicacao() throws Exception {
        Indicacao indicacao = indicar(ana, StatusIndicacao.EM_ENTREVISTA);
        String url = "/api/v1/indicacoes/{id}/cancelar";

        mockMvc.perform(post(url, indicacao.getId()).with(como(coordenador, "INDICACAO_CANCELAR"))
                        .contentType(MediaType.APPLICATION_JSON).content(json("motivo", " ")))
                .andExpect(status().isBadRequest());
        mockMvc.perform(post(url, indicacao.getId()).with(como(coordenadorOutroCurso, "INDICACAO_CANCELAR"))
                        .contentType(MediaType.APPLICATION_JSON).content(json("motivo", "Desistência")))
                .andExpect(status().isForbidden());
        mockMvc.perform(post(url, indicacao.getId()).with(como(coordenador, "INDICACAO_CANCELAR"))
                        .contentType(MediaType.APPLICATION_JSON).content(json("motivo", "Desistência")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("RETIRADA"));
        mockMvc.perform(post(url, indicacao.getId()).with(como(coordenador, "INDICACAO_CANCELAR"))
                        .contentType(MediaType.APPLICATION_JSON).content(json("motivo", "De novo")))
                .andExpect(status().isUnprocessableContent());

        assertThat(indicacaoRepository.findById(indicacao.getId()).orElseThrow().getObservacao()).isEqualTo("Desistência");
    }

    // ------------------------------------------------------------ RF15-A1 · listagem

    @Test
    @DisplayName("CT-FLX-06 · GET /indicacoes: coordenador vê só o seu curso; filtro por status (RF15-A1)")
    void listagemNoEscopoEComFiltro() throws Exception {
        indicar(ana, StatusIndicacao.INDICADA);
        indicar(bruno, StatusIndicacao.EM_ENTREVISTA);
        indicacaoRepository.save(indicacao(vaga.getId(), caio, coordenadorOutroCurso, StatusIndicacao.INDICADA));

        mockMvc.perform(get("/api/v1/indicacoes").with(como(coordenador, "INDICACAO_VISUALIZAR")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].matriculaAprendiz").value(containsInAnyOrder("FLX-01", "FLX-02")));
        mockMvc.perform(get("/api/v1/indicacoes").param("status", "INDICADA")
                        .with(como(gestao, "INDICACAO_VISUALIZAR")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].matriculaAprendiz").value(containsInAnyOrder("FLX-01", "FLX-03")));
    }

    // ------------------------------------------------------------ RF15-A4 · aprovados

    @Test
    @DisplayName("CT-FLX-07 · aprovados: lista com busca por trecho; detalhe com CPF mascarado; não aprovado → 404 (RF15-A4)")
    void aprovadosListaEDetalhe() throws Exception {
        Indicacao aprovada = indicar(ana, StatusIndicacao.APROVADA);
        Indicacao emEntrevista = indicar(bruno, StatusIndicacao.EM_ENTREVISTA);

        mockMvc.perform(get("/api/v1/aprovados").param("busca", "ana fic").with(como(gestao, "APROVADOS_VISUALIZAR")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.content[0].tituloVaga").value("Vaga Fictícia de Manutenção"))
                .andExpect(jsonPath("$.content[0].alocado").value(false));

        mockMvc.perform(get("/api/v1/aprovados/{id}", aprovada.getId()).with(como(gestao, "APROVADOS_VISUALIZAR")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.aprendiz.matricula").value("FLX-01"))
                .andExpect(jsonPath("$.aprendiz.cpf").value(org.hamcrest.Matchers.not("52998224725")))
                .andExpect(jsonPath("$.vaga.titulo").value("Vaga Fictícia de Manutenção"))
                .andExpect(jsonPath("$.porQueIndicado.indicadoPor").value(coordenador.getNome()));

        mockMvc.perform(get("/api/v1/aprovados/{id}", emEntrevista.getId()).with(como(gestao, "APROVADOS_VISUALIZAR")))
                .andExpect(status().isNotFound());
    }

    // ------------------------------------------------------------ RF18 / RF20 · indicadores

    @Test
    @DisplayName("CT-FLX-08 · resumo soma o total; turma vazia aparece com zeros (RF18-A1..A4)")
    void painelPorSituacao() throws Exception {
        indicar(ana, StatusIndicacao.APROVADA);
        indicar(caio, StatusIndicacao.RETIRADA);

        mockMvc.perform(get("/api/v1/dashboard/resumo").with(como(gestao, "INDICADORES_VISUALIZAR")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(3))
                .andExpect(jsonPath("$.alocados").value(0))
                .andExpect(jsonPath("$.emProcesso").value(1))
                .andExpect(jsonPath("$.semOportunidade").value(2))
                .andExpect(jsonPath("$.taxaAlocacao").value(0));

        mockMvc.perform(get("/api/v1/dashboard/turmas").with(como(coordenador, "INDICADORES_VISUALIZAR")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].turma").value(containsInAnyOrder("FLX-MEC", "FLX-VAZIA")))
                .andExpect(jsonPath("$[?(@.turma == 'FLX-VAZIA')].total").value(org.hamcrest.Matchers.contains(0)));
    }

    @Test
    @DisplayName("CT-FLX-09 · coordenador pedindo turma de outro coordenador → 403 (RF18-A5)")
    void painelForaDoEscopo() throws Exception {
        Long turmaDeOutro = caio.getTurma().getId();

        mockMvc.perform(get("/api/v1/dashboard/resumo").param("turmaId", turmaDeOutro.toString())
                        .with(como(coordenador, "INDICADORES_VISUALIZAR")))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/v1/dashboard/resumo").param("turmaId", turmaVazia.getId().toString())
                        .with(como(coordenador, "INDICADORES_VISUALIZAR")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(0));
    }

    @Test
    @DisplayName("CT-FLX-10 · indicadores de oportunidades: abertas x cadastradas, % e por status (RF20)")
    void indicadoresDeOportunidades() throws Exception {
        Oportunidade cancelada = oportunidadeAberta();
        cancelada.setQuantidadeVagas(3);
        cancelada.setStatusOportunidade(StatusOportunidade.CANCELADA);
        cancelada.setCriadoPor(autor);
        oportunidadeRepository.save(cancelada);

        mockMvc.perform(get("/api/v1/indicadores/oportunidades").with(como(gestao, "INDICADORES_VISUALIZAR")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.vagasAbertas").value(1))
                .andExpect(jsonPath("$.vagasCadastradas").value(4))
                .andExpect(jsonPath("$.percentual").value(25))
                .andExpect(jsonPath("$.porStatus.ABERTA").value(1))
                .andExpect(jsonPath("$.porStatus.CANCELADA").value(1))
                .andExpect(jsonPath("$.porStatus.FINALIZADA").value(0));

        mockMvc.perform(get("/api/v1/indicadores/oportunidades").with(como(coordenador, "INDICADORES_VISUALIZAR")))
                .andExpect(status().isOk());
    }

    // ------------------------------------------------------------ rotas no formato do contrato

    @Test
    @DisplayName("CT-FLX-11 · POST /oportunidades/{id}/indicacoes → POST /indicacoes/{id}/entrevista → PUT /entrevistas/{id}/resultado")
    void fluxoCompletoPelasRotasDoContrato() throws Exception {
        // Quando: indica pelo caminho da oportunidade
        String indicacaoJson = mockMvc.perform(post("/api/v1/oportunidades/{id}/indicacoes", vaga.getId())
                        .with(como(coordenador, "INDICACAO_CRIAR"))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"aprendizId\": " + ana.getId() + "}"))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", containsString("/api/v1/indicacoes/")))
                .andExpect(jsonPath("$.status").value("INDICADA"))
                .andReturn().getResponse().getContentAsString();
        long indicacaoId = ((Number) JsonPath.read(indicacaoJson, "$.id")).longValue();

        // E: agenda a entrevista pelo caminho da indicação
        String entrevistaJson = mockMvc.perform(post("/api/v1/indicacoes/{id}/entrevista", indicacaoId)
                        .with(como(autor, "ENTREVISTA_CRIAR"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"dataHora\": \"2026-12-01T14:00:00-03:00\", \"local\": \"Sala 2\"}"))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", containsString("/api/v1/entrevistas/")))
                .andReturn().getResponse().getContentAsString();
        long entrevistaId = ((Number) JsonPath.read(entrevistaJson, "$.id")).longValue();
        assertThat(indicacaoRepository.findById(indicacaoId).orElseThrow().getStatus())
                .isEqualTo(StatusIndicacao.EM_ENTREVISTA);

        // E: registra o resultado com PUT
        mockMvc.perform(put("/api/v1/entrevistas/{id}/resultado", entrevistaId)
                        .with(como(autor, "RESULTADO_REGISTRAR"))
                        .contentType(MediaType.APPLICATION_JSON).content(json("resultado", "APROVADO")))
                .andExpect(status().isOk());

        // Então
        assertThat(indicacaoRepository.findById(indicacaoId).orElseThrow().getStatus())
                .isEqualTo(StatusIndicacao.APROVADA);
    }

    @Test
    @DisplayName("CT-FLX-12 · GET /perfis traz os 4 perfis com permissões; sem USUARIO_GERENCIAR → 403")
    void perfisComPermissoes() throws Exception {
        mockMvc.perform(get("/api/v1/perfis").with(como(gestao, "USUARIO_GERENCIAR")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(4)))
                .andExpect(jsonPath("$[?(@.perfil == 'GESTAO_CTW')].permissoes[*]",
                        org.hamcrest.Matchers.hasItem("APROVADOS_VISUALIZAR")));
        mockMvc.perform(get("/api/v1/perfis").with(como(coordenador, "INDICACAO_CRIAR")))
                .andExpect(status().isForbidden());
    }
}
