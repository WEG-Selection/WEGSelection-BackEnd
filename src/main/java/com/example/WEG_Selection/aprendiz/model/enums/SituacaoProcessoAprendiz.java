package com.example.WEG_Selection.aprendiz.model.enums;

import com.example.WEG_Selection.indicacao.model.enums.StatusIndicacao;
import io.swagger.v3.oas.annotations.media.Schema;

import java.util.Collection;

/**
 * Situação do aprendiz no processo seletivo, calculada a partir das indicações dele
 * (não é gravada no banco). Quando o aprendiz se encaixa em mais de uma, vale a primeira
 * desta ordem: selecionado, em entrevista, indicado, não selecionado, disponível.
 *
 * <p>Atende RF22-A2 (specs/008-aprendizes-do-autor-do-processo).</p>
 */
@Schema(description = "Situação do aprendiz no processo: SELECIONADO, EM_ENTREVISTA, INDICADO, NAO_SELECIONADO ou DISPONIVEL")
public enum SituacaoProcessoAprendiz {
    /** Tem indicação {@code APROVADA}: foi selecionado em uma vaga. */
    SELECIONADO,
    /** Tem entrevista agendada ainda sem resultado (indicação {@code EM_ENTREVISTA}). */
    EM_ENTREVISTA,
    /** Foi indicado por um coordenador, sem entrevista agendada (indicação {@code INDICADA}). */
    INDICADO,
    /** Fez entrevistas, nenhuma deu certo e não tem nada em aberto (só {@code REPROVADA}). */
    NAO_SELECIONADO,
    /** Nunca foi indicado, ou só tem indicações retiradas. */
    DISPONIVEL;

    /**
     * Calcula a situação a partir dos status das indicações do aprendiz.
     *
     * @param status status de todas as indicações do aprendiz (pode ser vazio)
     * @return situação do aprendiz no processo
     */
    public static SituacaoProcessoAprendiz calcular(Collection<StatusIndicacao> status) {
        if (status == null || status.isEmpty()) {
            return DISPONIVEL;
        }
        if (status.contains(StatusIndicacao.APROVADA)) {
            return SELECIONADO;
        }
        if (status.contains(StatusIndicacao.EM_ENTREVISTA)) {
            return EM_ENTREVISTA;
        }
        if (status.contains(StatusIndicacao.INDICADA)) {
            return INDICADO;
        }
        if (status.contains(StatusIndicacao.REPROVADA)) {
            return NAO_SELECIONADO;
        }
        return DISPONIVEL;
    }
}
