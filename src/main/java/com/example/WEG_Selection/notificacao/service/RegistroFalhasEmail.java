package com.example.WEG_Selection.notificacao.service;

import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.concurrent.ConcurrentLinkedDeque;

/**
 * Guarda as últimas falhas de envio de e-mail, para o dashboard do administrador.
 *
 * <p>Fica em memória (sem tabela nova): vale por instância da API e recomeça ao reiniciar.
 * Guarda só as {@value #LIMITE} falhas mais recentes. O {@link EmailService} registra aqui
 * toda falha de envio, qualquer que seja o e-mail (boas-vindas, código de recuperação,
 * entrevista, aprovação, nova oportunidade).</p>
 */
@Component
public class RegistroFalhasEmail {

    /** Quantidade máxima de falhas guardadas. */
    static final int LIMITE = 200;
    private static final int TAMANHO_ERRO = 200;

    private final Deque<FalhaEmail> falhas = new ConcurrentLinkedDeque<>();
    private final Clock relogio;

    /** Construtor usado pelo Spring, com o relógio do sistema. */
    public RegistroFalhasEmail() {
        this(Clock.systemUTC());
    }

    /**
     * Construtor com relógio controlável, para testes.
     *
     * @param relogio fonte da hora atual
     */
    public RegistroFalhasEmail(Clock relogio) {
        this.relogio = relogio;
    }

    /**
     * Uma falha de envio.
     *
     * @param momento       quando falhou
     * @param destinatarios para quem ia o e-mail
     * @param assunto       assunto do e-mail
     * @param template      template usado
     * @param erro          tipo e mensagem do erro, resumidos
     */
    public record FalhaEmail(Instant momento, List<String> destinatarios, String assunto, String template,
                             String erro) {
    }

    /**
     * Registra uma falha de envio.
     *
     * @param destinatarios para quem ia o e-mail
     * @param assunto       assunto do e-mail
     * @param template      template usado
     * @param causa         erro do envio
     */
    public void registrar(List<String> destinatarios, String assunto, String template, Throwable causa) {
        String erro = causa == null ? "Erro desconhecido"
                : causa.getClass().getSimpleName() + (causa.getMessage() == null ? "" : ": " + causa.getMessage());
        if (erro.length() > TAMANHO_ERRO) {
            erro = erro.substring(0, TAMANHO_ERRO) + "...";
        }
        falhas.addFirst(new FalhaEmail(relogio.instant(),
                destinatarios == null ? List.of() : List.copyOf(destinatarios), assunto, template, erro));
        while (falhas.size() > LIMITE) {
            falhas.pollLast();
        }
    }

    /**
     * @return as falhas guardadas, da mais recente para a mais antiga
     */
    public List<FalhaEmail> listar() {
        return new ArrayList<>(falhas);
    }
}
