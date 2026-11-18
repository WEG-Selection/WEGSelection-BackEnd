package com.example.WEG_Selection.curso.controller;

import com.example.WEG_Selection.compartilhado.NaoConformidade;
import com.example.WEG_Selection.compartilhado.exception.RecursoNaoEncontradoException;
import com.example.WEG_Selection.compartilhado.security.ApiWebMvcTestBase;
import com.example.WEG_Selection.compartilhado.security.SegurancaApiTestConfig;
import com.example.WEG_Selection.curso.dto.CursoResponseDTO;
import com.example.WEG_Selection.curso.service.CursoService;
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
import org.springframework.http.HttpHeaders;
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
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Contrato HTTP de {@code /cursos}: status, cabeçalhos, estrutura JSON e Bean Validation
 * (campo obrigatório, tamanho máximo e valor-limite). O serviço é dublê.
 */
@WebMvcTest(CursoController.class)
@Import(SegurancaApiTestConfig.class)
@DisplayName("Cursos · /cursos")
class CursoControllerTest extends ApiWebMvcTestBase {

    private static final String CURSOS = "/cursos";

    @MockitoBean
    private CursoService cursoService;

    @BeforeEach
    void autenticarAdministrador() {
        autenticarComo(Role.ADMINISTRADOR);
    }

    private static CursoResponseDTO curso(long id, String nome) {
        return CursoResponseDTO.builder()
                .id(id)
                .nome(nome)
                .cargaHorariaHoras(1600)
                .ativo(true)
                .disciplinas(List.of())
                .build();
    }

    private static String corpoCurso(String nomeJson, String cargaHoraria) {
        return """
                {"nome": %s, "cargaHorariaHoras": %s, "ativo": true}
                """.formatted(nomeJson, cargaHoraria);
    }

    @Test
    @DisplayName("CT-CUR-01 · GET /cursos?page=0&size=20 → 200 com página JSON")
    void deveRetornar200ComPaginaQuandoListarCursos() throws Exception {
        // Dado
        when(cursoService.findAll(any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(curso(1L, "Mecatrônica")), PageRequest.of(0, 20), 1));

        // Quando / Então
        mockMvc.perform(comToken(get(CURSOS).param("page", "0").param("size", "20")))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.content[0].id").value(1))
                .andExpect(jsonPath("$.content[0].nome").value("Mecatrônica"))
                .andExpect(jsonPath("$.content[0].cargaHorariaHoras").value(1600));
    }

    @Test
    @DisplayName("CT-CUR-02 · GET /cursos/{id} existente → 200")
    void deveRetornar200QuandoCursoExistir() throws Exception {
        when(cursoService.findById(1L)).thenReturn(curso(1L, "Mecatrônica"));

        mockMvc.perform(comToken(get(CURSOS + "/{id}", 1L)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.disciplinas").isArray());
    }

    @Test
    @DisplayName("CT-CUR-03 · GET /cursos/{id} inexistente → 404 problem+json")
    void deveRetornar404QuandoCursoNaoExistir() throws Exception {
        when(cursoService.findById(999L)).thenThrow(new RecursoNaoEncontradoException("Curso não encontrado"));

        mockMvc.perform(comToken(get(CURSOS + "/{id}", 999L)))
                .andExpect(problemaJson(HttpStatus.NOT_FOUND))
                .andExpect(jsonPath("$.detail").value("Curso não encontrado"));
    }

    @Test
    @DisplayName("CT-CUR-04 · GET /cursos/abc (id não numérico) → 400 problem+json")
    void deveRetornar400QuandoIdNaoForNumerico() throws Exception {
        mockMvc.perform(comToken(get(CURSOS + "/abc")))
                .andExpect(problemaJson(HttpStatus.BAD_REQUEST));
    }

    @Test
    @DisplayName("CT-CUR-05 · POST /cursos válido → 201 com JSON criado")
    void deveRetornar201QuandoCursoForValido() throws Exception {
        when(cursoService.create(any())).thenReturn(curso(5L, "Eletroeletrônica"));

        mockMvc.perform(comJson(post(CURSOS), corpoCurso("\"Eletroeletrônica\"", "1600")))
                .andExpect(status().isCreated())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.id").value(5))
                .andExpect(jsonPath("$.nome").value("Eletroeletrônica"));
    }

    @ParameterizedTest(name = "CT-CUR-06 · POST /cursos com nome = {0} → 400")
    @ValueSource(strings = {"null", "\"\"", "\"   \""})
    void deveRetornar400QuandoNomeForNuloOuVazio(String nomeInvalido) throws Exception {
        mockMvc.perform(comJson(post(CURSOS), corpoCurso(nomeInvalido, "1600")))
                .andExpect(problemaJson(HttpStatus.BAD_REQUEST))
                .andExpect(jsonPath("$.detail").value("O nome do curso é obrigatório"));

        verify(cursoService, never()).create(any());
    }

    @Test
    @DisplayName("CT-CUR-07 · POST /cursos com nome de 200 caracteres (limite) → 201")
    void deveAceitarNomeNoLimiteDe200Caracteres() throws Exception {
        when(cursoService.create(any())).thenReturn(curso(6L, texto(200)));

        mockMvc.perform(comJson(post(CURSOS), corpoCurso("\"" + texto(200) + "\"", "1600")))
                .andExpect(status().isCreated());
    }

    @Test
    @DisplayName("CT-CUR-08 · POST /cursos com nome de 201 caracteres (limite + 1) → 400")
    void deveRetornar400QuandoNomeUltrapassar200Caracteres() throws Exception {
        mockMvc.perform(comJson(post(CURSOS), corpoCurso("\"" + texto(201) + "\"", "1600")))
                .andExpect(problemaJson(HttpStatus.BAD_REQUEST))
                .andExpect(jsonPath("$.detail").value("O nome deve ter no máximo 200 caracteres"));

        verify(cursoService, never()).create(any());
    }

    @Test
    @DisplayName("CT-CUR-09 · PUT /cursos/{id} válido → 200")
    void deveRetornar200QuandoAtualizarCursoExistente() throws Exception {
        when(cursoService.update(eq(1L), any())).thenReturn(curso(1L, "Mecatrônica Industrial"));

        mockMvc.perform(comJson(put(CURSOS + "/{id}", 1L), corpoCurso("\"Mecatrônica Industrial\"", "1800")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nome").value("Mecatrônica Industrial"));
    }

    @Test
    @DisplayName("CT-CUR-10 · PUT /cursos/{id} inexistente → 404 problem+json")
    void deveRetornar404QuandoAtualizarCursoInexistente() throws Exception {
        when(cursoService.update(eq(999L), any())).thenThrow(new RecursoNaoEncontradoException("Curso não encontrado"));

        mockMvc.perform(comJson(put(CURSOS + "/{id}", 999L), corpoCurso("\"Qualquer\"", "1600")))
                .andExpect(problemaJson(HttpStatus.NOT_FOUND));
    }

    @Test
    @DisplayName("CT-CUR-11 · POST /cursos sem token → 401 problem+json")
    void deveRetornar401QuandoNaoHouverToken() throws Exception {
        mockMvc.perform(post(CURSOS).contentType(MediaType.APPLICATION_JSON)
                        .content(corpoCurso("\"Sem Token\"", "1600")))
                .andExpect(problemaJson(HttpStatus.UNAUTHORIZED));

        verify(cursoService, never()).create(any());
    }

    @Test
    @NaoConformidade("NC-07")
    @DisplayName("CT-CUR-12 · [NC-07] POST /cursos com carga horária negativa → 400")
    void deveRetornar400QuandoCargaHorariaForNegativa() throws Exception {
        when(cursoService.create(any())).thenReturn(curso(7L, "Carga Negativa"));

        mockMvc.perform(comJson(post(CURSOS), corpoCurso("\"Carga Negativa\"", "-40")))
                .andExpect(problemaJson(HttpStatus.BAD_REQUEST));
    }

    @Test
    @NaoConformidade("NC-09")
    @DisplayName("CT-CUR-13 · [NC-09] POST /cursos → 201 deve informar o cabeçalho Location (RFC 9110 §15.3.2)")
    void deveInformarLocationQuandoCriarCurso() throws Exception {
        when(cursoService.create(any())).thenReturn(curso(8L, "Com Location"));

        mockMvc.perform(comJson(post(CURSOS), corpoCurso("\"Com Location\"", "1600")))
                .andExpect(status().isCreated())
                .andExpect(header().exists(HttpHeaders.LOCATION));
    }
}
