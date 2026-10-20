package com.example.WEG_Selection.aprendiz.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Set;

public record AprendizRequestDTO(
        @NotBlank(message = "O nome completo é obrigatório")
        @Size(max = 200)
        String nomeCompleto,

        @Size(max = 11)
        String cpf,

        LocalDate dataNascimento,

        @Email
        @Size(max = 254)
        String email,

        @Size(max = 30)
        String telefone,

        @Size(max = 255)
        String endereco,

        @Size(max = 50)
        String matricula,

        Long turmaId,

        @Size(max = 100)
        String moduloAtual,

        BigDecimal mediaGlobal,
        BigDecimal frequenciaPercentual,

        @Size(max = 30)
        String status,

        LocalDate dataInicioCurso,
        LocalDate dataFimCurso,
        Set<Long> areasInteresseIds
) {}