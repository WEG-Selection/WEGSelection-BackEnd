package com.example.WEG_Selection.compartilhado.historico.repository;

/** Define a única operação de gravação disponível para eventos, exclusivamente por inserção.
 * Atende RF21-A3 e RF21-A5 (specs/007-historico-e-carga-de-dados).
 */
public interface HistoricoRepositoryCustom {
    /** Insere uma linha no histórico sem disponibilizar atualização ou exclusão.
     * @param tipo tipo da entidade; @param entidadeId id da entidade; @param evento código do evento
     * @param usuarioId id do usuário responsável; @param anterior status anterior; @param novo novo status
     * @param dados JSON serializado com os dados adicionais
     */
    void inserir(String tipo, Long entidadeId, String evento, Long usuarioId,
                 String anterior, String novo, String dados);
}
