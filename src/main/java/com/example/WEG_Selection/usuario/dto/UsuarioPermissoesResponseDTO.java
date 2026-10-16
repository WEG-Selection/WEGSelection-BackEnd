package com.example.WEG_Selection.usuario.dto;

import com.example.WEG_Selection.unidade.dto.UnidadeResponseDTO;
import com.example.WEG_Selection.usuario.model.enums.Role;

import java.util.Set;

public record UsuarioPermissoesResponseDTO(
        Long id,
        String nome,
        Role role,
        Long unidadeId,
        Set<Long> turmasIds
) {}
