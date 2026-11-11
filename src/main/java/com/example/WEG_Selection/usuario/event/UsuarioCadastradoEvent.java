package com.example.WEG_Selection.usuario.event;

/**
 * Evento publicado quando um colaborador é cadastrado.
 *
 * <p>Carrega só o que o e-mail de boas-vindas precisa (nome e e-mail), para que quem
 * escuta o evento não precise voltar ao banco nem lidar com entidades lazy.</p>
 *
 * @param usuarioId identificador do usuário criado
 * @param nome      nome do usuário
 * @param email     e-mail do usuário (destinatário da apresentação)
 */
public record UsuarioCadastradoEvent(Long usuarioId, String nome, String email) {
}