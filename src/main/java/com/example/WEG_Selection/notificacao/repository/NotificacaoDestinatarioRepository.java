package com.example.WEG_Selection.notificacao.repository;

import com.example.WEG_Selection.notificacao.model.NotificacaoDestinatario;
import com.example.WEG_Selection.notificacao.model.enums.StatusEnvio;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

/**
 * Acesso a dados dos destinatários das notificações.
 *
 * <p>Apoia RF16-A1 (specs/005-indicacoes-entrevistas-alocacao).</p>
 */
public interface NotificacaoDestinatarioRepository
        extends JpaRepository<NotificacaoDestinatario, Long> {

    /**
     * Lista os destinatários de uma notificação.
     *
     * @param notificacaoId identificador da notificação
     * @return destinatários da notificação
     */
    List<NotificacaoDestinatario> findByNotificacaoId(Long notificacaoId);

    /**
     * Lista destinatários por status de envio.
     *
     * @param status status do envio
     * @return destinatários com o status informado
     */
    List<NotificacaoDestinatario> findByStatusEnvio(StatusEnvio status);
}
