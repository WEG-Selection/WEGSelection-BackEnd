package com.example.WEG_Selection.aprendiz.dto;

import com.example.WEG_Selection.aprendiz.model.enums.StatusAprendiz;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Set;

/**
 * Dados de entrada para cadastro e atualização de um aprendiz. Os campos obrigatórios
 * são validados pelo Bean Validation antes de chegar ao serviço.
 *
 * <p>Atende RF03-A1, RF03-A2 e RF07 (specs/001-aprendizes-e-turmas).</p>
 *
 * @param nomeCompleto          nome completo (obrigatório)
 * @param cpf                   CPF do aprendiz
 * @param dataNascimento        data de nascimento
 * @param email                 e-mail de contato
 * @param telefone              telefone de contato
 * @param endereco              endereço do aprendiz
 * @param matricula             matrícula única do aprendiz
 * @param turmaId               identificador da turma
 * @param moduloAtual           módulo atual
 * @param mediaGlobal           média global
 * @param frequenciaPercentual  frequência percentual
 * @param status                status do aprendiz
 * @param dataInicioCurso       data de início do curso
 * @param dataFimCurso          data de fim do curso
 * @param areasInteresseIds     identificadores das áreas de interesse
 */
public record AprendizRequestDTO(
        @Schema(description = "Nome completo do aprendiz.", example = "Maria Silva Souza",
                requiredMode = Schema.RequiredMode.REQUIRED)
        @NotBlank(message = "O nome completo é obrigatório")
        @Size(max = 200)
        String nomeCompleto,

        @Schema(description = "CPF do aprendiz, com 11 dígitos.", example = "00000000000")
        @Size(max = 11)
        String cpf,

        @Schema(description = "Data de nascimento (ISO-8601).", example = "2008-05-20")
        LocalDate dataNascimento,

        @Schema(description = "E-mail de contato.", example = "maria.souza@example.com")
        @Email
        @Size(max = 254)
        String email,

        @Schema(description = "Telefone de contato.", example = "47999990000")
        @Size(max = 30)
        String telefone,

        @Schema(description = "Endereço do aprendiz.", example = "Rua Exemplo, 100")
        @Size(max = 255)
        String endereco,

        @Schema(description = "Matrícula única do aprendiz.", example = "20260001")
        @Size(max = 50)
        String matricula,

        @Schema(description = "Identificador da turma.", example = "1")
        Long turmaId,

        @Schema(description = "Módulo atual do aprendiz.", example = "Módulo 3")
        @Size(max = 100)
        String moduloAtual,

        @Schema(description = "Média global do aprendiz.", example = "8.25")
        BigDecimal mediaGlobal,

        @Schema(description = "Frequência percentual do aprendiz.", example = "92.5")
        BigDecimal frequenciaPercentual,

        @Schema(description = "Status do aprendiz.", example = "ATIVO")
        @Size(max = 30)
        StatusAprendiz status,

        @Schema(description = "Data de início do curso (ISO-8601).", example = "2025-02-01")
        LocalDate dataInicioCurso,

        @Schema(description = "Data de fim do curso (ISO-8601).", example = "2026-12-15")
        LocalDate dataFimCurso,

        @Schema(description = "Identificadores das áreas de interesse.")
        Set<Long> areasInteresseIds
) {}
