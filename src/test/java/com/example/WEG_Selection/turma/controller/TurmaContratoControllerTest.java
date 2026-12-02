package com.example.WEG_Selection.turma.controller;

import com.example.WEG_Selection.aprendiz.dto.AprendizInTurmaDTO;
import com.example.WEG_Selection.compartilhado.exception.RecursoNaoEncontradoException;
import com.example.WEG_Selection.compartilhado.security.ApiWebMvcTestBase;
import com.example.WEG_Selection.compartilhado.security.SegurancaApiTestConfig;
import com.example.WEG_Selection.turma.dto.TurmaResumo;
import com.example.WEG_Selection.turma.dto.TurmaUpdateRequestDTO;
import com.example.WEG_Selection.turma.model.enums.Status;
import com.example.WEG_Selection.turma.model.enums.Turno;
import com.example.WEG_Selection.turma.service.TurmaService;
import com.example.WEG_Selection.usuario.model.Usuario;
import com.example.WEG_Selection.usuario.model.enums.Role;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Contrato HTTP das rotas de detalhe, atualização e aprendizes de {@code /api/v1/turmas},
 * com a cadeia de segurança real. O serviço é dublê.
 */
@WebMvcTest(TurmaController.class)
@Import(SegurancaApiTestConfig.class)
@DisplayName("Turmas · /api/v1/turmas/{id}")
class TurmaContratoControllerTest extends ApiWebMvcTestBase {

    private static final String TURMA = "/api/v1/turmas/{id}";

    @MockitoBean
    private TurmaService turmaService;

    @BeforeEach
    void autenticarAdministrador() {
        autenticarComo(Role.ADMINISTRADOR);
    }

    private static TurmaResumo turma(String codigo) {
        return TurmaResumo.builder()
                .id(1L)
                .codigo(codigo)
                .ano(2026)
                .status(Status.ATIVA)
                .turno(Turno.PRIMEIRO_TURNO)
                .build();
    }

    @Test
    @DisplayName("CT-TUR-01 · GET /api/v1/turmas/{id} existente → 200")
    void deveRetornar200QuandoTurmaExistir() throws Exception {
        // Dado
        when(turmaService.findById(any(Usuario.class), eq(1L))).thenReturn(turma("FIC-80"));

        // Quando / Então
        mockMvc.perform(comToken(get(TURMA, 1L)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.codigo").value("FIC-80"))
                .andExpect(jsonPath("$.status").value("ATIVA"));
    }

    @Test
    @DisplayName("CT-TUR-01 · GET /api/v1/turmas/{id} inexistente → 404 problem+json")
    void deveRetornar404QuandoTurmaNaoExistir() throws Exception {
        when(turmaService.findById(any(Usuario.class), eq(999L)))
                .thenThrow(new RecursoNaoEncontradoException("Turma não encontrada"));

        mockMvc.perform(comToken(get(TURMA, 999L)))
                .andExpect(problemaJson(HttpStatus.NOT_FOUND));
    }

    @Test
    @DisplayName("CT-TUR-02 · PATCH /api/v1/turmas/{id} com dados válidos → 200")
    void deveRetornar200QuandoAtualizarTurma() throws Exception {
        // Dado
        when(turmaService.partialUpdate(any(Usuario.class), eq(1L), any(TurmaUpdateRequestDTO.class)))
                .thenReturn(turma("FIC-81"));

        // Quando / Então
        mockMvc.perform(comJson(patch(TURMA, 1L), """
                        {"status": "ATIVA", "dataFim": "2027-12-18"}
                        """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.codigo").value("FIC-81"));
    }

    @Test
    @DisplayName("CT-TUR-03 · GET /api/v1/turmas/{id}/aprendizes → 200 com a lista")
    void deveRetornar200ComAprendizesDaTurma() throws Exception {
        // Dado
        when(turmaService.findAprendizesByTurmaId(any(Usuario.class), eq(1L)))
                .thenReturn(List.of(new AprendizInTurmaDTO(7L, "FIC-TUR-01", "Aprendiz Fictício")));

        // Quando / Então
        mockMvc.perform(comToken(get(TURMA + "/aprendizes", 1L)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(7))
                .andExpect(jsonPath("$[0].matricula").value("FIC-TUR-01"))
                .andExpect(jsonPath("$[0].nome").value("Aprendiz Fictício"));
    }
}
