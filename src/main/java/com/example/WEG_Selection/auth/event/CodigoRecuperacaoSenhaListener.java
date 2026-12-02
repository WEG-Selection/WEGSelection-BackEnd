package com.example.WEG_Selection.auth.event;

import com.example.WEG_Selection.notificacao.service.EmailService;
import com.example.WEG_Selection.usuario.model.Usuario;
import com.example.WEG_Selection.usuario.repository.UsuarioRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import java.util.List;
import java.util.Map;

/**
 * Envia por e-mail o código de recuperação de senha publicado pelo
 * {@code RecuperacaoSenhaService} (evento {@link CodigoRecuperacaoSenhaEvent}).
 *
 * <p>O envio acontece só depois do commit da transação que gravou o código, para nunca
 * mandar um código que não foi salvo. Uma falha de envio fica registrada no log, sem o
 * código, e não muda a resposta genérica do endpoint, que não revela se a conta existe.</p>
 *
 * <p>Atende RF03-A2 (recuperação de senha por código enviado ao e-mail).</p>
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class CodigoRecuperacaoSenhaListener {

    /** Validade do código, igual à do {@code RecuperacaoSenhaService}. */
    static final int VALIDADE_MINUTOS = 15;

    static final String ASSUNTO = "Código para redefinir sua senha - WEG Selection";
    static final String TEMPLATE = "codigo-recuperacao-senha.html";

    private final EmailService emailService;
    private final UsuarioRepository usuarioRepository;

    @Value("${weg-selection.notificacoes.email-contato:centroweg@weg.net}")
    private String emailContato;

    /**
     * Monta e envia o e-mail com o código.
     *
     * @param evento e-mail da conta e código de uso único
     */
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void aoEmitirCodigo(CodigoRecuperacaoSenhaEvent evento) {
        if (evento == null || evento.email() == null || evento.email().isBlank()) {
            log.warn("Código de recuperação sem e-mail de destino; envio ignorado.");
            return;
        }

        String email = evento.email().trim();
        String nome = usuarioRepository.findByEmailIgnoreCase(email)
                .map(Usuario::getNome)
                .filter(valor -> !valor.isBlank())
                .orElse("colaborador(a)");

        Map<String, ?> variaveis = Map.of(
                "nomeDestinatario", nome,
                "codigo", evento.codigo(),
                "validadeMinutos", String.valueOf(VALIDADE_MINUTOS),
                "emailContato", emailContato == null || emailContato.isBlank() ? "centroweg@weg.net" : emailContato
        );

        try {
            emailService.enviarEmailHtml(List.of(email), List.of(), ASSUNTO, TEMPLATE, variaveis);
        } catch (Exception exception) {
            // Nunca registrar o código no log.
            log.error("Falha ao enviar o código de recuperação de senha por e-mail.", exception);
        }
    }
}
