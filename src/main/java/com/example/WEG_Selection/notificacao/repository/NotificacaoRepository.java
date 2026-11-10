package com.example.WEG_Selection.notificacao.repository;

import com.example.WEG_Selection.notificacao.model.Notificacao;
import com.example.WEG_Selection.notificacao.model.enums.StatusNotificacao;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

/**
 * Acesso a dados das notificações.
 *
 * <p>Apoia RF16-A1 (specs/005-indicacoes-entrevistas-alocacao).</p>
 */
public interface NotificacaoRepository
        extends JpaRepository<Notificacao, Long> {

    /**
     * Lista notificações por status consolidado.
     *
     * @param status status da notificação
     * @return notificações com o status informado
     */
    List<Notificacao> findByStatus(StatusNotificacao status);
}
