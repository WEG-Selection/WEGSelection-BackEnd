package com.example.WEG_Selection.usuario.dto;

import com.example.WEG_Selection.usuario.model.enums.Role;
import lombok.Builder;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Builder
public record UsuarioResponseDTO(
        UUID id,
        String nome,
        String email,
        String matricula,
        Boolean ativo,
        Role role,
        LocalDateTime criadoEm,
        LocalDateTime atualizadoEm,
        List<UnidadeResponseDTO> unidades,
        List<TurmaResponseDTO> turmas
) {}