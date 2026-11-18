package com.example.WEG_Selection.compartilhado.exception;

import com.example.WEG_Selection.alocacao.model.enums.StatusAlocacao;
import com.example.WEG_Selection.compartilhado.NaoConformidade;
import com.example.WEG_Selection.compartilhado.security.ApiWebMvcTestBase;
import com.example.WEG_Selection.compartilhado.security.SegurancaApiTestConfig;
import com.example.WEG_Selection.usuario.model.enums.Role;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;

/**
 * Tratamento global de exceções ({@link GlobalHandlerException}, {@code @RestControllerAdvice}).
 *
 * <p>Um controller de teste lança cada exceção do domínio e as falhas de entrada mais
 * comuns; a resposta deve ser sempre {@code application/problem+json}, com o status
 * correto (RFC 9110) e sem stack trace, SQL ou dado pessoal (OWASP API8, LGPD art. 46).</p>
 */
@WebMvcTest(GlobalHandlerExceptionTest.ControladorDeErros.class)
@Import({SegurancaApiTestConfig.class, GlobalHandlerExceptionTest.ControladorDeErros.class})
@DisplayName("Tratamento global de exceções · @RestControllerAdvice")
class GlobalHandlerExceptionTest extends ApiWebMvcTestBase {

    private static final String ERROS = "/teste/erros";

    /** Corpo de teste com Bean Validation (dois campos, duas regras). */
    record CorpoDeTeste(
            @NotBlank(message = "O campo nome é obrigatório") String nome,
            @Min(value = 1, message = "A quantidade deve ser no mínimo 1") Integer quantidade) {
    }

    /** Controller usado só neste teste: cada rota provoca uma falha diferente. */
    @RestController
    @RequestMapping(ERROS)
    static class ControladorDeErros {

        @GetMapping("/nao-encontrado")
        void naoEncontrado() {
            throw new RecursoNaoEncontradoException("Recurso fictício não encontrado");
        }

        @GetMapping("/regra")
        void regra() {
            throw new RegraDeNegocioException("Transição de status inválida");
        }

        @GetMapping("/conflito")
        void conflito() {
            throw new ConflitoException("Matrícula já cadastrada");
        }

        @GetMapping("/integridade")
        void integridade() {
            throw new DataIntegrityViolationException(
                    "ERROR: duplicate key value violates unique constraint \"uk_usuario_email\" "
                            + "Detail: Key (email)=(pessoa@ficticio.test) already exists.");
        }

        @GetMapping("/escopo")
        void escopo() {
            throw new ForaDoEscopoException();
        }

        @GetMapping("/requisicao")
        void requisicao() {
            throw new RequisicaoInvalidaException("Período inválido: dataDe posterior a dataAte");
        }

        @GetMapping("/credenciais")
        void credenciais() {
            throw new CredenciaisInvalidasException();
        }

        @PostMapping("/corpo")
        void corpo(@Valid @RequestBody CorpoDeTeste corpo) {
        }

        @GetMapping("/status/{status}")
        void enumNoCaminho(@PathVariable StatusAlocacao status) {
        }

        @GetMapping("/inesperado")
        void inesperado() {
            throw new IllegalStateException("Falha interna: conexão jdbc:postgresql://host-interno:5432 recusada");
        }

        @GetMapping("/concorrencia")
        void concorrencia() {
            throw new ObjectOptimisticLockingFailureException("Indicacao", 1L);
        }
    }

    @BeforeEach
    void autenticarAdministrador() {
        autenticarComo(Role.ADMINISTRADOR);
    }

    @Test
    @DisplayName("CT-ERR-01 · RecursoNaoEncontradoException → 404 problem+json")
    void deveTraduzirRecursoNaoEncontradoPara404() throws Exception {
        mockMvc.perform(comToken(get(ERROS + "/nao-encontrado")))
                .andExpect(problemaJson(HttpStatus.NOT_FOUND))
                .andExpect(jsonPath("$.title").value("Não encontrado"))
                .andExpect(jsonPath("$.detail").value("Recurso fictício não encontrado"));
    }

    @Test
    @DisplayName("CT-ERR-02 · RegraDeNegocioException → 422 problem+json")
    void deveTraduzirRegraDeNegocioPara422() throws Exception {
        mockMvc.perform(comToken(get(ERROS + "/regra")))
                .andExpect(problemaJson(HttpStatus.UNPROCESSABLE_CONTENT))
                .andExpect(jsonPath("$.title").value("Regra de negócio violada"));
    }

    @Test
    @DisplayName("CT-ERR-03 · ConflitoException → 409 problem+json")
    void deveTraduzirConflitoPara409() throws Exception {
        mockMvc.perform(comToken(get(ERROS + "/conflito")))
                .andExpect(problemaJson(HttpStatus.CONFLICT))
                .andExpect(jsonPath("$.detail").value("Matrícula já cadastrada"));
    }

    @Test
    @DisplayName("CT-ERR-04 · DataIntegrityViolationException → 409 genérico, sem SQL nem dado pessoal")
    void deveOcultarDetalheDoBancoQuandoHouverViolacaoDeIntegridade() throws Exception {
        mockMvc.perform(comToken(get(ERROS + "/integridade")))
                .andExpect(problemaJson(HttpStatus.CONFLICT))
                .andExpect(jsonPath("$.detail").value("Os dados informados conflitam com um registro existente."))
                .andExpect(content().string(not(containsString("uk_usuario_email"))))
                .andExpect(content().string(not(containsString("ficticio.test"))));
    }

    @Test
    @DisplayName("CT-ERR-05 · ForaDoEscopoException → 403 problem+json")
    void deveTraduzirForaDoEscopoPara403() throws Exception {
        mockMvc.perform(comToken(get(ERROS + "/escopo")))
                .andExpect(problemaJson(HttpStatus.FORBIDDEN))
                .andExpect(jsonPath("$.title").value("Acesso negado"));
    }

    @Test
    @DisplayName("CT-ERR-06 · RequisicaoInvalidaException → 400 problem+json")
    void deveTraduzirRequisicaoInvalidaPara400() throws Exception {
        mockMvc.perform(comToken(get(ERROS + "/requisicao")))
                .andExpect(problemaJson(HttpStatus.BAD_REQUEST))
                .andExpect(jsonPath("$.detail").value("Período inválido: dataDe posterior a dataAte"));
    }

    @Test
    @DisplayName("CT-ERR-07 · CredenciaisInvalidasException → 401 problem+json")
    void deveTraduzirCredenciaisInvalidasPara401() throws Exception {
        mockMvc.perform(comToken(get(ERROS + "/credenciais")))
                .andExpect(problemaJson(HttpStatus.UNAUTHORIZED))
                .andExpect(jsonPath("$.title").value("Não autenticado"));
    }

    @Test
    @DisplayName("CT-ERR-08 · corpo com 2 violações de Bean Validation → 400 com as 2 mensagens")
    void deveListarTodasAsViolacoesDeBeanValidation() throws Exception {
        mockMvc.perform(comJson(post(ERROS + "/corpo"), "{\"nome\": \"\", \"quantidade\": 0}"))
                .andExpect(problemaJson(HttpStatus.BAD_REQUEST))
                .andExpect(jsonPath("$.detail", containsString("O campo nome é obrigatório")))
                .andExpect(jsonPath("$.detail", containsString("A quantidade deve ser no mínimo 1")));
    }

    @Test
    @DisplayName("CT-ERR-09 · enum inválido no caminho → 400 listando os valores aceitos")
    void deveListarValoresAceitosQuandoEnumDoCaminhoForInvalido() throws Exception {
        mockMvc.perform(comToken(get(ERROS + "/status/PAUSADA")))
                .andExpect(problemaJson(HttpStatus.BAD_REQUEST))
                .andExpect(jsonPath("$.detail").value("Parâmetro inválido: status. Valores aceitos: ATIVA, ENCERRADA, CANCELADA"));
    }

    @Test
    @NaoConformidade("NC-08")
    @DisplayName("CT-ERR-10 · [NC-08] JSON malformado → 400 em application/problem+json")
    void deveResponderProblemJsonQuandoJsonForMalformado() throws Exception {
        mockMvc.perform(comJson(post(ERROS + "/corpo"), "{\"nome\": \"Sem fechar chave\""))
                .andExpect(problemaJson(HttpStatus.BAD_REQUEST));
    }

    @Test
    @NaoConformidade("NC-08")
    @DisplayName("CT-ERR-11 · [NC-08] exceção inesperada → 500 problem+json genérico, sem detalhe interno")
    void deveResponder500GenericoQuandoOcorrerExcecaoInesperada() throws Exception {
        mockMvc.perform(comToken(get(ERROS + "/inesperado")))
                .andExpect(problemaJson(HttpStatus.INTERNAL_SERVER_ERROR))
                .andExpect(content().string(not(containsString("jdbc:postgresql"))));
    }

    @Test
    @NaoConformidade("NC-08")
    @DisplayName("CT-ERR-12 · [NC-08] conflito de versão otimista (JPA) → 409 problem+json")
    void deveResponder409QuandoHouverConflitoDeConcorrencia() throws Exception {
        mockMvc.perform(comToken(get(ERROS + "/concorrencia")))
                .andExpect(problemaJson(HttpStatus.CONFLICT));
    }
}
