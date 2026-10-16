package com.example.WEG_Selection.usuario.dto;

import com.example.WEG_Selection.usuario.model.enums.Role;
import lombok.Builder;

public record UsuarioPermissoesResponseDTO(
        Long usuarioId,
        Role role
) {}
