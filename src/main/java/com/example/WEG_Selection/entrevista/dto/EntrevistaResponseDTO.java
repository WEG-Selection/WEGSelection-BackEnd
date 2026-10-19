package com.example.WEG_Selection.entrevista.dto;

import com.example.WEG_Selection.usuario.dto.UsuarioResponseDTO;
import lombok.Builder;

import java.time.LocalDate;
import java.time.OffsetDateTime;

@Builder
public record EntrevistaResponseDTO(
        Long id,
        Long indicacaoId,
        UsuarioResponseDTO agendadoPor,
        LocalDate dataHora,
        String localEntrevista,
        String observacao,
        String status,
        LocalDate criadoEm,
        LocalDate atualizadoEm,
        ResultadoEntrevistaDTO resultado
) {}