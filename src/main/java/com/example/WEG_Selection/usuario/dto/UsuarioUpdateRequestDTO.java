package com.example.WEG_Selection.usuario.dto;

import com.example.WEG_Selection.turma.dto.TurmaResponseDTO;
import com.example.WEG_Selection.unidade.dto.UnidadeResponseDTO;
import com.example.WEG_Selection.unidade.model.Unidade;
import com.example.WEG_Selection.usuario.model.enums.Role;
import lombok.Builder;

import java.time.LocalDateTime;
import java.util.Set;

public record UsuarioUpdateRequestDTO (
    String nome,
    String email,
    String matricula,
    Boolean ativo,
    Role role,
    LocalDateTime criadoEm,
    LocalDateTime atualizadoEm,
    UnidadeResponseDTO unidade,
    Set<TurmaResponseDTO> turmas
) {}
