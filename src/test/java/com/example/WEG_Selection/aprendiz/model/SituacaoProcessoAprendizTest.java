package com.example.WEG_Selection.aprendiz.model;

import com.example.WEG_Selection.aprendiz.model.enums.SituacaoProcessoAprendiz;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static com.example.WEG_Selection.indicacao.model.enums.StatusIndicacao.*;
import static org.junit.jupiter.api.Assertions.assertEquals;

/** Cálculo da situação do aprendiz no processo (RF22-A2, specs/008). Regra pura. */
class SituacaoProcessoAprendizTest {

    @Test
    @DisplayName("RF22-A2: sem indicações ou só retiradas → DISPONIVEL")
    void rf22_a2_sem_indicacao_ou_so_retirada_e_disponivel() {
        assertEquals(SituacaoProcessoAprendiz.DISPONIVEL, SituacaoProcessoAprendiz.calcular(List.of()));
        assertEquals(SituacaoProcessoAprendiz.DISPONIVEL, SituacaoProcessoAprendiz.calcular(List.of(RETIRADA)));
    }

    @Test
    @DisplayName("RF22-A2: selecionado vale mais que qualquer outra situação")
    void rf22_a2_selecionado_tem_prioridade() {
        assertEquals(SituacaoProcessoAprendiz.SELECIONADO,
                SituacaoProcessoAprendiz.calcular(List.of(REPROVADA, EM_ENTREVISTA, APROVADA, INDICADA)));
    }

    @Test
    @DisplayName("RF22-A2: em entrevista vale mais que indicado e não selecionado")
    void rf22_a2_em_entrevista_antes_de_indicado() {
        assertEquals(SituacaoProcessoAprendiz.EM_ENTREVISTA,
                SituacaoProcessoAprendiz.calcular(List.of(INDICADA, REPROVADA, EM_ENTREVISTA)));
    }

    @Test
    @DisplayName("RF22-A2: indicado vale mais que não selecionado")
    void rf22_a2_indicado_antes_de_nao_selecionado() {
        assertEquals(SituacaoProcessoAprendiz.INDICADO,
                SituacaoProcessoAprendiz.calcular(List.of(REPROVADA, INDICADA)));
    }

    @Test
    @DisplayName("RF22-A2: só reprovações (e retiradas) → NAO_SELECIONADO")
    void rf22_a2_so_reprovacoes_e_nao_selecionado() {
        assertEquals(SituacaoProcessoAprendiz.NAO_SELECIONADO,
                SituacaoProcessoAprendiz.calcular(List.of(REPROVADA, RETIRADA)));
    }
}
