package com.example.WEG_Selection.entrevista.event;

/**
 * Evento publicado quando uma entrevista é agendada (status {@code AGENDADA}).
 *
 * <p>Leva só o identificador: quem escuta recarrega a entrevista em sua própria transação,
 * depois do commit do agendamento, para montar o e-mail ao aprendiz.</p>
 *
 * @param entrevistaId identificador da entrevista agendada
 */
public record EntrevistaAgendadaEvent(Long entrevistaId) {
}