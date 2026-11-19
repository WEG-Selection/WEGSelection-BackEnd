package com.example.WEG_Selection.curso.dto;

import jakarta.validation.constraints.Positive;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Dados aceitos na criação ou edição de um curso. Quando {@code ativo} não é informado,
 * a criação assume {@code true}.
 *
 * <p>Atende RF08-A1 e RF08-A2 (specs/003-oportunidades-e-requisitos).</p>
 *
 * @param nome              nome do curso
 * @param cargaHorariaHoras carga horária total em horas
 * @param ativo             indica se o curso está ativo
 */
@Schema(name = "CursoRequest", description = "Dados para criação ou edição de curso.")
public record CursoRequestDTO(
        @Schema(description = "Nome do curso.", example = "Desenvolvimento de Sistemas")
        @NotBlank(message = "O nome do curso é obrigatório")
        @Size(max = 200, message = "O nome deve ter no máximo 200 caracteres")
        String nome,

        @Schema(description = "Carga horária total em horas (maior que zero).", example = "1200", minimum = "1")
        @Positive(message = "A carga horária deve ser maior que zero")
        Integer cargaHorariaHoras,

        @Schema(description = "Indica se o curso está ativo; quando ausente assume true.", example = "true")
        Boolean ativo
) {}
