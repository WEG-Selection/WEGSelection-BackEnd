package com.example.WEG_Selection.compartilhado.exception;

/**
 * Violação de regra de negócio prevista na spec, traduzida para {@code 422} no handler global.
 *
 * <p>Usada, por exemplo, quando a transição de estado da alocação não existe na máquina de
 * estados (RF17-A2). A mensagem é segura e não vaza detalhe interno (constituição, regra 4).</p>
 *
 * <p>Atende RF17-A1 e RF17-A2 (specs/005-indicacoes-entrevistas-alocacao).</p>
 */
public class RegraDeNegocioException extends RuntimeException {

    public RegraDeNegocioException(String message) {
        super(message);
    }
}
