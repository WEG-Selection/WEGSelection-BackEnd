package com.example.WEG_Selection.compartilhado.exception;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.ErrorResponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.util.Arrays;
import java.util.stream.Collectors;

/**
 * Tratamento global de erros da API no formato {@code application/problem+json} (RFC 7807),
 * com mensagens que não vazam detalhe interno (constituição, regra 4).
 *
 * <p>Traduz as falhas de login e de validação do corpo em respostas {@code 401} e {@code 400}
 * coerentes com o contrato OpenAPI, além do acesso fora do escopo ({@code 403}), do
 * conflito de dados ({@code 409}) e da regra de negócio violada ({@code 422}).</p>
 *
 * <p>Atende RF01-A1, RF01-A2, RF03-A2, RF05-A4 e RF06-A3 (specs/000-login-perfis-e-permissoes,
 * specs/001-aprendizes-e-turmas e specs/002-conversas-e-interesses).</p>
 */
@RestControllerAdvice
public class GlobalHandlerException {

    private static final Logger log = LoggerFactory.getLogger(GlobalHandlerException.class);

    private static final String TITULO_NAO_AUTENTICADO = "Não autenticado";
    private static final String TITULO_REQUISICAO_INVALIDA = "Requisição inválida";
    private static final String TITULO_NAO_ENCONTRADO = "Não encontrado";
    private static final String TITULO_REGRA_DE_NEGOCIO = "Regra de negócio violada";
    private static final String TITULO_ACESSO_NEGADO = "Acesso negado";
    private static final String TITULO_CONFLITO = "Conflito";

    /**
     * Converte credenciais inválidas em {@code 401} com a mensagem genérica e sem detalhe interno.
     *
     * @param excecao falha de autenticação vinda do serviço de login
     * @return resposta {@code 401 application/problem+json}
     */
    @ExceptionHandler(CredenciaisInvalidasException.class)
    public ResponseEntity<ProblemDetail> tratarCredenciaisInvalidas(CredenciaisInvalidasException excecao) {
        ProblemDetail problema = ProblemDetail.forStatusAndDetail(
                HttpStatus.UNAUTHORIZED, excecao.getMessage());
        problema.setTitle(TITULO_NAO_AUTENTICADO);

        return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                .contentType(MediaType.APPLICATION_PROBLEM_JSON)
                .body(problema);
    }

    /**
     * Converte corpo inválido (campos obrigatórios ausentes) em {@code 400 application/problem+json}.
     *
     * @param excecao falha de validação do corpo da requisição
     * @return resposta {@code 400 application/problem+json} com as mensagens de validação
     */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ProblemDetail> tratarRequisicaoInvalida(MethodArgumentNotValidException excecao) {
        String detalhe = excecao.getBindingResult().getFieldErrors().stream()
                .map(FieldError::getDefaultMessage)
                .collect(Collectors.joining("; "));

        ProblemDetail problema = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, detalhe);
        problema.setTitle(TITULO_REQUISICAO_INVALIDA);

        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .contentType(MediaType.APPLICATION_PROBLEM_JSON)
                .body(problema);
    }

    /**
     * Converte parâmetro de query/path com tipo incompatível (ex.: turno diferente de
     * {@code MANHA_TARDE}/{@code TARDE_NOITE}) em {@code 400} com a lista de valores
     * aceitos, quando o tipo for enum (RF04-A13).
     *
     * @param excecao falha de conversão do parâmetro
     * @return resposta {@code 400 application/problem+json}
     */
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ProblemDetail> tratarParametroIncompativel(MethodArgumentTypeMismatchException excecao) {
        String nome = excecao.getParameter().getParameterName();
        String detalhe;

        if (excecao.getRequiredType() != null && excecao.getRequiredType().isEnum()) {
            String valores = Arrays.stream(excecao.getRequiredType().getEnumConstants())
                    .map(Object::toString)
                    .collect(Collectors.joining(", "));
            detalhe = "Parâmetro inválido: " + nome + ". Valores aceitos: " + valores;
        } else {
            detalhe = "Parâmetro inválido: " + nome;
        }

        ProblemDetail problema = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, detalhe);
        problema.setTitle(TITULO_REQUISICAO_INVALIDA);

        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .contentType(MediaType.APPLICATION_PROBLEM_JSON)
                .body(problema);
    }

    /**
     * Converte parâmetro presente, mas inválido para a regra do endpoint (ex.: período
     * {@code dataDe} posterior a {@code dataAte}; RF04-A13) em {@code 400}.
     *
     * @param excecao regra de requisição inválida vinda do serviço
     * @return resposta {@code 400 application/problem+json}
     */
    @ExceptionHandler(RequisicaoInvalidaException.class)
    public ResponseEntity<ProblemDetail> tratarRequisicaoInvalida(RequisicaoInvalidaException excecao) {
        ProblemDetail problema = ProblemDetail.forStatusAndDetail(
                HttpStatus.BAD_REQUEST, excecao.getMessage());
        problema.setTitle(TITULO_REQUISICAO_INVALIDA);

        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .contentType(MediaType.APPLICATION_PROBLEM_JSON)
                .body(problema);
    }

    /**
     * Converte recurso inexistente em {@code 404 application/problem+json}.
     *
     * @param excecao falha de busca que não encontrou o recurso
     * @return resposta {@code 404 application/problem+json}
     */
    @ExceptionHandler(RecursoNaoEncontradoException.class)
    public ResponseEntity<ProblemDetail> tratarNaoEncontrado(RecursoNaoEncontradoException excecao) {
        ProblemDetail problema = ProblemDetail.forStatusAndDetail(
                HttpStatus.NOT_FOUND, excecao.getMessage());
        problema.setTitle(TITULO_NAO_ENCONTRADO);

        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .contentType(MediaType.APPLICATION_PROBLEM_JSON)
                .body(problema);
    }

    /**
     * Converte violação de regra de negócio prevista na spec em {@code 422 application/problem+json}.
     *
     * @param excecao regra de negócio violada (ex.: transição de estado inválida)
     * @return resposta {@code 422 application/problem+json}
     */
    @ExceptionHandler(RegraDeNegocioException.class)
    public ResponseEntity<ProblemDetail> tratarRegraDeNegocio(RegraDeNegocioException excecao) {
        ProblemDetail problema = ProblemDetail.forStatusAndDetail(
                HttpStatus.UNPROCESSABLE_CONTENT, excecao.getMessage());
        problema.setTitle(TITULO_REGRA_DE_NEGOCIO);

        return ResponseEntity.status(HttpStatus.UNPROCESSABLE_CONTENT)
                .contentType(MediaType.APPLICATION_PROBLEM_JSON)
                .body(problema);
    }

    /**
     * Converte acesso a recurso fora do escopo do usuário em {@code 403 application/problem+json}.
     *
     * <p>A mensagem é genérica e não revela se o recurso existe nem seu
     * conteúdo (constituição, regra 2 e regra 4).</p>
     *
     * @param excecao falha de escopo vinda do serviço
     * @return resposta {@code 403 application/problem+json}
     */
    @ExceptionHandler(ForaDoEscopoException.class)
    public ResponseEntity<ProblemDetail> tratarForaDoEscopo(ForaDoEscopoException excecao) {
        ProblemDetail problema = ProblemDetail.forStatusAndDetail(
                HttpStatus.FORBIDDEN, excecao.getMessage());
        problema.setTitle(TITULO_ACESSO_NEGADO);

        return ResponseEntity.status(HttpStatus.FORBIDDEN)
                .contentType(MediaType.APPLICATION_PROBLEM_JSON)
                .body(problema);
    }

    /**
     * Converte conflito com o estado atual dos dados (duplicidade ou estado inválido)
     * em {@code 409 application/problem+json}.
     *
     * @param excecao conflito detectado pelo serviço
     * @return resposta {@code 409 application/problem+json}
     */
    @ExceptionHandler(ConflitoException.class)
    public ResponseEntity<ProblemDetail> tratarConflito(ConflitoException excecao) {
        return conflito(excecao.getMessage());
    }

    /**
     * Converte violação de restrição do banco (ex.: matrícula única gravada ao mesmo tempo
     * por duas requisições) em {@code 409}, sem repassar a mensagem do banco.
     *
     * @param excecao violação de integridade vinda da camada de persistência
     * @return resposta {@code 409 application/problem+json} com mensagem genérica
     */
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ProblemDetail> tratarViolacaoDeIntegridade(DataIntegrityViolationException excecao) {
        return conflito("Os dados informados conflitam com um registro existente.");
    }

    /**
     * Converte conflito de versão otimista (duas gravações da mesma linha ao mesmo tempo)
     * em {@code 409}, sem detalhe interno (NC-08).
     *
     * @param excecao conflito de concorrência vindo do JPA
     * @return resposta {@code 409 application/problem+json}
     */
    @ExceptionHandler({OptimisticLockingFailureException.class, jakarta.persistence.OptimisticLockException.class})
    public ResponseEntity<ProblemDetail> tratarConflitoDeConcorrencia(Exception excecao) {
        return conflito("O registro foi alterado por outra requisição. Recarregue e tente novamente.");
    }

    /**
     * Converte corpo JSON malformado ou com tipo errado (ex.: data ou enum inválidos) em
     * {@code 400}, sem repassar a mensagem do parser (NC-08).
     *
     * @param excecao falha de leitura do corpo da requisição
     * @return resposta {@code 400 application/problem+json}
     */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ProblemDetail> tratarCorpoIlegivel(HttpMessageNotReadableException excecao) {
        ProblemDetail problema = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST,
                "O corpo da requisição está malformado ou tem valores em formato inválido.");
        problema.setTitle(TITULO_REQUISICAO_INVALIDA);

        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .contentType(MediaType.APPLICATION_PROBLEM_JSON)
                .body(problema);
    }

    /**
     * Converte excesso de tentativas de login em {@code 429 Too Many Requests}, com o
     * cabeçalho {@code Retry-After} em segundos (NC-19).
     *
     * @param excecao bloqueio temporário do login
     * @return resposta {@code 429 application/problem+json}
     */
    @ExceptionHandler(MuitasTentativasException.class)
    public ResponseEntity<ProblemDetail> tratarMuitasTentativas(MuitasTentativasException excecao) {
        ProblemDetail problema = ProblemDetail.forStatusAndDetail(HttpStatus.TOO_MANY_REQUESTS, excecao.getMessage());
        problema.setTitle("Muitas tentativas");

        return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS)
                .header("Retry-After", String.valueOf(excecao.getSegundosParaLiberar()))
                .contentType(MediaType.APPLICATION_PROBLEM_JSON)
                .body(problema);
    }

    /**
     * Última barreira (NC-08): exceção não prevista vira {@code 500 application/problem+json}
     * com mensagem genérica; o detalhe vai só para o log do servidor, nunca para a resposta
     * (constituição: erro sem detalhe interno).
     *
     * <p>Exceções de segurança são relançadas para o Spring Security responder 401/403 como
     * sempre; exceções do Spring MVC que já carregam o status certo (404 de rota, 405,
     * parâmetro obrigatório ausente etc.) mantêm esse status.</p>
     *
     * @param excecao exceção não tratada pelos handlers acima
     * @return resposta {@code problem+json} com o status adequado
     * @throws Exception a própria exceção, quando for de autenticação ou autorização
     */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ProblemDetail> tratarInesperada(Exception excecao) throws Exception {
        if (excecao instanceof AccessDeniedException || excecao instanceof AuthenticationException) {
            throw excecao;
        }
        if (excecao instanceof ErrorResponse erro) {
            return ResponseEntity.status(erro.getStatusCode())
                    .headers(erro.getHeaders())
                    .contentType(MediaType.APPLICATION_PROBLEM_JSON)
                    .body(erro.getBody());
        }

        log.error("Erro inesperado ao processar a requisição", excecao);
        ProblemDetail problema = ProblemDetail.forStatusAndDetail(HttpStatus.INTERNAL_SERVER_ERROR,
                "Ocorreu um erro interno. Tente novamente mais tarde.");
        problema.setTitle("Erro interno");

        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .contentType(MediaType.APPLICATION_PROBLEM_JSON)
                .body(problema);
    }

    private ResponseEntity<ProblemDetail> conflito(String detalhe) {
        ProblemDetail problema = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, detalhe);
        problema.setTitle(TITULO_CONFLITO);

        return ResponseEntity.status(HttpStatus.CONFLICT)
                .contentType(MediaType.APPLICATION_PROBLEM_JSON)
                .body(problema);
    }
}
