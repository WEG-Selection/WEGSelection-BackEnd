package com.example.WEG_Selection.aprendiz.dto;

import com.example.WEG_Selection.aprendiz.model.enums.StatusAprendiz;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Set;

/**
 * Dados de saída de um aprendiz. Reúne dados cadastrais, acadêmicos, áreas de
 * interesse, notas por matéria e, quando aplicável, o score de matching.
 *
 * <p>Atende RF04-A1, RF04-A2 e RF07-A6 (specs/001-aprendizes-e-turmas) e RF12/RF13
 * (specs/004-matching) no campo de score.</p>
 *
 * @param id                    identificador do aprendiz
 * @param nomeCompleto          nome completo
 * @param cpf                   CPF sempre mascarado na resposta
 * @param dataNascimento        data de nascimento
 * @param email                 e-mail de contato
 * @param telefone              telefone de contato
 * @param endereco              endereço
 * @param matricula             matrícula
 * @param turmaId               identificador da turma
 * @param moduloAtual           módulo atual
 * @param mediaGlobal           média global
 * @param frequenciaPercentual  frequência percentual
 * @param status                status do aprendiz
 * @param dataInicioCurso       data de início do curso
 * @param dataFimCurso          data de fim do curso
 * @param areasInteresse        áreas de interesse
 * @param notas                 notas por matéria
 * @param scoreMatch            score calculado no ranking de matching
 * @param criadoEm              data/hora de criação
 * @param atualizadoEm          data/hora da última atualização
 */
@Builder
@Schema(name = "AprendizResponse", description = "Dados de um aprendiz, incluindo notas e score de matching quando aplicável.")
public record AprendizResponseDTO(
        @Schema(description = "Identificador do aprendiz.", example = "1")
        Long id,

        @Schema(description = "Nome completo do aprendiz.", example = "Maria Silva Souza")
        String nomeCompleto,

        @Schema(description = "CPF do aprendiz, sempre mascarado.", example = "•••.•••.•••-••")
        String cpf,

        @Schema(description = "Data de nascimento (ISO-8601).", example = "2008-05-20")
        LocalDate dataNascimento,

        @Schema(description = "E-mail de contato.", example = "maria.souza@example.com")
        String email,

        @Schema(description = "Telefone de contato.", example = "47999990000")
        String telefone,

        @Schema(description = "Endereço do aprendiz.", example = "Rua Exemplo, 100")
        String endereco,

        @Schema(description = "Matrícula do aprendiz.", example = "20260001")
        String matricula,

        @Schema(description = "Identificador da turma.", example = "1", nullable = true)
        Long turmaId,

        @Schema(description = "Módulo atual do aprendiz.", example = "Módulo 3")
        String moduloAtual,

        @Schema(description = "Média global do aprendiz.", example = "8.25")
        BigDecimal mediaGlobal,

        @Schema(description = "Frequência percentual do aprendiz.", example = "92.5")
        BigDecimal frequenciaPercentual,

        @Schema(description = "Status do aprendiz.", example = "ATIVO")
        StatusAprendiz status,

        @Schema(description = "Data de início do curso (ISO-8601).", example = "2025-02-01")
        LocalDate dataInicioCurso,

        @Schema(description = "Data de fim do curso (ISO-8601).", example = "2026-12-15")
        LocalDate dataFimCurso,

        @Schema(description = "Áreas de interesse do aprendiz.")
        Set<AreaInteresseDTO> areasInteresse,

        @Schema(description = "Notas do aprendiz por matéria.")
        List<NotaResponseDTO> notas,

        @Schema(description = "Score de matching calculado para o ranking.", example = "87.50", nullable = true)
        BigDecimal scoreMatch,

        @Schema(description = "Data/hora de criação (ISO-8601).", example = "2026-02-01T10:15:30Z")
        OffsetDateTime criadoEm,

        @Schema(description = "Data/hora da última atualização (ISO-8601).", example = "2026-03-10T14:20:00Z")
        OffsetDateTime atualizadoEm
) {}
