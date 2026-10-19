package com.example.WEG_Selection.compartilhado.exception;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.stream.Collectors;

/**
 * Tratamento global de erros da API no formato {@code application/problem+json} (RFC 7807),
 * com mensagens que não vazam detalhe interno (constituição, regra 4).
 *
 * <p>Traduz as falhas de login e de validação do corpo em respostas {@code 401} e {@code 400}
 * coerentes com o contrato OpenAPI.</p>
 *
 * <p>Atende RF01-A1 e RF01-A2 (specs/000-login-perfis-e-permissoes).</p>
 */
@RestControllerAdvice
public class GlobalHandlerException {

    private static final String TITULO_NAO_AUTENTICADO = "Não autenticado";
    private static final String TITULO_REQUISICAO_INVALIDA = "Requisição inválida";
    private static final String TITULO_NAO_ENCONTRADO = "Não encontrado";
    private static final String TITULO_REGRA_DE_NEGOCIO = "Regra de negócio violada";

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
}
