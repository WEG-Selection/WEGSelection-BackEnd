package com.example.WEG_Selection;

import com.example.WEG_Selection.compartilhado.NaoConformidade;
import com.example.WEG_Selection.compartilhado.security.ApiWebMvcTestBase;
import com.example.WEG_Selection.compartilhado.security.SegurancaApiTestConfig;
import com.example.WEG_Selection.entrevista.controller.EntrevistaController;
import com.example.WEG_Selection.entrevista.dto.EntrevistaResponseDTO;
import com.example.WEG_Selection.entrevista.service.EntrevistaService;
import com.example.WEG_Selection.oportunidade.controller.OportunidadeController;
import com.example.WEG_Selection.oportunidade.dto.OportunidadeResponseDTO;
import com.example.WEG_Selection.oportunidade.service.OportunidadeService;
import com.example.WEG_Selection.usuario.controller.UsuarioController;
import com.example.WEG_Selection.usuario.dto.UsuarioResponseDTO;
import com.example.WEG_Selection.usuario.model.enums.Role;
import com.example.WEG_Selection.usuario.service.UsuarioService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Verifica o cabeçalho {@code Location} nas respostas {@code 201} (RFC 9110, seção 15.3.2).
 * Os casos reproduzem a NC-09 e ficam fora do gate até o defeito ser corrigido.
 */
@WebMvcTest({OportunidadeController.class, UsuarioController.class, EntrevistaController.class})
@Import(SegurancaApiTestConfig.class)
@DisplayName("Contrato HTTP · cabeçalho Location em 201")
class CabecalhoLocationContratoTest extends ApiWebMvcTestBase {

    @MockitoBean
    private OportunidadeService oportunidadeService;

    @MockitoBean
    private UsuarioService usuarioService;

    @MockitoBean
    private EntrevistaService entrevistaService;

    @BeforeEach
    void autenticarAdministrador() {
        autenticarComo(Role.ADMINISTRADOR);
    }

    @Test
    @NaoConformidade("NC-09")
    @DisplayName("CT-HDR-01 · [NC-09] POST /oportunidades → 201 com Location")
    void deveInformarLocationQuandoCriarOportunidade() throws Exception {
        // Dado
        when(oportunidadeService.create(any()))
                .thenReturn(OportunidadeResponseDTO.builder().id(1L).titulo("Vaga Fictícia").build());

        // Quando / Então
        mockMvc.perform(comJson(post("/oportunidades"), """
                        {"titulo": "Vaga Fictícia", "quantidadeVagas": 1}
                        """))
                .andExpect(status().isCreated())
                .andExpect(header().exists(HttpHeaders.LOCATION));
    }

    @Test
    @NaoConformidade("NC-09")
    @DisplayName("CT-HDR-02 · [NC-09] POST /usuarios → 201 com Location")
    void deveInformarLocationQuandoCriarUsuario() throws Exception {
        // Dado
        when(usuarioService.create(any()))
                .thenReturn(UsuarioResponseDTO.builder().id(1L).nome("Usuário Fictício").build());

        // Quando / Então
        mockMvc.perform(comJson(post("/usuarios"), """
                        {"nome": "Usuário Fictício", "email": "usuario@ficticio.test",
                         "senha": "senha-ficticia", "matricula": "FIC-HDR",
                         "telefone": "47 90000-0000", "role": "COORDENADOR"}
                        """))
                .andExpect(status().isCreated())
                .andExpect(header().exists(HttpHeaders.LOCATION));
    }

    @Test
    @NaoConformidade("NC-09")
    @DisplayName("CT-HDR-03 · [NC-09] POST /entrevistas → 201 com Location")
    void deveInformarLocationQuandoCriarEntrevista() throws Exception {
        // Dado
        when(entrevistaService.create(any()))
                .thenReturn(EntrevistaResponseDTO.builder().id(1L).indicacaoId(1L).build());

        // Quando / Então
        mockMvc.perform(comJson(post("/entrevistas"), """
                        {"indicacaoId": 1, "localEntrevista": "Sala Fictícia"}
                        """))
                .andExpect(status().isCreated())
                .andExpect(header().exists(HttpHeaders.LOCATION));
    }
}
