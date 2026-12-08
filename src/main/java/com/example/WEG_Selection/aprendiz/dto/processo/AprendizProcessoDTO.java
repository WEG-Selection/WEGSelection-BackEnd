package com.example.WEG_Selection.aprendiz.dto.processo;

import com.example.WEG_Selection.aprendiz.model.enums.SituacaoProcessoAprendiz;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDate;
import java.util.List;

/**
 * Aprendiz na visão do autor do processo: dados de identificação, formatura, situação no
 * processo e o resumo (áreas de interesse, competências e histórico). Não traz notas nem
 * CPF; de conversa, só a última "Vagas de interesse" (exceção à regra 4 validada com a stakeholder, RF22-A6).
 *
 * <p>Atende RF22 (specs/008-aprendizes-do-autor-do-processo).</p>
 *
 * @param id                   id do aprendiz
 * @param matricula            matrícula
 * @param nome                 nome completo
 * @param cursoId              id do curso
 * @param curso                nome do curso
 * @param turma                código da turma (só informativo)
 * @param dataFormatura        data de fim do curso
 * @param diasParaFormatura    dias que faltam para a formatura
 * @param situacao             situação calculada no processo
 * @param entrevistasPendentes entrevistas agendadas ainda sem resultado
 * @param areasInteresse       áreas de interesse cadastradas pelo coordenador
 * @param competencias         competências marcadas nas conversas, com contagem
 * @param historico            indicações e entrevistas, da mais recente para a mais antiga
 * @param conversaVagasInteresse última conversa "Vagas de interesse", ou {@code null}
 */
@Schema(description = "Aprendiz a até 120 dias da formatura, com situação e resumo do processo")
public record AprendizProcessoDTO(
        @Schema(description = "Id do aprendiz", example = "1")
        Long id,
        @Schema(description = "Matrícula", example = "2025041")
        String matricula,
        @Schema(description = "Nome completo", example = "Aprendiz Fictício")
        String nome,
        @Schema(description = "Id do curso", example = "2")
        Long cursoId,
        @Schema(description = "Nome do curso", example = "Desenvolvimento de Sistemas")
        String curso,
        @Schema(description = "Código da turma (informativo)", example = "MI80")
        String turma,
        @Schema(description = "Data de fim do curso", example = "2026-12-17")
        LocalDate dataFormatura,
        @Schema(description = "Dias que faltam para a formatura", example = "12")
        long diasParaFormatura,
        @Schema(description = "Situação no processo", example = "DISPONIVEL")
        SituacaoProcessoAprendiz situacao,
        @Schema(description = "Entrevistas agendadas ainda sem resultado", example = "0")
        int entrevistasPendentes,
        @Schema(description = "Áreas de interesse", example = "[\"back-end\", \"dados\"]")
        List<String> areasInteresse,
        @Schema(description = "Competências marcadas nas conversas, com contagem")
        List<CompetenciaContagemDTO> competencias,
        @Schema(description = "Indicações e entrevistas, da mais recente para a mais antiga")
        List<HistoricoProcessoItemDTO> historico,
        @Schema(description = "Última conversa 'Vagas de interesse' completa (RF22-A6); null se não houver")
        ConversaVagasInteresseDTO conversaVagasInteresse
) {
}
