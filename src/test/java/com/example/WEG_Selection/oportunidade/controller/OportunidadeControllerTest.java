package com.example.WEG_Selection.oportunidade.controller;

import com.example.WEG_Selection.compartilhado.NaoConformidade;
import com.example.WEG_Selection.compartilhado.exception.RecursoNaoEncontradoException;
import com.example.WEG_Selection.compartilhado.security.ApiWebMvcTestBase;
import com.example.WEG_Selection.compartilhado.security.SegurancaApiTestConfig;
import com.example.WEG_Selection.oportunidade.dto.OportunidadeResponseDTO;
import com.example.WEG_Selection.oportunidade.model.enums.StatusOportunidade;
import com.example.WEG_Selection.oportunidade.model.enums.TurnoOportunidade;
import com.example.WEG_Selection.oportunidade.service.OportunidadeService;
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
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.time.LocalDate;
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
 * Contrato HTTP de {@code /oportunidades} (spec 003: RF08 cadastro, RF09 validação,
 * RF10 consulta), incluindo filtros por query param, formatos inválidos e valor-limite
 * de {@code quantidadeVagas}.
 */
@WebMvcTest(OportunidadeController.class)
@Import(SegurancaApiTestConfig.class)
@DisplayName("Oportunidades · /oportunidades")
class OportunidadeControllerTest extends ApiWebMvcTestBase {

    private static final String OPORTUNIDADES = "/oportunidades";

    @MockitoBean
    private OportunidadeService oportunidadeService;

    @BeforeEach
    void autenticarAutorDoProcesso() {
        autenticarComo(Role.AUTOR_PROCESSO);
    }

    private static OportunidadeResponseDTO oportunidade(long id, String titulo) {
        return OportunidadeResponseDTO.builder()
                .id(id)
                .titulo(titulo)
                .quantidadeVagas(2)
                .area("Manutenção")
                .localTrabalho("Parque Fabril Fictício")
                .turno(TurnoOportunidade.PRIMEIRO_TURNO)
                .dataRecebimento(LocalDate.of(2026, 11, 10))
                .prazoIndicacao(LocalDate.of(2026, 12, 10))
                .statusOportunidade(StatusOportunidade.ABERTA)
                .build();
    }

    /** Corpo válido; cada teste troca um único campo (particionamento de equivalência). */
    private static String corpo(String titulo, String vagas, String turno, String dataRecebimento) {
        return """
                {"titulo": %s, "descricao": "Vaga fictícia", "quantidadeVagas": %s,
                 "area": "Manutenção", "localTrabalho": "Parque Fabril Fictício", "turno": %s,
                 "dataRecebimento": %s, "prazoIndicacao": "2026-12-10", "statusOportunidade": "ABERTA"}
                """.formatted(titulo, vagas, turno, dataRecebimento);
    }

    private static String corpoValido() {
        return corpo("\"Aprendiz de Manutenção Elétrica\"", "2", "\"PRIMEIRO_TURNO\"", "\"2026-11-10\"");
    }

    @Test
    @DisplayName("CT-OPO-01 · GET /oportunidades?termo&local&status&area&page&size → 200 e repassa os filtros")
    void deveRetornar200EAplicarFiltrosQuandoListarOportunidades() throws Exception {
        when(oportunidadeService.buscar(any(), any(), any(), any(), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(oportunidade(1L, "Aprendiz de Solda")), PageRequest.of(0, 10), 1));

        mockMvc.perform(comToken(get(OPORTUNIDADES)
                        .param("termo", "solda")
                        .param("local", "Fabril")
                        .param("status", "ABERTA")
                        .param("area", "Manutenção")
                        .param("page", "0")
                        .param("size", "10")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].titulo").value("Aprendiz de Solda"))
                .andExpect(jsonPath("$.content[0].statusOportunidade").value("ABERTA"));

        verify(oportunidadeService).buscar(eq("solda"), eq("Fabril"), eq("ABERTA"), eq("Manutenção"), any(Pageable.class));
    }

    @Test
    @DisplayName("CT-OPO-02 · GET /oportunidades/{id} existente → 200 (RF10-A2)")
    void deveRetornar200QuandoOportunidadeExistir() throws Exception {
        when(oportunidadeService.findById(1L)).thenReturn(oportunidade(1L, "Aprendiz de Solda"));

        mockMvc.perform(comToken(get(OPORTUNIDADES + "/{id}", 1L)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.turno").value("PRIMEIRO_TURNO"))
                .andExpect(jsonPath("$.prazoIndicacao").value("2026-12-10"));
    }

    @Test
    @DisplayName("CT-OPO-03 · GET /oportunidades/{id} inexistente → 404 problem+json")
    void deveRetornar404QuandoOportunidadeNaoExistir() throws Exception {
        when(oportunidadeService.findById(999L)).thenThrow(new RecursoNaoEncontradoException("Oportunidade não encontrada"));

        mockMvc.perform(comToken(get(OPORTUNIDADES + "/{id}", 999L)))
                .andExpect(problemaJson(HttpStatus.NOT_FOUND));
    }

    @Test
    @DisplayName("CT-OPO-04 · POST /oportunidades válido → 201 (RF08-A1)")
    void deveRetornar201QuandoOportunidadeForValida() throws Exception {
        when(oportunidadeService.create(any())).thenReturn(oportunidade(10L, "Aprendiz de Manutenção Elétrica"));

        mockMvc.perform(comJson(post(OPORTUNIDADES), corpoValido()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(10))
                .andExpect(jsonPath("$.quantidadeVagas").value(2));
    }

    @ParameterizedTest(name = "CT-OPO-05 · POST /oportunidades com titulo = {0} → 400")
    @ValueSource(strings = {"null", "\"\"", "\"   \""})
    void deveRetornar400QuandoTituloForNuloOuVazio(String tituloInvalido) throws Exception {
        mockMvc.perform(comJson(post(OPORTUNIDADES), corpo(tituloInvalido, "2", "\"PRIMEIRO_TURNO\"", "\"2026-11-10\"")))
                .andExpect(problemaJson(HttpStatus.BAD_REQUEST))
                .andExpect(jsonPath("$.detail").value("O título é obrigatório"));

        verify(oportunidadeService, never()).create(any());
    }

    @Test
    @DisplayName("CT-OPO-06 · POST /oportunidades com título de 200 caracteres (limite) → 201")
    void deveAceitarTituloNoLimiteDe200Caracteres() throws Exception {
        when(oportunidadeService.create(any())).thenReturn(oportunidade(11L, texto(200)));

        mockMvc.perform(comJson(post(OPORTUNIDADES), corpo("\"" + texto(200) + "\"", "2", "\"PRIMEIRO_TURNO\"", "\"2026-11-10\"")))
                .andExpect(status().isCreated());
    }

    @Test
    @DisplayName("CT-OPO-07 · POST /oportunidades com título de 201 caracteres (limite + 1) → 400")
    void deveRetornar400QuandoTituloUltrapassar200Caracteres() throws Exception {
        mockMvc.perform(comJson(post(OPORTUNIDADES), corpo("\"" + texto(201) + "\"", "2", "\"PRIMEIRO_TURNO\"", "\"2026-11-10\"")))
                .andExpect(problemaJson(HttpStatus.BAD_REQUEST));

        verify(oportunidadeService, never()).create(any());
    }

    @Test
    @DisplayName("CT-OPO-08 · POST /oportunidades com data em formato inválido (31/12/2026) → 400")
    void deveRetornar400QuandoDataEstiverEmFormatoInvalido() throws Exception {
        mockMvc.perform(comJson(post(OPORTUNIDADES), corpo("\"Vaga\"", "2", "\"PRIMEIRO_TURNO\"", "\"31/12/2026\"")))
                .andExpect(status().isBadRequest());

        verify(oportunidadeService, never()).create(any());
    }

    @Test
    @DisplayName("CT-OPO-09 · POST /oportunidades com turno fora do enum (NOITE) → 400")
    void deveRetornar400QuandoTurnoForInvalido() throws Exception {
        mockMvc.perform(comJson(post(OPORTUNIDADES), corpo("\"Vaga\"", "2", "\"NOITE\"", "\"2026-11-10\"")))
                .andExpect(status().isBadRequest());

        verify(oportunidadeService, never()).create(any());
    }

    @Test
    @DisplayName("CT-OPO-10 · POST /oportunidades com quantidadeVagas = 1 (limite inferior válido) → 201")
    void deveAceitarQuantidadeDeVagasNoLimiteInferior() throws Exception {
        when(oportunidadeService.create(any())).thenReturn(oportunidade(12L, "Vaga Única"));

        mockMvc.perform(comJson(post(OPORTUNIDADES), corpo("\"Vaga Única\"", "1", "\"PRIMEIRO_TURNO\"", "\"2026-11-10\"")))
                .andExpect(status().isCreated());
    }

    @ParameterizedTest(name = "CT-OPO-11 · [NC-07] POST /oportunidades com quantidadeVagas = {0} → 400 (RF08-A1: vagas ≥ 1)")
    @ValueSource(strings = {"0", "-1"})
    @NaoConformidade("NC-07")
    void deveRetornar400QuandoQuantidadeDeVagasForMenorQueUm(String vagas) throws Exception {
        when(oportunidadeService.create(any())).thenReturn(oportunidade(13L, "Vaga Zero"));

        mockMvc.perform(comJson(post(OPORTUNIDADES), corpo("\"Vaga Zero\"", vagas, "\"PRIMEIRO_TURNO\"", "\"2026-11-10\"")))
                .andExpect(problemaJson(HttpStatus.BAD_REQUEST));
    }

    @Test
    @DisplayName("CT-OPO-12 · PUT /oportunidades/{id} válido → 200")
    void deveRetornar200QuandoAtualizarOportunidade() throws Exception {
        when(oportunidadeService.update(eq(1L), any())).thenReturn(oportunidade(1L, "Título Revisado"));

        mockMvc.perform(comJson(put(OPORTUNIDADES + "/{id}", 1L), corpoValido()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.titulo").value("Título Revisado"));
    }

    @Test
    @DisplayName("CT-OPO-13 · PUT /oportunidades/{id} inexistente → 404 problem+json")
    void deveRetornar404QuandoAtualizarOportunidadeInexistente() throws Exception {
        when(oportunidadeService.update(eq(999L), any()))
                .thenThrow(new RecursoNaoEncontradoException("Oportunidade não encontrada"));

        mockMvc.perform(comJson(put(OPORTUNIDADES + "/{id}", 999L), corpoValido()))
                .andExpect(problemaJson(HttpStatus.NOT_FOUND));
    }

    @Test
    @NaoConformidade("NC-03")
    @WithMockUser(authorities = {"OPORTUNIDADE_VISUALIZAR", "INDICACAO_CRIAR"})
    @DisplayName("CT-OPO-14 · [NC-03] POST /oportunidades por Coordenador (sem OPORTUNIDADE_CRIAR) → 403")
    void deveRetornar403QuandoUsuarioNaoTiverPermissaoDeCriarOportunidade() throws Exception {
        when(oportunidadeService.create(any())).thenReturn(oportunidade(14L, "Criada sem permissão"));

        mockMvc.perform(post(OPORTUNIDADES).contentType(MediaType.APPLICATION_JSON).content(corpoValido()))
                .andExpect(problemaJson(HttpStatus.FORBIDDEN));
    }

    @Test
    @DisplayName("CT-OPO-15 · GET /oportunidades sem token → 401 problem+json")
    void deveRetornar401QuandoNaoHouverToken() throws Exception {
        mockMvc.perform(get(OPORTUNIDADES))
                .andExpect(problemaJson(HttpStatus.UNAUTHORIZED));
    }
}
