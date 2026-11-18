package com.example.WEG_Selection.aprendiz.dto;

import com.example.WEG_Selection.aprendiz.model.enums.StatusAprendiz;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Set;

/**
 * Dados de entrada para cadastro manual (formulário do front) e atualização de um aprendiz.
 * Os campos obrigatórios e as faixas são validados pelo Bean Validation antes de chegar ao
 * serviço; CPF válido, unicidade, turma e escopo são conferidos no serviço.
 *
 * <p>Atende RF03-A1, RF03-A2 e RF07-A3 (specs/001-aprendizes-e-turmas).</p>
 *
 * @param nomeCompleto          nome completo (obrigatório)
 * @param cpf                   CPF do aprendiz, com ou sem pontuação (opcional)
 * @param dataNascimento        data de nascimento
 * @param email                 e-mail de contato
 * @param telefone              telefone de contato
 * @param endereco              endereço do aprendiz
 * @param matricula             matrícula única do aprendiz (obrigatória)
 * @param turmaId               identificador da turma (obrigatório)
 * @param moduloAtual           módulo atual
 * @param mediaGlobal           média global, de 0 a 10
 * @param frequenciaPercentual  frequência percentual, de 0 a 100
 * @param status                status do aprendiz; sem valor, assume {@code ATIVO}
 * @param dataInicioCurso       data de início do curso
 * @param dataFimCurso          data de fim do curso
 * @param areasInteresseIds     identificadores das áreas de interesse
 */
public record AprendizRequestDTO(
        @Schema(description = "Nome completo do aprendiz.", example = "Maria Silva Souza",
                requiredMode = Schema.RequiredMode.REQUIRED)
        @NotBlank(message = "O nome completo é obrigatório")
        @Size(max = 200, message = "O nome completo deve ter no máximo 200 caracteres")
        String nomeCompleto,

        @Schema(description = "CPF do aprendiz (opcional), com ou sem pontuação; precisa ter 11 "
                + "dígitos válidos. É gravado só com dígitos e volta sempre mascarado.",
                example = "123.456.789-09")
        @Size(max = 14, message = "O CPF deve ter no máximo 14 caracteres")
        String cpf,

        @Schema(description = "Data de nascimento (ISO-8601).", example = "2008-05-20")
        LocalDate dataNascimento,

        @Schema(description = "E-mail de contato.", example = "maria.souza@example.com")
        @Email(message = "O e-mail informado é inválido")
        @Size(max = 254, message = "O e-mail deve ter no máximo 254 caracteres")
        String email,

        @Schema(description = "Telefone de contato.", example = "47999990000")
        @Size(max = 30, message = "O telefone deve ter no máximo 30 caracteres")
        String telefone,

        @Schema(description = "Endereço do aprendiz.", example = "Rua Exemplo, 100")
        @Size(max = 255, message = "O endereço deve ter no máximo 255 caracteres")
        String endereco,

        @Schema(description = "Matrícula única do aprendiz.", example = "20260001",
                requiredMode = Schema.RequiredMode.REQUIRED)
        @NotBlank(message = "A matrícula é obrigatória")
        @Size(max = 50, message = "A matrícula deve ter no máximo 50 caracteres")
        String matricula,

        @Schema(description = "Identificador da turma (deve existir e não estar CANCELADA/FINALIZADA).",
                example = "1", requiredMode = Schema.RequiredMode.REQUIRED)
        @NotNull(message = "A turma é obrigatória")
        Long turmaId,

        @Schema(description = "Módulo atual do aprendiz.", example = "Módulo 3")
        @Size(max = 100, message = "O módulo atual deve ter no máximo 100 caracteres")
        String moduloAtual,

        @Schema(description = "Média global do aprendiz, de 0 a 10.", example = "8.25")
        @DecimalMin(value = "0.0", message = "A média global deve estar entre 0 e 10")
        @DecimalMax(value = "10.0", message = "A média global deve estar entre 0 e 10")
        BigDecimal mediaGlobal,

        @Schema(description = "Frequência percentual do aprendiz, de 0 a 100.", example = "92.5")
        @DecimalMin(value = "0.0", message = "A frequência deve estar entre 0 e 100")
        @DecimalMax(value = "100.0", message = "A frequência deve estar entre 0 e 100")
        BigDecimal frequenciaPercentual,

        @Schema(description = "Status do aprendiz; sem valor, assume ATIVO.", example = "ATIVO")
        StatusAprendiz status,

        @Schema(description = "Data de início do curso (ISO-8601).", example = "2025-02-01")
        LocalDate dataInicioCurso,

        @Schema(description = "Data de fim do curso (ISO-8601).", example = "2026-12-15")
        LocalDate dataFimCurso,

        @Schema(description = "Identificadores das áreas de interesse (todas precisam existir).",
                example = "[1, 2]")
        Set<Long> areasInteresseIds
) {}
