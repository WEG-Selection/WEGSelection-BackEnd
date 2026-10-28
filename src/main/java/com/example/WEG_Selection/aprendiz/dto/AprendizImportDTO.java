package com.example.WEG_Selection.aprendiz.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record AprendizImportDTO(
        String matricula,
        String nomeCompleto,
        String cpf,
        LocalDate dataNascimento,
        String email,
        String telefone,
        String endereco,
        String codigoTurma,
        String moduloAtual,
        BigDecimal mediaGlobal,
        BigDecimal frequencia,
        String status,
        LocalDate dataInicioCurso,
        LocalDate dataFimCurso,
        List<String> areaInteresse
) {}