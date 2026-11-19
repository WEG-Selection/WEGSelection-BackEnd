package com.example.WEG_Selection.notificacao.service;

import com.example.WEG_Selection.compartilhado.exception.RecursoNaoEncontradoException;
import com.example.WEG_Selection.usuario.model.Usuario;
import com.example.WEG_Selection.usuario.repository.UsuarioRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;

/**
 * Monta e envia o e-mail de apresentação do WEG Selection para um usuário recém-cadastrado,
 * com o login, a senha pré-cadastrada e a orientação para trocá-la pelo
 * "Esqueci minha senha" da tela de login.
 *
 * <p>A senha em texto puro só é usada para montar o corpo do e-mail: não é gravada,
 * não aparece em log e não volta em nenhuma resposta da API (RF01-A5).</p>
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class NotificacaoUsuarioService {

    private final UsuarioRepository usuarioRepository;
    private final EmailService emailService;

    @Value("${weg-selection.notificacoes.email-contato:centroweg@weg.net}")
    private String emailContato;

    @Value("${weg-selection.frontend-url:http://localhost:3000}")
    private String frontendUrl;

    /**
     * Envia o e-mail de boas-vindas para o usuário cadastrado. Falhas de envio são
     * registradas em log, sem a senha.
     *
     * @param usuarioId    identificador do usuário
     * @param senhaInicial senha pré-cadastrada, em texto puro
     * @throws RecursoNaoEncontradoException se o usuário não existir
     */
    @Transactional(readOnly = true)
    public void notificarUsuarioCadastrado(Long usuarioId, String senhaInicial) {
        Usuario usuario = usuarioRepository.findById(usuarioId)
                .orElseThrow(() -> new RecursoNaoEncontradoException(
                        "Usuário não encontrado: " + usuarioId
                ));

        if (usuario.getEmail() == null || usuario.getEmail().isBlank()) {
            log.warn("Usuário {} sem e-mail cadastrado; apresentação não enviada.", usuarioId);
            return;
        }

        Map<String, ?> variaveis = Map.of(
                "nomeDestinatario", valorOuPadrao(usuario.getNome(), "colaborador(a)"),
                "emailLogin", usuario.getEmail().trim(),
                "senhaInicial", senhaInicial == null ? "" : senhaInicial,
                "urlLogin", urlLogin(),
                "emailContato", valorOuPadrao(emailContato, "centroweg@weg.net")
        );

        try {
            emailService.enviarEmailHtml(
                    List.of(usuario.getEmail().trim()),
                    List.of(),
                    "Bem-vindo(a) ao WEG Selection - seus dados de acesso",
                    "apresentacao-weg-selection.html",
                    variaveis
            );
        } catch (Exception exception) {
            log.error("Falha ao enviar o e-mail de apresentação para o usuário {}.", usuarioId, exception);
        }
    }

    /**
     * Endereço da tela de login do front-end, sem barra duplicada.
     *
     * @return URL completa da tela de login
     */
    private String urlLogin() {
        String base = valorOuPadrao(frontendUrl, "http://localhost:3000").trim();
        while (base.endsWith("/")) {
            base = base.substring(0, base.length() - 1);
        }
        return base + "/login";
    }

    private String valorOuPadrao(String valor, String padrao) {
        return valor == null || valor.isBlank() ? padrao : valor;
    }
}
