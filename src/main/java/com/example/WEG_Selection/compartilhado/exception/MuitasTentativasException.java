package com.example.WEG_Selection.compartilhado.exception;

/**
 * Login bloqueado temporariamente por excesso de tentativas (NC-19). Vira
 * {@code 429 Too Many Requests} com o cabeçalho {@code Retry-After}.
 */
public class MuitasTentativasException extends RuntimeException {

    private final long segundosParaLiberar;

    /**
     * @param segundosParaLiberar segundos até o login voltar a ser aceito
     */
    public MuitasTentativasException(long segundosParaLiberar) {
        super("Muitas tentativas de login. Tente novamente mais tarde.");
        this.segundosParaLiberar = segundosParaLiberar;
    }

    /**
     * @return segundos até o login voltar a ser aceito
     */
    public long getSegundosParaLiberar() {
        return segundosParaLiberar;
    }
}
