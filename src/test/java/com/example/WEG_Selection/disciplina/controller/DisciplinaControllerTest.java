package com.example.WEG_Selection.disciplina.controller;

import com.example.WEG_Selection.compartilhado.dto.ResumoDTO;
import com.example.WEG_Selection.compartilhado.exception.RecursoNaoEncontradoException;
import com.example.WEG_Selection.compartilhado.security.ApiWebMvcTestBase;
import com.example.WEG_Selection.compartilhado.security.SegurancaApiTestConfig;
import com.example.WEG_Selection.disciplina.dto.DisciplinaResponseDTO;
import com.example.WEG_Selection.disciplina.service.DisciplinaService;
import com.example.WEG_Selection.usuario.model.enums.Role;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Contrato HTTP de {@code /disciplinas} (RF07-A7: disciplina pertence a um curso).
 */
@WebMvcTest(DisciplinaController.class)
@Import(SegurancaApiTestConfig.class)
@DisplayName("Disciplinas · /api/v1/disciplinas")
class DisciplinaControllerTest extends ApiWebMvcTestBase {

    private static final String DISCIPLINAS = "/api/v1/disciplinas";

    @MockitoBean
    private DisciplinaService disciplinaService;

    @BeforeEach
    void autenticarAdministrador() {
        autenticarComo(Role.ADMINISTRADOR);
    }

    private static DisciplinaResponseDTO disciplina(long id, String nome) {
        return DisciplinaResponseDTO.builder()
                .id(id)
                .nome(nome)
                .curso(new ResumoDTO(1L, "Mecatrônica"))
                .build();
    }

    private static String corpoDisciplina(String nomeJson) {
        return """
                {"nome": %s, "curso": {"id": 1, "nome": "Mecatrônica"}}
                """.formatted(nomeJson);
    }

    @Test
    @DisplayName("CT-DIS-01 · GET /api/v1/disciplinas → 200 com página JSON")
    void deveRetornar200QuandoListarDisciplinas() throws Exception {
        when(disciplinaService.findAll(any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(disciplina(1L, "Eletrônica Digital")), PageRequest.of(0, 20), 1));

        mockMvc.perform(comToken(get(DISCIPLINAS)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].nome").value("Eletrônica Digital"))
                .andExpect(jsonPath("$.content[0].curso.id").value(1));
    }

    @Test
    @DisplayName("CT-DIS-02 · GET /api/v1/disciplinas/{id} existente → 200")
    void deveRetornar200QuandoDisciplinaExistir() throws Exception {
        when(disciplinaService.findById(1L)).thenReturn(disciplina(1L, "Eletrônica Digital"));

        mockMvc.perform(comToken(get(DISCIPLINAS + "/{id}", 1L)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.curso.nome").value("Mecatrônica"));
    }

    @Test
    @DisplayName("CT-DIS-03 · GET /api/v1/disciplinas/{id} inexistente → 404 problem+json")
    void deveRetornar404QuandoDisciplinaNaoExistir() throws Exception {
        when(disciplinaService.findById(999L)).thenThrow(new RecursoNaoEncontradoException("Disciplina não encontrada"));

        mockMvc.perform(comToken(get(DISCIPLINAS + "/{id}", 999L)))
                .andExpect(problemaJson(HttpStatus.NOT_FOUND));
    }

    @Test
    @DisplayName("CT-DIS-04 · POST /api/v1/disciplinas válido → 201")
    void deveRetornar201QuandoDisciplinaForValida() throws Exception {
        when(disciplinaService.create(any())).thenReturn(disciplina(2L, "Comandos Elétricos"));

        mockMvc.perform(comJson(post(DISCIPLINAS), corpoDisciplina("\"Comandos Elétricos\"")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(2));
    }

    @ParameterizedTest(name = "CT-DIS-05 · POST /api/v1/disciplinas com nome = {0} → 400")
    @ValueSource(strings = {"null", "\"\"", "\"   \""})
    void deveRetornar400QuandoNomeForNuloOuVazio(String nomeInvalido) throws Exception {
        mockMvc.perform(comJson(post(DISCIPLINAS), corpoDisciplina(nomeInvalido)))
                .andExpect(problemaJson(HttpStatus.BAD_REQUEST))
                .andExpect(jsonPath("$.detail").value("O nome da disciplina é obrigatório"));

        verify(disciplinaService, never()).create(any());
    }

    @Test
    @DisplayName("CT-DIS-06 · POST /api/v1/disciplinas com nome de 150 caracteres (limite) → 201")
    void deveAceitarNomeNoLimiteDe150Caracteres() throws Exception {
        when(disciplinaService.create(any())).thenReturn(disciplina(3L, texto(150)));

        mockMvc.perform(comJson(post(DISCIPLINAS), corpoDisciplina("\"" + texto(150) + "\"")))
                .andExpect(status().isCreated());
    }

    @Test
    @DisplayName("CT-DIS-07 · POST /api/v1/disciplinas com nome de 151 caracteres (limite + 1) → 400")
    void deveRetornar400QuandoNomeUltrapassar150Caracteres() throws Exception {
        mockMvc.perform(comJson(post(DISCIPLINAS), corpoDisciplina("\"" + texto(151) + "\"")))
                .andExpect(problemaJson(HttpStatus.BAD_REQUEST))
                .andExpect(jsonPath("$.detail").value("O nome deve ter no máximo 150 caracteres"));
    }

    @Test
    @DisplayName("CT-DIS-08 · PUT /api/v1/disciplinas/{id} válido → 200")
    void deveRetornar200QuandoAtualizarDisciplina() throws Exception {
        when(disciplinaService.update(eq(1L), any())).thenReturn(disciplina(1L, "Eletrônica Analógica"));

        mockMvc.perform(comJson(put(DISCIPLINAS + "/{id}", 1L), corpoDisciplina("\"Eletrônica Analógica\"")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nome").value("Eletrônica Analógica"));
    }

    @Test
    @DisplayName("CT-DIS-09 · PUT /api/v1/disciplinas/{id} inexistente → 404 problem+json")
    void deveRetornar404QuandoAtualizarDisciplinaInexistente() throws Exception {
        when(disciplinaService.update(eq(999L), any()))
                .thenThrow(new RecursoNaoEncontradoException("Disciplina não encontrada"));

        mockMvc.perform(comJson(put(DISCIPLINAS + "/{id}", 999L), corpoDisciplina("\"Qualquer\"")))
                .andExpect(problemaJson(HttpStatus.NOT_FOUND));
    }

    @Test
    @DisplayName("CT-DIS-10 · GET /api/v1/disciplinas sem token → 401 problem+json")
    void deveRetornar401QuandoNaoHouverToken() throws Exception {
        mockMvc.perform(get(DISCIPLINAS).accept(MediaType.APPLICATION_JSON))
                .andExpect(problemaJson(HttpStatus.UNAUTHORIZED));
    }
}
