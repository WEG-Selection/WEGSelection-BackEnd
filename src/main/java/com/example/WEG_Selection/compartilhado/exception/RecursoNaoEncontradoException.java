package com.example.WEG_Selection.compartilhado.exception;

/**
 * Sinaliza recurso inexistente para o identificador informado, traduzida para {@code 404}
 * no handler global. A mensagem não vaza detalhe interno (constituição, regra 4).
 *
 * <p>Atende aos critérios de consulta por identificador das specs 000 a 007, como
 * RF21-A4 (specs/007-historico-e-carga-de-dados).</p>
 */
public class RecursoNaoEncontradoException extends RuntimeException {
    public RecursoNaoEncontradoException(String message) {
        super(message);
    }
}
