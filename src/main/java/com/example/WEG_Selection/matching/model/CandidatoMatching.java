package com.example.WEG_Selection.matching.model;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/**
 * Dados de um aprendiz já preparados para o cálculo do matching, sem dependência de JPA.
 * Não carrega PCD nem dado de saúde (RF12-A10, constituição regra 4).
 *
 * <p>Atende a seção 4 da spec 004 (specs/004-matching).</p>
 *
 * @param aprendizId          id do aprendiz
 * @param nome                nome completo
 * @param matricula           matrícula
 * @param turma               código da turma
 * @param mediaGlobal         média global (0 a 10), ou {@code null}
 * @param notasPorDisciplina  notas por disciplina, com a chave normalizada por
 *                            {@link TextoNormalizado#de(String)}
 * @param evidenciasPorRequisito quantidade de conversas que evidenciam cada requisito
 *                            comportamental (chave: id do requisito)
 * @param trechosPorRequisito trechos de conversa por requisito comportamental; vazio para
 *                            quem não tem {@code CONVERSA_VISUALIZAR} (RF12-A9)
 */
public record CandidatoMatching(
        Long aprendizId,
        String nome,
        String matricula,
        String turma,
        BigDecimal mediaGlobal,
        Map<String, BigDecimal> notasPorDisciplina,
        Map<Long, Integer> evidenciasPorRequisito,
        Map<Long, List<String>> trechosPorRequisito
) {}
