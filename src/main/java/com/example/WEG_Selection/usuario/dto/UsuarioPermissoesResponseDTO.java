package com.example.WEG_Selection.usuario.dto;

import com.example.WEG_Selection.usuario.model.enums.Role;

import java.util.Set;
import java.util.UUID;

public record UsuarioPermissoesResponseDTO(
        UUID usuarioId,
        Role role
) {}
