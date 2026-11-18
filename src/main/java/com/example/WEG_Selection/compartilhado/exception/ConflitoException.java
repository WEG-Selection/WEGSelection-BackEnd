package com.example.WEG_Selection.compartilhado.exception;

/**
 * Conflito com o estado atual dos dados (duplicidade ou estado inválido do recurso
 * relacionado), traduzido para {@code 409} no handler global.
 *
 * <p>Usada, por exemplo, no cadastro de aprendiz com CPF ou matrícula já existentes
 * (RF03-A2) ou em turma {@code CANCELADA}/{@code FINALIZADA} (RF03-A3). A mensagem é
 * segura e não vaza detalhe interno (constituição, regra 4).</p>
 *
 * <p>Atende RF03-A2 e RF03-A3 (specs/001-aprendizes-e-turmas).</p>
 */
public class ConflitoException extends RuntimeException {

    public ConflitoException(String message) {
        super(message);
    }
}
