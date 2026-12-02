package com.example.WEG_Selection.turma.controller;

import com.example.WEG_Selection.compartilhado.NaoConformidade;

import com.example.WEG_Selection.compartilhado.escopo.service.EscopoService;
import com.example.WEG_Selection.curso.repository.CursoRepository;
import com.example.WEG_Selection.turma.mapper.TurmaMapper;
import com.example.WEG_Selection.turma.repository.TurmaRepository;
import com.example.WEG_Selection.turma.service.TurmaService;
import com.example.WEG_Selection.unidade.repository.UnidadeRepository;
import com.example.WEG_Selection.usuario.repository.UsuarioRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Testa os critérios de validação de {@code GET /api/v1/turmas} (RF04-A13): turno fora de
 * {@code MANHA_TARDE}/{@code TARDE_NOITE} e período com {@code dataDe} posterior a
 * {@code dataAte} devolvem {@code 400} em {@code application/problem+json} (spec 001).
 *
 * <p>Os filtros de segurança ficam desligados aqui; o repositório, o mapper e o escopo
 * são dublês e a validação de período roda no serviço real importado.</p>
 */
@WebMvcTest(controllers = TurmaController.class)
@AutoConfigureMockMvc(addFilters = false)
@Import(TurmaService.class)
class TurmaControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private TurmaRepository turmaRepository;

    @MockitoBean
    private TurmaMapper turmaMapper;

    @MockitoBean
    private EscopoService escopoService;

    @MockitoBean
    private CursoRepository cursoRepository;

    @MockitoBean
    private UnidadeRepository unidadeRepository;

    @MockitoBean
    private UsuarioRepository usuarioRepository;

    @Test
    @NaoConformidade("NC-12")
    void rf04_a13_turno_invalido_retorna_400_problem_json() throws Exception {
        mockMvc.perform(get("/api/v1/turmas").param("turno", "NOITE"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.title").value("Requisição inválida"))
                .andExpect(jsonPath("$.detail").value(
                        "Parâmetro inválido: turno. Valores aceitos: MANHA_TARDE, TARDE_NOITE"));
    }

    @Test
    void rf04_a13_data_de_apos_data_ate_retorna_400_problem_json() throws Exception {
        mockMvc.perform(get("/api/v1/turmas")
                        .param("dataDe", "2026-03-01")
                        .param("dataAte", "2026-02-01"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.title").value("Requisição inválida"));
    }

    @Test
    void rf04_a13_data_fora_do_formato_iso_retorna_400_problem_json() throws Exception {
        mockMvc.perform(get("/api/v1/turmas").param("dataDe", "01/03/2026"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.title").value("Requisição inválida"));
    }

    @Test
    @NaoConformidade("NC-12")
    void rf04_a10_filtros_validos_retornam_200() throws Exception {
        when(turmaRepository.buscarNoEscopo(isNull(), isNull(), eq(false), any(), any(), any(), any(Pageable.class)))
                .thenReturn(Page.empty());

        mockMvc.perform(get("/api/v1/turmas")
                        .param("turno", "MANHA_TARDE")
                        .param("dataDe", "2026-02-01")
                        .param("dataAte", "2026-12-15"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON));
    }
}
