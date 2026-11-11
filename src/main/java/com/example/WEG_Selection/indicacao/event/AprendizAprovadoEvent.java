package com.example.WEG_Selection.indicacao.event;

/**
 * Evento publicado quando um aprendiz é aprovado para uma vaga (resultado de entrevista
 * {@code APROVADO}).
 *
 * <p>Leva só o identificador da indicação: quem escuta recarrega os dados em sua própria
 * transação, depois do commit, para montar o e-mail de aprovação.</p>
 *
 * @param indicacaoId identificador da indicação aprovada
 */
public record AprendizAprovadoEvent(Long indicacaoId) {
}