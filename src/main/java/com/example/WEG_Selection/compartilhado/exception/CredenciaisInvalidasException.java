package com.example.WEG_Selection.compartilhado.exception;

/**
 * Sinaliza falha de autenticação no login (e-mail inexistente, senha incorreta ou usuário
 * inativo) com <strong>uma única mensagem genérica</strong>, para não revelar qual dado
 * estava errado (RF01-A2).
 *
 * <p>A mensagem não carrega detalhe interno e é a mesma para todos os motivos.</p>
 *
 * <p>Atende RF01-A2 (specs/000-login-perfis-e-permissoes).</p>
 */
public class CredenciaisInvalidasException extends RuntimeException {

    private static final String MENSAGEM = "Autenticação necessária ou credenciais inválidas.";

    public CredenciaisInvalidasException() {
        super(MENSAGEM);
    }
}
