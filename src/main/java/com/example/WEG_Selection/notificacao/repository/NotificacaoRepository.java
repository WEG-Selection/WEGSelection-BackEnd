package com.example.WEG_Selection.notificacao.repository;

import com.example.WEG_Selection.notificacao.model.Notificacao;
import com.example.WEG_Selection.notificacao.model.enums.StatusNotificacao;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface NotificacaoRepository
        extends JpaRepository<Notificacao, Long> {

    List<Notificacao> findByStatus(StatusNotificacao status);
}