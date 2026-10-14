package com.example.WEG_Selection.usuario.dto;

import com.example.WEG_Selection.usuario.model.enums.Role;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

public record UsuarioUpdateRequestDTO (
    String nome,
    String email,
    String matricula,
    Boolean ativo,
    Role role,
    LocalDateTime criadoEm,
    LocalDateTime atualizadoEm,
    Set<UnidadeResponseDTO> unidades,
    Set<TurmaResponseDTO> turmas
) {}
