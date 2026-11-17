package com.example.WEG_Selection.aprendiz.dto;

import com.example.WEG_Selection.aprendiz.model.enums.StatusAprendiz;
import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * Linha lida de uma planilha de importação de aprendizes. Representa os dados
 * acadêmicos usados para criar ou atualizar aprendizes em lote por turma.
 *
 * <p>Atende RF03 e RF21 (specs/001-aprendizes-e-turmas e specs/007-historico-e-carga-de-dados).</p>
 *
 * @param matricula         matrícula do aprendiz
 * @param nomeCompleto      nome completo do aprendiz
 * @param cpf               CPF do aprendiz
 * @param dataNascimento    data de nascimento
 * @param email             e-mail de contato
 * @param telefone          telefone de contato
 * @param endereco          endereço do aprendiz
 * @param codigoTurma       código da turma na planilha
 * @param moduloAtual       módulo em que o aprendiz está
 * @param mediaGlobal       média global calculada
 * @param frequencia        frequência percentual
 * @param status            status do aprendiz
 * @param dataInicioCurso   data de início do curso
 * @param dataFimCurso      data de fim do curso
 * @param areaInteresse     áreas de interesse declaradas
 */
public record AprendizImportDTO(
        @Schema(description = "Matrícula do aprendiz.", example = "20260001")
        String matricula,

        @Schema(description = "Nome completo do aprendiz.", example = "Maria Silva Souza")
        String nomeCompleto,

        @Schema(description = "CPF do aprendiz.", example = "00000000000")
        String cpf,

        @Schema(description = "Data de nascimento (ISO-8601).", example = "2008-05-20")
        LocalDate dataNascimento,

        @Schema(description = "E-mail de contato.", example = "maria.souza@example.com")
        String email,

        @Schema(description = "Telefone de contato.", example = "47999990000")
        String telefone,

        @Schema(description = "Endereço do aprendiz.", example = "Rua Exemplo, 100")
        String endereco,

        @Schema(description = "Código da turma na planilha.", example = "MI-80")
        String codigoTurma,

        @Schema(description = "Módulo atual do aprendiz.", example = "Módulo 3")
        String moduloAtual,

        @Schema(description = "Média global calculada.", example = "8.25")
        BigDecimal mediaGlobal,

        @Schema(description = "Frequência percentual.", example = "92.5")
        BigDecimal frequencia,

        @Schema(description = "Status do aprendiz.", example = "ATIVO")
        StatusAprendiz status,

        @Schema(description = "Data de início do curso (ISO-8601).", example = "2025-02-01")
        LocalDate dataInicioCurso,

        @Schema(description = "Data de fim do curso (ISO-8601).", example = "2026-12-15")
        LocalDate dataFimCurso,

        @Schema(description = "Áreas de interesse declaradas.")
        List<String> areaInteresse
) {}
