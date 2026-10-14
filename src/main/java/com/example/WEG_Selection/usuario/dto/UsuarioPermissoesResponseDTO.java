package com.example.WEG_Selection.usuario.dto;

import com.example.WEG_Selection.usuario.model.enums.Role;
import lombok.Builder;

import java.util.Set;
import java.util.UUID;

@Builder
public record UsuarioPermissoesResponseDTO(
        UUID usuarioId,
        Role role
) {}
