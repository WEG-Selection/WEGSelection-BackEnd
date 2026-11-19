package com.example.WEG_Selection.compartilhado.security;

import com.example.WEG_Selection.auth.service.JwtService;
import com.example.WEG_Selection.auth.service.TokenRevogacaoService;
import com.example.WEG_Selection.usuario.model.Usuario;
import com.example.WEG_Selection.usuario.model.enums.Role;
import com.example.WEG_Selection.usuario.repository.UsuarioRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultMatcher;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.util.List;
import java.util.Optional;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Base dos testes de contrato HTTP dos controllers ({@code @WebMvcTest}).
 *
 * <p>Concentra o que todo teste de controller precisa, para não duplicar código:
 * o {@link MockMvc}, os dublês do {@link JwtService} e do {@link UsuarioRepository}
 * (usados pelo filtro JWT real), a autenticação de um usuário fictício por perfil e as
 * asserções do formato de erro {@code application/problem+json} (RFC 9457).</p>
 *
 * <p>Uso: anotar a subclasse com {@code @WebMvcTest(XController.class)} e
 * {@code @Import(SegurancaApiTestConfig.class)}, chamar {@link #autenticarComo(Role)} no
 * {@code @BeforeEach} e montar as requisições com {@link #comToken} / {@link #comJson}.</p>
 */
public abstract class ApiWebMvcTestBase {

    @Autowired
    protected MockMvc mockMvc;

    @MockitoBean
    protected JwtService jwtService;

    @MockitoBean
    protected UsuarioRepository usuarioRepository;

    @MockitoBean
    protected TokenRevogacaoService tokenRevogacaoService;

    /** Cabeçalho {@code Authorization} do usuário autenticado no teste atual. */
    protected String tokenAtual;

    /**
     * Autentica, pelo filtro JWT real, um usuário fictício e ativo com o perfil informado.
     *
     * @param perfil perfil do usuário (as permissões vêm da {@code MatrizPermissoes})
     * @return o valor do cabeçalho {@code Authorization} ({@code Bearer ...})
     */
    protected String autenticarComo(Role perfil) {
        long id = 1000L + perfil.ordinal();
        String token = "token-ficticio-" + perfil.name().toLowerCase();

        when(jwtService.extrairUsuarioId(token)).thenReturn(id);
        when(usuarioRepository.findById(id)).thenReturn(Optional.of(usuarioFicticio(id, perfil)));

        tokenAtual = "Bearer " + token;
        return tokenAtual;
    }

    /**
     * Cria um usuário fictício ativo (sem dados reais).
     *
     * @param id identificador
     * @param perfil perfil do usuário
     * @return usuário pronto para ser devolvido pelo dublê do repositório
     */
    protected static Usuario usuarioFicticio(long id, Role perfil) {
        Usuario usuario = new Usuario();
        usuario.setId(id);
        usuario.setNome("Usuário Fictício " + perfil.name());
        usuario.setEmail(perfil.name().toLowerCase() + "@ficticio.test");
        usuario.setRole(perfil);
        usuario.setAtivo(true);
        return usuario;
    }

    /**
     * Acrescenta o token do usuário autenticado à requisição.
     *
     * @param requisicao requisição em construção
     * @return a mesma requisição com o cabeçalho {@code Authorization}
     */
    protected MockHttpServletRequestBuilder comToken(MockHttpServletRequestBuilder requisicao) {
        return requisicao.header(HttpHeaders.AUTHORIZATION, tokenAtual);
    }

    /**
     * Acrescenta o token e um corpo JSON à requisição.
     *
     * @param requisicao requisição em construção
     * @param corpo corpo JSON enviado
     * @return a requisição pronta para o {@code perform}
     */
    protected MockHttpServletRequestBuilder comJson(MockHttpServletRequestBuilder requisicao, String corpo) {
        return comToken(requisicao).contentType(MediaType.APPLICATION_JSON).content(corpo);
    }

    /**
     * Texto com o tamanho exato pedido, para os testes de valor-limite.
     *
     * @param tamanho quantidade de caracteres
     * @return texto com {@code tamanho} caracteres
     */
    protected static String texto(int tamanho) {
        return "a".repeat(tamanho);
    }

    /**
     * Verifica uma resposta de erro no contrato da API: status esperado, corpo
     * {@code application/problem+json} com {@code status} e {@code title}, e nenhum
     * vestígio de stack trace ou classe interna (OWASP API8, constituição regra 4).
     *
     * @param esperado status HTTP esperado
     * @return o conjunto de asserções
     */
    protected static ResultMatcher problemaJson(HttpStatus esperado) {
        List<ResultMatcher> verificacoes = List.of(
                status().is(esperado.value()),
                content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON),
                jsonPath("$.status").value(esperado.value()),
                jsonPath("$.title").isNotEmpty(),
                jsonPath("$.trace").doesNotExist(),
                jsonPath("$.exception").doesNotExist(),
                content().string(not(containsString("at com.example"))),
                content().string(not(containsString("Exception"))));

        return resultado -> {
            for (ResultMatcher verificacao : verificacoes) {
                verificacao.match(resultado);
            }
        };
    }
}
