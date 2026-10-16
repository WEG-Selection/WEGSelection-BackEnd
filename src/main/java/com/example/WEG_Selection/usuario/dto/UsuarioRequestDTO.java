package com.example.WEG_Selection.usuario.dto;

import com.example.WEG_Selection.usuario.model.Usuario;
import com.example.WEG_Selection.usuario.model.enums.Role;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record UsuarioRequestDTO(
        @NotBlank String nome,
        @NotBlank @Email String email,
        @NotBlank String senhaHash,
        @NotBlank String matricula,
        Boolean ativo,
        @NotNull Role role,
        Long unidadeId
) {}
