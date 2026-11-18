package com.example.WEG_Selection.usuario.controller;

import com.example.WEG_Selection.compartilhado.NaoConformidade;
import com.example.WEG_Selection.compartilhado.exception.RecursoNaoEncontradoException;
import com.example.WEG_Selection.compartilhado.security.ApiWebMvcTestBase;
import com.example.WEG_Selection.compartilhado.security.SegurancaApiTestConfig;
import com.example.WEG_Selection.usuario.dto.UsuarioPermissoesResponseDTO;
import com.example.WEG_Selection.usuario.dto.UsuarioResponseDTO;
import com.example.WEG_Selection.usuario.model.enums.Role;
import com.example.WEG_Selection.usuario.service.UsuarioService;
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

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Contrato HTTP de {@code /usuarios} (spec 000, RF02): Bean Validation do cadastro,
 * não exposição de senha (LGPD) e controle de acesso pela permissão
 * {@code USUARIO_GERENCIAR} (RF02-A8). Usa {@link WithMockUser} para simular cada conjunto
 * de permissões sem depender de token.
 */
@WebMvcTest(UsuarioController.class)
@Import(SegurancaApiTestConfig.class)
@DisplayName("Usuários · /usuarios")
class UsuarioControllerTest extends ApiWebMvcTestBase {

    private static final String USUARIOS = "/usuarios";
    private static final String GERENCIAR = "USUARIO_GERENCIAR";
    /** Permissões de um Coordenador: não inclui USUARIO_GERENCIAR. */
    private static final String SEM_GERENCIAR = "APRENDIZ_VISUALIZAR";

    @MockitoBean
    private UsuarioService usuarioService;

    private static UsuarioResponseDTO usuario(long id, Role perfil) {
        return UsuarioResponseDTO.builder()
                .id(id)
                .nome("Colaborador Fictício")
                .email("colaborador@ficticio.test")
                .matricula("FIC-0042")
                .ativo(true)
                .role(perfil)
                .build();
    }

    private static Map<String, Object> camposValidos() {
        Map<String, Object> campos = new LinkedHashMap<>();
        campos.put("nome", "Colaborador Fictício");
        campos.put("email", "colaborador@ficticio.test");
        campos.put("senha", "senha-ficticia-de-teste");
        campos.put("matricula", "FIC-0042");
        campos.put("telefone", "47 90000-0000");
        campos.put("role", "COORDENADOR");
        return campos;
    }

    private static String json(Map<String, Object> campos) {
        return campos.entrySet().stream()
                .map(campo -> "\"" + campo.getKey() + "\": "
                        + (campo.getValue() == null ? "null" : "\"" + campo.getValue() + "\""))
                .collect(Collectors.joining(", ", "{", "}"));
    }

    @Test
    @WithMockUser(authorities = GERENCIAR)
    @DisplayName("CT-USU-01 · GET /usuarios?page=0&size=10 → 200 sem expor senha (RF01-A5)")
    void deveRetornar200SemSenhaQuandoListarUsuarios() throws Exception {
        when(usuarioService.findAll(any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(usuario(1L, Role.COORDENADOR)), PageRequest.of(0, 10), 1));

        mockMvc.perform(get(USUARIOS).param("page", "0").param("size", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].email").value("colaborador@ficticio.test"))
                .andExpect(jsonPath("$.content[0].senha").doesNotExist())
                .andExpect(jsonPath("$.content[0].senhaHash").doesNotExist());
    }

    @Test
    @WithMockUser(authorities = GERENCIAR)
    @DisplayName("CT-USU-02 · GET /usuarios/{id} existente → 200 sem senha")
    void deveRetornar200QuandoUsuarioExistir() throws Exception {
        when(usuarioService.findById(1L)).thenReturn(usuario(1L, Role.COORDENADOR));

        mockMvc.perform(get(USUARIOS + "/{id}", 1L))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("COORDENADOR"))
                .andExpect(jsonPath("$.senhaHash").doesNotExist());
    }

    @Test
    @WithMockUser(authorities = GERENCIAR)
    @DisplayName("CT-USU-03 · GET /usuarios/{id} inexistente → 404 problem+json")
    void deveRetornar404QuandoUsuarioNaoExistir() throws Exception {
        when(usuarioService.findById(999L)).thenThrow(new RecursoNaoEncontradoException("Usuário não encontrado"));

        mockMvc.perform(get(USUARIOS + "/{id}", 999L))
                .andExpect(problemaJson(HttpStatus.NOT_FOUND));
    }

    @Test
    @WithMockUser(authorities = GERENCIAR)
    @DisplayName("CT-USU-04 · GET /usuarios/{id}/permissoes → 200 com perfil e escopo (RF02-A4)")
    void deveRetornar200QuandoConsultarPermissoesDoUsuario() throws Exception {
        when(usuarioService.findPermissoesByUsuarioId(1L))
                .thenReturn(new UsuarioPermissoesResponseDTO(1L, "Colaborador Fictício", Role.COORDENADOR, 3L, Set.of(10L)));

        mockMvc.perform(get(USUARIOS + "/{id}/permissoes", 1L))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("COORDENADOR"))
                .andExpect(jsonPath("$.unidadeId").value(3))
                .andExpect(jsonPath("$.turmasIds[0]").value(10));
    }

    @Test
    @WithMockUser(authorities = GERENCIAR)
    @DisplayName("CT-USU-05 · POST /usuarios válido por quem tem USUARIO_GERENCIAR → 201 sem senha (RF02-A2)")
    void deveRetornar201QuandoUsuarioForValido() throws Exception {
        when(usuarioService.create(any())).thenReturn(usuario(42L, Role.COORDENADOR));

        mockMvc.perform(post(USUARIOS).contentType(MediaType.APPLICATION_JSON).content(json(camposValidos())))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(42))
                .andExpect(jsonPath("$.senha").doesNotExist());
    }

    @Test
    @WithMockUser(authorities = GERENCIAR)
    @DisplayName("CT-USU-06 · POST /usuarios com e-mail em formato inválido → 400")
    void deveRetornar400QuandoEmailForInvalido() throws Exception {
        Map<String, Object> campos = camposValidos();
        campos.put("email", "email-sem-arroba");

        mockMvc.perform(post(USUARIOS).contentType(MediaType.APPLICATION_JSON).content(json(campos)))
                .andExpect(problemaJson(HttpStatus.BAD_REQUEST));

        verify(usuarioService, never()).create(any());
    }

    @ParameterizedTest(name = "CT-USU-07 · POST /usuarios sem o campo obrigatório {0} → 400")
    @ValueSource(strings = {"nome", "email", "senha", "matricula", "telefone", "role"})
    @WithMockUser(authorities = GERENCIAR)
    void deveRetornar400QuandoCampoObrigatorioForNulo(String campoObrigatorio) throws Exception {
        Map<String, Object> campos = camposValidos();
        campos.put(campoObrigatorio, null);

        mockMvc.perform(post(USUARIOS).contentType(MediaType.APPLICATION_JSON).content(json(campos)))
                .andExpect(problemaJson(HttpStatus.BAD_REQUEST));

        verify(usuarioService, never()).create(any());
    }

    @Test
    @WithMockUser(authorities = GERENCIAR)
    @DisplayName("CT-USU-08 · POST /usuarios com role inexistente (SUPERUSUARIO) → 400")
    void deveRetornar400QuandoPerfilNaoExistir() throws Exception {
        Map<String, Object> campos = camposValidos();
        campos.put("role", "SUPERUSUARIO");

        mockMvc.perform(post(USUARIOS).contentType(MediaType.APPLICATION_JSON).content(json(campos)))
                .andExpect(status().isBadRequest());

        verify(usuarioService, never()).create(any());
    }

    @Test
    @WithMockUser(authorities = GERENCIAR)
    @DisplayName("CT-USU-09 · DELETE /usuarios/{id} por quem tem USUARIO_GERENCIAR → 204 sem corpo")
    void deveRetornar204QuandoExcluirUsuario() throws Exception {
        mockMvc.perform(delete(USUARIOS + "/{id}", 7L))
                .andExpect(status().isNoContent())
                .andExpect(content().string(""));

        verify(usuarioService).delete(7L);
    }

    @Test
    @NaoConformidade("NC-03")
    @WithMockUser(authorities = SEM_GERENCIAR)
    @DisplayName("CT-USU-10 · [NC-03] POST /usuarios criando ADMINISTRADOR sem USUARIO_GERENCIAR → 403 (RF02-A8)")
    void deveRetornar403QuandoUsuarioSemPermissaoCriarAdministrador() throws Exception {
        Map<String, Object> campos = camposValidos();
        campos.put("role", "ADMINISTRADOR");
        when(usuarioService.create(any())).thenReturn(usuario(43L, Role.ADMINISTRADOR));

        mockMvc.perform(post(USUARIOS).contentType(MediaType.APPLICATION_JSON).content(json(campos)))
                .andExpect(problemaJson(HttpStatus.FORBIDDEN));
    }

    @Test
    @NaoConformidade("NC-03")
    @WithMockUser(authorities = SEM_GERENCIAR)
    @DisplayName("CT-USU-11 · [NC-03] PATCH /usuarios/{id} promovendo a ADMINISTRADOR sem USUARIO_GERENCIAR → 403 (RF02-A5)")
    void deveRetornar403QuandoUsuarioSemPermissaoAlterarPerfil() throws Exception {
        when(usuarioService.partialUpdate(eq(1000L), any())).thenReturn(usuario(1000L, Role.ADMINISTRADOR));

        mockMvc.perform(patch(USUARIOS + "/{id}", 1000L).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"role\": \"ADMINISTRADOR\"}"))
                .andExpect(problemaJson(HttpStatus.FORBIDDEN));
    }

    @Test
    @NaoConformidade("NC-03")
    @WithMockUser(authorities = SEM_GERENCIAR)
    @DisplayName("CT-USU-12 · [NC-03] DELETE /usuarios/{id} sem USUARIO_GERENCIAR → 403")
    void deveRetornar403QuandoUsuarioSemPermissaoExcluir() throws Exception {
        mockMvc.perform(delete(USUARIOS + "/{id}", 7L))
                .andExpect(problemaJson(HttpStatus.FORBIDDEN));
    }

    @Test
    @NaoConformidade("NC-07")
    @WithMockUser(authorities = GERENCIAR)
    @DisplayName("CT-USU-13 · [NC-07] PUT /usuarios/{id} com e-mail em formato inválido → 400")
    void deveRetornar400QuandoAtualizarComEmailInvalido() throws Exception {
        when(usuarioService.fullUpdate(eq(1L), any())).thenReturn(usuario(1L, Role.COORDENADOR));

        mockMvc.perform(put(USUARIOS + "/{id}", 1L).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nome\": \"Colaborador\", \"email\": \"email-sem-arroba\", \"role\": \"COORDENADOR\"}"))
                .andExpect(problemaJson(HttpStatus.BAD_REQUEST));
    }

    @Test
    @DisplayName("CT-USU-14 · GET /usuarios sem token → 401 problem+json")
    void deveRetornar401QuandoNaoHouverToken() throws Exception {
        mockMvc.perform(get(USUARIOS))
                .andExpect(problemaJson(HttpStatus.UNAUTHORIZED));
    }
}
