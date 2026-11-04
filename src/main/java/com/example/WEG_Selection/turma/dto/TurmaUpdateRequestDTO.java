package com.example.WEG_Selection.turma.dto;

import com.example.WEG_Selection.aprendiz.model.Aprendiz;
import com.example.WEG_Selection.curso.model.Curso;
import com.example.WEG_Selection.turma.model.enums.Status;
import com.example.WEG_Selection.unidade.model.Unidade;
import io.swagger.v3.oas.annotations.media.Schema;

import java.util.Set;

/**
 * Dados aceitos na atualização parcial de uma turma. A troca de coordenador e
 * gestor (RF04-A7) ainda não é aceita aqui.
 *
 * <p>Atende RF04-A5 (specs/001-aprendizes-e-turmas).</p>
 *
 * @param codigo     código da turma
 * @param curso      curso da turma
 * @param unidade    unidade da turma
 * @param aprendizes aprendizes vinculados à turma
 * @param status     status da turma
 */
@Schema(name = "TurmaUpdateRequest", description = "Dados aceitos na atualização parcial de uma turma.")
public record TurmaUpdateRequestDTO (
      @Schema(description = "Código da turma.", example = "MI-80")
      String codigo,

      @Schema(description = "Curso da turma.")
      Curso curso,

      @Schema(description = "Unidade da turma.")
      Unidade unidade,

      @Schema(description = "Aprendizes vinculados à turma.")
      Set<Aprendiz> aprendizes,

      @Schema(description = "Status da turma.", example = "ATIVA")
      Status status
){}
