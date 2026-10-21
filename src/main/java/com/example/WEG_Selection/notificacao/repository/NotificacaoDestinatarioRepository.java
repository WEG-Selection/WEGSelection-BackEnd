package com.example.WEG_Selection.notificacao.repository;

import com.example.WEG_Selection.notificacao.model.NotificacaoDestinatario;
import com.example.WEG_Selection.notificacao.model.enums.StatusEnvio;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface NotificacaoDestinatarioRepository
        extends JpaRepository<NotificacaoDestinatario, Long> {

    List<NotificacaoDestinatario> findByNotificacaoId(Long notificacaoId);

    List<NotificacaoDestinatario> findByStatusEnvio(StatusEnvio status);
}