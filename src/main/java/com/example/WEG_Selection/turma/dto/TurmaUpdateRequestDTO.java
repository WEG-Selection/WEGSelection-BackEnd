package com.example.WEG_Selection.turma.dto;

import com.example.WEG_Selection.aprendiz.model.Aprendiz;
import com.example.WEG_Selection.curso.model.Curso;
import com.example.WEG_Selection.turma.model.enums.Status;
import com.example.WEG_Selection.unidade.model.Unidade;

import java.util.Set;

/**
 * Dados aceitos na atualização parcial de uma turma. A troca de coordenador e
 * gestor (RF04-A7) ainda não é aceita aqui.
 *
 * <p>Atende RF04-A5 (specs/001-aprendizes-e-turmas).</p>
 */
public record TurmaUpdateRequestDTO (
      String codigo,
      Curso curso,
      Unidade unidade,
      Set<Aprendiz> aprendizes,
      Status status
){}
