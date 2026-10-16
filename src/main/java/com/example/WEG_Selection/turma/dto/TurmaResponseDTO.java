package com.example.WEG_Selection.turma.dto;

import com.example.WEG_Selection.aprendiz.model.Aprendiz;
import com.example.WEG_Selection.curso.model.Curso;
import com.example.WEG_Selection.turma.model.enums.Status;
import com.example.WEG_Selection.unidade.model.Unidade;
import com.example.WEG_Selection.usuario.model.Usuario;
import jakarta.persistence.*;
import lombok.Builder;

import java.time.LocalDate;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

@Builder
public record TurmaResponseDTO(
    Long id,
    String codigo,
    Integer ano,
    Curso curso,
    Unidade unidade,
    Usuario gestor,
    Usuario coordenador,
    Set<Aprendiz> aprendizes,
    LocalDate dataInicio,
    LocalDate dataFim,
    Status status
){}