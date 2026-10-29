package com.example.WEG_Selection.aprendiz.dto;

import lombok.Builder;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Set;

@Builder
public record AprendizResponseDTO(
        Long id,
        String nomeCompleto,
        String cpf,
        LocalDate dataNascimento,
        String email,
        String telefone,
        String endereco,
        String matricula,
        Long turmaId,
        String moduloAtual,
        BigDecimal mediaGlobal,
        BigDecimal frequenciaPercentual,
        String status,
        LocalDate dataInicioCurso,
        LocalDate dataFimCurso,
        Set<AreaInteresseDTO> areasInteresse,
        List<NotaResponseDTO> notas,
        BigDecimal scoreMatch,
        OffsetDateTime criadoEm,
        OffsetDateTime atualizadoEm
) {}