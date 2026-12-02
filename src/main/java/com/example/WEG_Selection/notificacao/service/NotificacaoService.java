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
     * Envia o e-mail de boas-vindas ao usuário recém-cadastrado, com o login e a orientação
     * para criar a própria senha pelo "Esqueci minha senha". A senha <strong>não</strong> vai
     * no e-mail (N-17): antes ela era enviada em texto puro.
     *
     * @param usuarioId identificador do usuário cadastrado
     */
    void notificarUsuarioCadastrado(Long usuarioId);
}
