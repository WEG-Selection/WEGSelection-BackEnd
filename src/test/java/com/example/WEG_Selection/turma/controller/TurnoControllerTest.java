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
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Testa {@code GET /api/v1/turnos} (RF04-A13): devolve os dois turnos previstos com o rótulo
 * de exibição "Manhã/Tarde" e "Tarde/Noite" (spec 001).
 *
 * <p>Os filtros de segurança ficam desligados aqui; o repositório e o mapper são dublês
 * e o serviço real é importado.</p>
 */
@WebMvcTest(controllers = TurnoController.class)
@AutoConfigureMockMvc(addFilters = false)
@Import(TurmaService.class)
class TurnoControllerTest {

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
    void rf04_a13_get_turnos_retorna_200_com_valores_e_rotulos() throws Exception {
        mockMvc.perform(get("/api/v1/turnos"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].valor").value("MANHA_TARDE"))
                .andExpect(jsonPath("$[0].rotulo").value("Manhã/Tarde"))
                .andExpect(jsonPath("$[1].valor").value("TARDE_NOITE"))
                .andExpect(jsonPath("$[1].rotulo").value("Tarde/Noite"));
    }
}
