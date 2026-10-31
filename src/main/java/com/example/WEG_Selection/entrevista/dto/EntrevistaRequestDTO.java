package com.example.WEG_Selection.entrevista.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.time.OffsetDateTime;

public record EntrevistaRequestDTO(
        @NotNull(message = "O ID da indicação é obrigatório")
        Long indicacaoId,

        Long agendadoPorId,
        OffsetDateTime dataHora,

        @Size(max = 255)
        String localEntrevista,

        String gestor,

        String observacao,
        String status
) {}