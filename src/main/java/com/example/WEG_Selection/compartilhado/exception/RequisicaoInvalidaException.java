package com.example.WEG_Selection.compartilhado.exception;

/**
 * Requisição com parâmetro ou corpo sintaticamente presente, mas inválido para a
 * regra do endpoint (ex.: período {@code dataDe} posterior a {@code dataAte}),
 * traduzida para {@code 400} no handler global.
 *
 * <p>A mensagem é segura e não vaza detalhe interno (constituição, regra 4).</p>
 *
 * <p>Atende RF04-A13 (specs/001-aprendizes-e-turmas).</p>
 */
public class RequisicaoInvalidaException extends RuntimeException {

    public RequisicaoInvalidaException(String message) {
        super(message);
    }
}
