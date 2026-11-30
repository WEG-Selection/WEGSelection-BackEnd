package com.example.WEG_Selection.aprendiz.controller;

import com.example.WEG_Selection.aprendiz.model.Aprendiz;
import com.example.WEG_Selection.aprendiz.model.AreaInteresse;
import com.example.WEG_Selection.aprendiz.repository.AprendizRepository;
import com.example.WEG_Selection.aprendiz.repository.AreaInteresseRepository;
import com.example.WEG_Selection.curso.model.Curso;
import com.example.WEG_Selection.curso.repository.CursoRepository;
import com.example.WEG_Selection.indicacao.model.enums.StatusIndicacao;
import com.example.WEG_Selection.indicacao.repository.IndicacaoRepository;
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
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.Arrays;

import static com.example.WEG_Selection.compartilhado.MassaDeDadosFicticia.*;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Áreas de interesse do aprendiz e contador de vagas, com o H2 do perfil {@code test} e
 * massa 100% fictícia.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@DisplayName("Aprendizes · áreas de interesse e contador de vagas")
class AprendizInteressesIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private TransactionTemplate transacao;
    @Autowired private UnidadeRepository unidadeRepository;
    @Autowired private CursoRepository cursoRepository;
    @Autowired private UsuarioRepository usuarioRepository;
    @Autowired private TurmaRepository turmaRepository;
    @Autowired private AprendizRepository aprendizRepository;
    @Autowired private AreaInteresseRepository areaInteresseRepository;
    @Autowired private OportunidadeRepository oportunidadeRepository;
    @Autowired private IndicacaoRepository indicacaoRepository;

    private Usuario coordenador;
    private Usuario coordenadorOutroCurso;
    private Aprendiz aprendiz;
    private AreaInteresse automacao;
    private AreaInteresse software;
    private AreaInteresse inativa;

    @BeforeEach
    void prepararMassaFicticia() {
        Unidade unidade = unidadeRepository.save(unidade());
        Curso curso = cursoRepository.save(curso());
        Curso outroCurso = cursoRepository.save(Curso.builder()
                .nome("Técnico Fictício em Química").cargaHorariaHoras(1600).ativo(true).build());
        coordenador = usuarioRepository.save(usuario("coord-int", Role.COORDENADOR, unidade));
        coordenadorOutroCurso = usuarioRepository.save(usuario("coord-int-qui", Role.COORDENADOR, unidade));
        Turma turma = turmaRepository.save(turma("INT-MEC", curso, unidade, coordenador));
        turmaRepository.save(turma("INT-QUI", outroCurso, unidade, coordenadorOutroCurso));
        aprendiz = aprendizRepository.save(aprendizElegivel("INT-01", turma));

        automacao = areaInteresseRepository.save(area("Automação Fictícia", true));
        software = areaInteresseRepository.save(area("Software Fictício", true));
        inativa = areaInteresseRepository.save(area("Área Desativada Fictícia", false));
    }

    @AfterEach
    void limparBanco() {
        indicacaoRepository.deleteAllInBatch();
        transacao.executeWithoutResult(s -> oportunidadeRepository.deleteAll());
        transacao.executeWithoutResult(s -> aprendizRepository.deleteAll());
        areaInteresseRepository.deleteAllInBatch();
        turmaRepository.deleteAllInBatch();
        usuarioRepository.deleteAllInBatch();
        cursoRepository.deleteAllInBatch();
        unidadeRepository.deleteAllInBatch();
    }

    private static AreaInteresse area(String nome, boolean ativa) {
        return AreaInteresse.builder().nome(nome).ativo(ativa).build();
    }

    private RequestPostProcessor como(Usuario usuario, String... permissoes) {
        return authentication(new UsernamePasswordAuthenticationToken(usuario, null,
                Arrays.stream(permissoes).map(SimpleGrantedAuthority::new).toList()));
    }

    private static String ids(Long... ids) {
        return "{\"areasInteresseIds\": " + Arrays.toString(ids) + "}";
    }

    @Test
    @DisplayName("CT-INT-01 · POST adiciona sem perder as anteriores; GET lista em ordem de nome")
    void postAdicionaEGetLista() throws Exception {
        String url = "/api/v1/aprendizes/{id}/interesses";

        mockMvc.perform(post(url, aprendiz.getId()).with(como(coordenador, "APRENDIZ_EDITAR"))
                        .contentType(MediaType.APPLICATION_JSON).content(ids(software.getId())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)));
        mockMvc.perform(post(url, aprendiz.getId()).with(como(coordenador, "APRENDIZ_EDITAR"))
                        .contentType(MediaType.APPLICATION_JSON).content(ids(automacao.getId(), software.getId())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)));

        mockMvc.perform(get(url, aprendiz.getId()).with(como(coordenador, "APRENDIZ_VISUALIZAR")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].nome").value(contains("Automação Fictícia", "Software Fictício")));
    }

    @Test
    @DisplayName("CT-INT-02 · PUT substitui o conjunto; lista vazia remove todas (RF05-A7)")
    void putSubstitui() throws Exception {
        String url = "/api/v1/aprendizes/{id}/interesses";
        mockMvc.perform(post(url, aprendiz.getId()).with(como(coordenador, "APRENDIZ_EDITAR"))
                        .contentType(MediaType.APPLICATION_JSON).content(ids(automacao.getId(), software.getId())))
                .andExpect(status().isOk());

        mockMvc.perform(put(url, aprendiz.getId()).with(como(coordenador, "APRENDIZ_EDITAR"))
                        .contentType(MediaType.APPLICATION_JSON).content(ids(software.getId())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].nome").value(contains("Software Fictício")));
        mockMvc.perform(put(url, aprendiz.getId()).with(como(coordenador, "APRENDIZ_EDITAR"))
                        .contentType(MediaType.APPLICATION_JSON).content(ids()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    @DisplayName("CT-INT-03 · área inativa ou inexistente → 400; lista ausente → 400")
    void areaInvalida() throws Exception {
        String url = "/api/v1/aprendizes/{id}/interesses";
        mockMvc.perform(post(url, aprendiz.getId()).with(como(coordenador, "APRENDIZ_EDITAR"))
                        .contentType(MediaType.APPLICATION_JSON).content(ids(inativa.getId())))
                .andExpect(status().isBadRequest());
        mockMvc.perform(post(url, aprendiz.getId()).with(como(coordenador, "APRENDIZ_EDITAR"))
                        .contentType(MediaType.APPLICATION_JSON).content(ids(987_654L)))
                .andExpect(status().isBadRequest());
        mockMvc.perform(post(url, aprendiz.getId()).with(como(coordenador, "APRENDIZ_EDITAR"))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("CT-INT-04 · coordenador de outro curso → 403; sem APRENDIZ_EDITAR → 403; aprendiz inexistente → 404")
    void escopoEPermissao() throws Exception {
        String url = "/api/v1/aprendizes/{id}/interesses";
        mockMvc.perform(get(url, aprendiz.getId()).with(como(coordenadorOutroCurso, "APRENDIZ_VISUALIZAR")))
                .andExpect(status().isForbidden());
        mockMvc.perform(post(url, aprendiz.getId()).with(como(coordenador, "APRENDIZ_VISUALIZAR"))
                        .contentType(MediaType.APPLICATION_JSON).content(ids(software.getId())))
                .andExpect(status().isForbidden());
        mockMvc.perform(get(url, 987_654L).with(como(coordenador, "APRENDIZ_VISUALIZAR")))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("CT-INT-05 · contador de vagas: retirada não conta; traz em andamento, aprovadas e por status")
    void contadorDeVagas() throws Exception {
        // Dado: 4 indicações em vagas diferentes, 1 delas retirada
        criarIndicacao(StatusIndicacao.INDICADA);
        criarIndicacao(StatusIndicacao.EM_ENTREVISTA);
        criarIndicacao(StatusIndicacao.APROVADA);
        criarIndicacao(StatusIndicacao.RETIRADA);

        // Quando / Então
        mockMvc.perform(get("/api/v1/aprendizes/{id}/vagas/contador", aprendiz.getId())
                        .with(como(coordenador, "APRENDIZ_VISUALIZAR")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.aprendizId").value(aprendiz.getId()))
                .andExpect(jsonPath("$.vagas").value(3))
                .andExpect(jsonPath("$.emAndamento").value(2))
                .andExpect(jsonPath("$.aprovadas").value(1))
                .andExpect(jsonPath("$.porStatus.RETIRADA").value(1))
                .andExpect(jsonPath("$.porStatus.REPROVADA").value(0));
    }

    @Test
    @DisplayName("CT-INT-06 · aprendiz sem indicações tem 0 vagas; outro curso → 403")
    void contadorZeradoEEscopo() throws Exception {
        mockMvc.perform(get("/api/v1/aprendizes/{id}/vagas/contador", aprendiz.getId())
                        .with(como(coordenador, "APRENDIZ_VISUALIZAR")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.vagas").value(0));
        mockMvc.perform(get("/api/v1/aprendizes/{id}/vagas/contador", aprendiz.getId())
                        .with(como(coordenadorOutroCurso, "APRENDIZ_VISUALIZAR")))
                .andExpect(status().isForbidden());
    }

    private void criarIndicacao(StatusIndicacao status) {
        Oportunidade vaga = oportunidadeRepository.save(oportunidadeAberta());
        indicacaoRepository.save(indicacao(vaga.getId(), aprendiz, coordenador, status));
    }
}
