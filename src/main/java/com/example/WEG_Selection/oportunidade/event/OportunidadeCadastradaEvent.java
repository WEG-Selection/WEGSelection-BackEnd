package com.example.WEG_Selection.oportunidade.event;

import java.util.List;

/**
 * Evento publicado quando uma oportunidade é cadastrada.
 *
 * <p>Carrega só o que o e-mail de nova oportunidade precisa, já resolvido dentro da
 * transação do cadastro, para que quem escuta o evento não dependa de entidades lazy
 * nem volte ao banco.</p>
 *
 * @param oportunidadeId identificador da oportunidade criada
 * @param titulo         título da vaga
 * @param turno          turno informado na oportunidade (pode ser nulo)
 * @param localTrabalho  local de trabalho informado (pode ser nulo)
 * @param coordenadores  coordenadores ativos atribuídos, que receberão o e-mail
 */
public record OportunidadeCadastradaEvent(
        Long oportunidadeId,
        String titulo,
        String turno,
        String localTrabalho,
        List<Destinatario> coordenadores
) {

    /**
     * Pessoa que receberá o e-mail.
     *
     * @param nome  nome usado na saudação
     * @param email endereço de destino
     */
    public record Destinatario(String nome, String email) {
    }
}