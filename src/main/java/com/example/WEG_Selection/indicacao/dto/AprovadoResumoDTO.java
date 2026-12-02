package com.example.WEG_Selection.indicacao.dto;

import com.example.WEG_Selection.turma.model.enums.Turno;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.OffsetDateTime;

/**
 * Item da lista de aprendizes aprovados (RF15-A4, tela "Aprendizes Aprovados").
 *
 * @param indicacaoId   id da indicação aprovada (usado no detalhe)
 * @param aprendizId    id do aprendiz
 * @param nomeAprendiz  nome do aprendiz
 * @param matricula     matrícula do aprendiz
 * @param turmaId       id da turma do aprendiz
 * @param turma         código da turma
 * @param curso         nome do curso
 * @param turno         turno da turma
 * @param oportunidadeId id da vaga
 * @param tituloVaga    título da vaga
 * @param aprovadoEm    data da aprovação (última atualização da indicação)
 * @param alocado       {@code true} se a contratação (alocação) já foi registrada
 */
@Schema(description = "Aprendiz aprovado em uma vaga")
public record AprovadoResumoDTO(
        Long indicacaoId,
        Long aprendizId,
        String nomeAprendiz,
        String matricula,
        Long turmaId,
        String turma,
        String curso,
        Turno turno,
        Long oportunidadeId,
        String tituloVaga,
        OffsetDateTime aprovadoEm,
        boolean alocado
) {
}
