package com.example.WEG_Selection.notificacao.service;

import com.example.WEG_Selection.compartilhado.exception.RecursoNaoEncontradoException;
import com.example.WEG_Selection.oportunidade.model.Oportunidade;
import com.example.WEG_Selection.oportunidade.repository.OportunidadeRepository;
import com.example.WEG_Selection.usuario.model.Usuario;
import com.example.WEG_Selection.usuario.model.enums.Role;
import com.example.WEG_Selection.usuario.repository.UsuarioRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;

/**
 * Monta e envia o e-mail de nova oportunidade para os coordenadores.
 *
 * <p>Por enquanto todos os coordenadores ativos são avisados. A escolha dos
 * destinatários está isolada em {@link #destinatarios(Oportunidade)} para receber, no
 * futuro, a regra que define quais coordenadores veem quais oportunidades.</p>
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class NotificacaoOportunidadeService {

    private static final DateTimeFormatter FORMATO_DATA = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final String A_CONFIRMAR = "A confirmar";

    private final OportunidadeRepository oportunidadeRepository;
    private final UsuarioRepository usuarioRepository;
    private final EmailService emailService;

    @Value("${weg-selection.notificacoes.email-contato:centroweg@weg.net}")
    private String emailContato;

    /**
     * Envia um e-mail individual para cada coordenador destinatário. A falha no envio para
     * um coordenador não impede o envio para os demais.
     *
     * @param oportunidadeId identificador da oportunidade cadastrada
     * @throws RecursoNaoEncontradoException se a oportunidade não existir
     */
    @Transactional(readOnly = true)
    public void notificarNovaOportunidade(Long oportunidadeId) {
        Oportunidade oportunidade = oportunidadeRepository.findById(oportunidadeId)
                .orElseThrow(() -> new RecursoNaoEncontradoException(
                        "Oportunidade não encontrada: " + oportunidadeId
                ));

        List<Usuario> coordenadores = destinatarios(oportunidade);
        if (coordenadores.isEmpty()) {
            log.warn("Nenhum coordenador com e-mail para avisar sobre a oportunidade {}.", oportunidadeId);
            return;
        }

        for (Usuario coordenador : coordenadores) {
            try {
                emailService.enviarEmailHtml(
                        List.of(coordenador.getEmail().trim()),
                        List.of(),
                        "Nova oportunidade cadastrada - WEG Selection",
                        "nova-oportunidade.html",
                        variaveis(oportunidade, coordenador)
                );
            } catch (Exception exception) {
                log.error("Falha ao avisar o coordenador {} sobre a oportunidade {}.",
                        coordenador.getId(), oportunidadeId, exception);
            }
        }
    }

    /**
     * Define quem recebe o aviso da oportunidade. Hoje: todos os coordenadores ativos
     * com e-mail cadastrado. Ponto de extensão para o futuro filtro por coordenador.
     *
     * @param oportunidade oportunidade cadastrada
     * @return coordenadores que devem ser avisados
     */
    List<Usuario> destinatarios(Oportunidade oportunidade) {
        return usuarioRepository.findByRoleAndAtivoTrue(Role.COORDENADOR).stream()
                .filter(usuario -> usuario.getEmail() != null && !usuario.getEmail().isBlank())
                .toList();
    }

    private Map<String, ?> variaveis(Oportunidade oportunidade, Usuario coordenador) {
        return Map.of(
                "nomeCoordenador", valorOuPadrao(coordenador.getNome(), "Coordenador(a)"),
                "vaga", descricaoVaga(oportunidade),
                "turno", oportunidade.getTurno() == null ? A_CONFIRMAR : oportunidade.getTurno().getRotulo(),
                "local", valorOuPadrao(oportunidade.getLocalTrabalho(), A_CONFIRMAR),
                "autorProcesso", oportunidade.getCriadoPor() == null
                        ? A_CONFIRMAR
                        : valorOuPadrao(oportunidade.getCriadoPor().getNome(), A_CONFIRMAR),
                "prazoIndicacao", oportunidade.getPrazoIndicacao() == null
                        ? A_CONFIRMAR
                        : oportunidade.getPrazoIndicacao().format(FORMATO_DATA),
                "emailContato", valorOuPadrao(emailContato, "centroweg@weg.net")
        );
    }

    /**
     * Título, área e número de vagas em uma única linha.
     * Ex.: "Eletricista (Manutenção) - 2 vagas".
     *
     * @param oportunidade oportunidade cadastrada
     * @return descrição da vaga
     */
    private String descricaoVaga(Oportunidade oportunidade) {
        StringBuilder descricao = new StringBuilder(valorOuPadrao(oportunidade.getTitulo(), "Nova oportunidade"));

        if (oportunidade.getArea() != null && !oportunidade.getArea().isBlank()) {
            descricao.append(" (").append(oportunidade.getArea().trim()).append(')');
        }

        Integer vagas = oportunidade.getQuantidadeVagas();
        if (vagas != null && vagas > 0) {
            descricao.append(" - ").append(vagas).append(vagas == 1 ? " vaga" : " vagas");
        }

        return descricao.toString();
    }

    private String valorOuPadrao(String valor, String padrao) {
        return valor == null || valor.isBlank() ? padrao : valor;
    }
}
