package com.example.WEG_Selection.oportunidade.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Set;

public record OportunidadeRequestDTO(
        @NotBlank(message = "O título é obrigatório")
        @Size(max = 200)
        String titulo,

        String descricao,
        Integer quantidadeVagas,
        String area,
        String localTrabalho,
        String turno,
        LocalDate dataRecebimento,
        LocalDate prazoIndicacao,
        String perfilPesos,
        Long criadoPorId,
        String status,
        Set<Long> coordenadoresIds,
        List<OportunidadeRequisitoDTO> requisitos
) {}