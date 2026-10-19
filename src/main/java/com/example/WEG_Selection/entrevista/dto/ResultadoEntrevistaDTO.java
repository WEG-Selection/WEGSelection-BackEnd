package com.example.WEG_Selection.entrevista.dto;

import com.example.WEG_Selection.usuario.dto.UsuarioResponseDTO;
import org.springframework.cglib.core.Local;

import java.time.LocalDate;
import java.time.OffsetDateTime;

public record ResultadoEntrevistaDTO(
        Long id,
        String resultado,
        String observacao,
        UsuarioResponseDTO registradoPor,
        OffsetDateTime registradoEm
) {}