package com.example.WEG_Selection.unidade.dto;

import com.example.WEG_Selection.turma.model.Turma;
import com.example.WEG_Selection.usuario.model.Usuario;
import jakarta.persistence.*;
import lombok.Builder;

import java.util.ArrayList;
import java.util.List;

@Builder
public record UnidadeResponseDTO(
      Long id,
      String nome,
      String sigla,
      String cidade,
      String estado,
      Boolean ativo,
      List<Usuario> usuarios,
      List<Turma> turmas
){}
