package com.example.WEG_Selection.usuario.controller;

import com.example.WEG_Selection.compartilhado.exception.RecursoNaoEncontradoException;
import com.example.WEG_Selection.compartilhado.exception.RequisicaoInvalidaException;
import com.example.WEG_Selection.compartilhado.security.ApiWebMvcTestBase;
import com.example.WEG_Selection.compartilhado.security.SegurancaApiTestConfig;
import com.example.WEG_Selection.usuario.dto.UsuarioResponseDTO;
import com.example.WEG_Selection.usuario.model.enums.Role;
import com.example.WEG_Selection.usuario.service.FotoUsuarioService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.ResultActions;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Contrato HTTP de {@code POST /api/v1/usuarios/{id}/foto}: sucesso, erros de validação,
 * permissão {@code USUARIO_GERENCIAR} e usuário inexistente. O serviço é dublê.
 */
@WebMvcTest(UsuarioFotoController.class)
@Import(SegurancaApiTestConfig.class)
@DisplayName("Usuários · /api/v1/usuarios/{id}/foto")
class UsuarioFotoControllerTest extends ApiWebMvcTestBase {

    private static final String FOTO = "/api/v1/usuarios/{id}/foto";

    @MockitoBean
    private FotoUsuarioService fotoUsuarioService;

    private static MockMultipartFile arquivoJpg() {
        byte[] cabecalhoJpg = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0};
        return new MockMultipartFile("arquivo", "foto-ficticia.jpg", "image/jpeg", cabecalhoJpg);
    }

    private ResultActions enviarFoto(long id) throws Exception {
        return mockMvc.perform(multipart(FOTO, id)
                .file(arquivoJpg())
                .header(HttpHeaders.AUTHORIZATION, tokenAtual));
    }

    @Test
    @DisplayName("CT-FOT-01 · POST /api/v1/usuarios/{id}/foto com JPG válido → 200 com fotoUrl")
    void deveRetornar200QuandoFotoForValida() throws Exception {
        // Dado
        autenticarComo(Role.ADMINISTRADOR);
        UsuarioResponseDTO resposta = UsuarioResponseDTO.builder()
                .id(1L)
                .fotoUrl("/uploads/usuarios/usuario-1-ficticio.jpg")
                .build();
        when(fotoUsuarioService.salvarFoto(eq(1L), any())).thenReturn(resposta);

        // Quando / Então
        enviarFoto(1L)
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.fotoUrl").value("/uploads/usuarios/usuario-1-ficticio.jpg"));
    }

    @Test
    @DisplayName("CT-FOT-02 · POST /api/v1/usuarios/{id}/foto acima de 5 MB → 400 problem+json")
    void deveRetornar400QuandoFotoUltrapassarLimite() throws Exception {
        autenticarComo(Role.ADMINISTRADOR);
        when(fotoUsuarioService.salvarFoto(eq(1L), any()))
                .thenThrow(new RequisicaoInvalidaException("A foto deve ter no máximo 5 MB."));

        enviarFoto(1L)
                .andExpect(problemaJson(HttpStatus.BAD_REQUEST))
                .andExpect(jsonPath("$.detail").value("A foto deve ter no máximo 5 MB."));
    }

    @Test
    @DisplayName("CT-FOT-03 · POST /api/v1/usuarios/{id}/foto com tipo não aceito → 400 problem+json")
    void deveRetornar400QuandoFormatoNaoForAceito() throws Exception {
        autenticarComo(Role.ADMINISTRADOR);
        when(fotoUsuarioService.salvarFoto(eq(1L), any()))
                .thenThrow(new RequisicaoInvalidaException("Formato não aceito. Envie uma imagem JPG, PNG ou WEBP."));

        enviarFoto(1L)
                .andExpect(problemaJson(HttpStatus.BAD_REQUEST));
    }

    @Test
    @DisplayName("CT-FOT-04 · POST /api/v1/usuarios/{id}/foto sem USUARIO_GERENCIAR → 403 (RF02-A8)")
    void deveRetornar403QuandoFaltarPermissao() throws Exception {
        // Dado
        autenticarComo(Role.COORDENADOR);

        // Quando / Então
        enviarFoto(1L)
                .andExpect(status().isForbidden())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));
        verify(fotoUsuarioService, never()).salvarFoto(any(), any());
    }

    @Test
    @DisplayName("CT-FOT-05 · POST /api/v1/usuarios/{id}/foto de usuário inexistente → 404 problem+json")
    void deveRetornar404QuandoUsuarioNaoExistir() throws Exception {
        autenticarComo(Role.ADMINISTRADOR);
        when(fotoUsuarioService.salvarFoto(eq(999L), any()))
                .thenThrow(new RecursoNaoEncontradoException("Usuário não encontrado com id: 999"));

        enviarFoto(999L)
                .andExpect(problemaJson(HttpStatus.NOT_FOUND));
    }
}
