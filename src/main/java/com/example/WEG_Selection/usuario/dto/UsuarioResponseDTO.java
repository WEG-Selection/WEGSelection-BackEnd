package com.example.WEG_Selection.usuario.dto;

import com.example.WEG_Selection.unidade.dto.UnidadeResponseDTO;
import com.example.WEG_Selection.unidade.model.Unidade;
import com.example.WEG_Selection.usuario.model.enums.Role;
import lombok.Builder;

import java.time.LocalDateTime;

@Builder
public record UsuarioResponseDTO(
        Long id,
        String nome,
        String email,
        String matricula,
        Boolean ativo,
        Role role,
        UnidadeResponseDTO unidade,
        LocalDateTime criadoEm,
        LocalDateTime atualizadoEm
) {}
