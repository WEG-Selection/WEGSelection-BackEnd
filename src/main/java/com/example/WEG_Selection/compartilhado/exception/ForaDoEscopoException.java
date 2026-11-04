package com.example.WEG_Selection.compartilhado.exception;

/**
 * Recurso existente, porém fora do escopo do usuário autenticado.
 *
 * <p>Traduzida para {@code 403} no handler global, com mensagem genérica: o
 * chamador não recebe detalhe sobre a existência ou o conteúdo do recurso
 * (constituição, regra 2 e regra 4).</p>
 *
 * <p>Atende RF04-A3, RF05-A4, RF06-A3 e RF21-A4 (specs/001-aprendizes-e-turmas,
 * specs/002-conversas-e-interesses e specs/007-historico-e-carga-de-dados).</p>
 */
public class ForaDoEscopoException extends RuntimeException {

    private static final String MENSAGEM = "Acesso negado: o recurso está fora do seu escopo.";

    public ForaDoEscopoException() {
        super(MENSAGEM);
    }
}
