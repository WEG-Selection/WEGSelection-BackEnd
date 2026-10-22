package com.example.WEG_Selection.compartilhado.exception;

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
 * coerentes com o contrato OpenAPI, além do acesso fora do escopo ({@code 403}) e da regra
 * de negócio violada ({@code 422}).</p>
 *
 * <p>Atende RF01-A1, RF01-A2, RF05-A4 e RF06-A3 (specs/000-login-perfis-e-permissoes e
 * specs/002-conversas-e-interesses).</p>
 */
@RestControllerAdvice
public class GlobalHandlerException {

    private static final String TITULO_NAO_AUTENTICADO = "Não autenticado";
    private static final String TITULO_REQUISICAO_INVALIDA = "Requisição inválida";
    private static final String TITULO_NAO_ENCONTRADO = "Não encontrado";
    private static final String TITULO_REGRA_DE_NEGOCIO = "Regra de negócio violada";
    private static final String TITULO_ACESSO_NEGADO = "Acesso negado";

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
                HttpStatus.UNPROCESSABLE_ENTITY, excecao.getMessage());
        problema.setTitle(TITULO_REGRA_DE_NEGOCIO);

        return ResponseEntity.status(HttpStatus.UNPROCESSABLE_ENTITY)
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
}
