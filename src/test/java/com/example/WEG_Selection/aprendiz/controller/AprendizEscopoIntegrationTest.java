package com.example.WEG_Selection.aprendiz.controller;

import com.example.WEG_Selection.aprendiz.model.Aprendiz;
import com.example.WEG_Selection.aprendiz.repository.AprendizRepository;
import com.example.WEG_Selection.curso.model.Curso;
import com.example.WEG_Selection.curso.repository.CursoRepository;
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
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.util.Arrays;

import static com.example.WEG_Selection.compartilhado.MassaDeDadosFicticia.*;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Escopo de leitura de aprendizes (constituição regra 2, RF02-A6, RF04-A3), com o H2 do
 * perfil {@code test} e massa 100% fictícia.
 *
 * <p>Regra decidida em 19/11/2026: o coordenador vê só os aprendizes dos cursos das suas
 * turmas; a Gestão CTW vê todos. Fora do escopo, a lista omite o item e o detalhe
 * responde {@code 403}.</p>
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@DisplayName("Aprendizes · escopo de leitura por curso (RF02-A6, RF04-A3)")
class AprendizEscopoIntegrationTest {

    private static final String VISUALIZAR = "APRENDIZ_VISUALIZAR";

    @Autowired private MockMvc mockMvc;
    @Autowired private TransactionTemplate transacao;
    @Autowired private UnidadeRepository unidadeRepository;
    @Autowired private CursoRepository cursoRepository;
    @Autowired private UsuarioRepository usuarioRepository;
    @Autowired private TurmaRepository turmaRepository;
    @Autowired private AprendizRepository aprendizRepository;

    private Usuario coordenador;
    private Usuario coordenadorSemTurma;
    private Usuario gestaoCtw;
    private Aprendiz daMinhaTurma;
    private Aprendiz deOutraTurmaDoMesmoCurso;
    private Aprendiz deOutroCurso;

    @BeforeEach
    void prepararMassaFicticia() {
        // Dado: dois cursos; o coordenador tem uma turma do curso de Mecatrônica
        Unidade unidade = unidadeRepository.save(unidade());
        Curso mecatronica = cursoRepository.save(curso());
        Curso eletrotecnica = cursoRepository.save(Curso.builder()
                .nome("Técnico Fictício em Eletrotécnica").cargaHorariaHoras(1600).ativo(true).build());

        coordenador = usuarioRepository.save(usuario("coord-esc", Role.COORDENADOR, unidade));
        Usuario outroCoordenador = usuarioRepository.save(usuario("coord-esc-outro", Role.COORDENADOR, unidade));
        coordenadorSemTurma = usuarioRepository.save(usuario("coord-esc-vazio", Role.COORDENADOR, unidade));
        gestaoCtw = usuarioRepository.save(usuario("gestao-esc", Role.GESTAO_CTW, unidade));

        Turma minhaTurma = turmaRepository.save(turma("ESC-MEC-A", mecatronica, unidade, coordenador));
        Turma outraTurmaMesmoCurso = turmaRepository.save(turma("ESC-MEC-B", mecatronica, unidade, outroCoordenador));
        Turma turmaOutroCurso = turmaRepository.save(turma("ESC-ELE-A", eletrotecnica, unidade, outroCoordenador));

        daMinhaTurma = aprendizRepository.save(aprendizElegivel("ESC-01", minhaTurma));
        deOutraTurmaDoMesmoCurso = aprendizRepository.save(aprendizElegivel("ESC-02", outraTurmaMesmoCurso));
        deOutroCurso = aprendizRepository.save(aprendizElegivel("ESC-03", turmaOutroCurso));
    }

    @AfterEach
    void limparBanco() {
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

    @Test
    @DisplayName("CT-ESC-10 · coordenador lista só os aprendizes dos cursos das suas turmas (RF04-A3)")
    void coordenadorListaSoAprendizesDoSeuCurso() throws Exception {
        mockMvc.perform(get("/api/v1/aprendizes").with(como(coordenador, VISUALIZAR)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].matricula").value(containsInAnyOrder("ESC-01", "ESC-02")));
    }

    @Test
    @DisplayName("CT-ESC-11 · coordenador abre aprendiz de outra turma do mesmo curso → 200")
    void coordenadorAbreAprendizDoMesmoCurso() throws Exception {
        mockMvc.perform(get("/api/v1/aprendizes/{id}", deOutraTurmaDoMesmoCurso.getId())
                        .with(como(coordenador, VISUALIZAR)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.matricula").value("ESC-02"));
    }

    @Test
    @DisplayName("CT-ESC-12 · coordenador abre aprendiz de outro curso → 403 problem+json (RF04-A3)")
    void coordenadorNaoAbreAprendizDeOutroCurso() throws Exception {
        mockMvc.perform(get("/api/v1/aprendizes/{id}", deOutroCurso.getId())
                        .with(como(coordenador, VISUALIZAR)))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("CT-ESC-13 · aprendiz inexistente → 404")
    void aprendizInexistenteRetorna404() throws Exception {
        mockMvc.perform(get("/api/v1/aprendizes/{id}", 999_999L).with(como(coordenador, VISUALIZAR)))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("CT-ESC-14 · coordenador sem turmas recebe lista vazia (RF02-A6)")
    void coordenadorSemTurmaRecebeListaVazia() throws Exception {
        mockMvc.perform(get("/api/v1/aprendizes").with(como(coordenadorSemTurma, VISUALIZAR)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(0)));
    }

    @Test
    @DisplayName("CT-ESC-15 · Gestão CTW lista e abre aprendizes de todos os cursos")
    void gestaoCtwVeTodosOsAprendizes() throws Exception {
        mockMvc.perform(get("/api/v1/aprendizes").with(como(gestaoCtw, VISUALIZAR)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].matricula").value(containsInAnyOrder("ESC-01", "ESC-02", "ESC-03")));

        mockMvc.perform(get("/api/v1/aprendizes/{id}", deOutroCurso.getId()).with(como(gestaoCtw, VISUALIZAR)))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("CT-ESC-16 · ranking por média global omite aprendizes fora do escopo do coordenador")
    void rankingMediaGlobalRespeitaEscopo() throws Exception {
        mockMvc.perform(get("/api/v1/aprendizes/ranking-media-global").with(como(coordenador, VISUALIZAR)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].matricula").value(containsInAnyOrder("ESC-01", "ESC-02")));
    }

    @Test
    @DisplayName("CT-ESC-17 · sem APRENDIZ_VISUALIZAR → 403 mesmo para aprendiz da própria turma")
    void semPermissaoRetorna403() throws Exception {
        mockMvc.perform(get("/api/v1/aprendizes/{id}", daMinhaTurma.getId()).with(como(coordenador)))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("CT-ESC-18 · ranking por média global põe aprendiz sem média por último (N-06)")
    void rankingMediaGlobalPoeSemMediaPorUltimo() throws Exception {
        // Dado
        daMinhaTurma.setMediaGlobal(new BigDecimal("9.00"));
        aprendizRepository.save(daMinhaTurma);
        deOutroCurso.setMediaGlobal(null);
        aprendizRepository.save(deOutroCurso);

        // Quando / Então
        mockMvc.perform(get("/api/v1/aprendizes/ranking-media-global").with(como(gestaoCtw, VISUALIZAR)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].matricula").value(contains("ESC-01", "ESC-02", "ESC-03")));
    }
}
