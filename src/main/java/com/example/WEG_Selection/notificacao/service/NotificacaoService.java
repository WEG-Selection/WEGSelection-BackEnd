package com.example.WEG_Selection.notificacao.service;

/**
 * Ponto único de disparo das notificações por e-mail do WEG Selection.
 *
 * <p>As implementações devem enviar o e-mail somente depois que a transação de quem
 * chamou for confirmada (assim um cadastro desfeito não gera e-mail) e nunca devem
 * propagar falhas de envio para a operação de negócio.</p>
 */
public interface NotificacaoService {

    /**
     * Avisa o aprendiz de que foi aprovado na vaga, com cópia para o coordenador da turma.
     *
     * @param indicacaoId identificador da indicação aprovada
     */
    void notificarAprendizAprovado(Long indicacaoId);

    /**
     * Avisa o aprendiz de que não foi selecionado para a vaga.
     *
     * @param indicacaoId identificador da indicação reprovada
     */
    void notificarAprendizReprovado(Long indicacaoId);

    /**
     * Envia ao aprendiz os dados da entrevista agendada, com cópia para o coordenador
     * da turma e para a recepção do CentroWEG.
     *
     * @param entrevistaId identificador da entrevista agendada
     */
    void notificarEntrevistaAgendada(Long entrevistaId);

    /**
     * Avisa os coordenadores sobre uma nova oportunidade cadastrada.
     *
     * @param oportunidadeId identificador da oportunidade criada
     */
    void notificarNovaOportunidade(Long oportunidadeId);

    /**
     * Envia ao novo usuário o e-mail de apresentação do WEG Selection com o login e a
     * senha pré-cadastrada.
     *
     * @param usuarioId    identificador do usuário cadastrado
     * @param senhaInicial senha informada no cadastro, em texto puro (não é gravada)
     */
    void notificarUsuarioCadastrado(Long usuarioId, String senhaInicial);
}
