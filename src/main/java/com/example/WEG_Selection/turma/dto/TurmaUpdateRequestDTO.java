package com.example.WEG_Selection.turma.dto;

import com.example.WEG_Selection.aprendiz.model.Aprendiz;
import com.example.WEG_Selection.curso.model.Curso;
import com.example.WEG_Selection.turma.model.enums.Status;
import com.example.WEG_Selection.unidade.model.Unidade;
import com.example.WEG_Selection.usuario.model.Usuario;

import java.util.Set;

public record TurmaUpdateRequestDTO (
      String codigo,
      Curso curso,
      Unidade unidade,
      Usuario gestor,
      Usuario coordenador,
      Set<Aprendiz> aprendizes,
      Status status
){}
