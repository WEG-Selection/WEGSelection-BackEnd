package com.example.WEG_Selection.matching.model.enums;

/**
 * Resultado geral da consulta de candidatos de uma oportunidade.
 *
 * <ul>
 *   <li>{@code RANQUEADO}: há candidatos ordenados por score.</li>
 *   <li>{@code NENHUMA_INDICACAO}: nenhum candidato elegível (RF12-A4).</li>
 *   <li>{@code SOMENTE_VISUALIZACAO}: oportunidade indisponível, sem ranking (RF12-A1).</li>
 * </ul>
 *
 * <p>Atende RF12-A1 e RF12-A4 (specs/004-matching).</p>
 */
public enum ResultadoMatching {
    RANQUEADO,
    NENHUMA_INDICACAO,
    SOMENTE_VISUALIZACAO
}
