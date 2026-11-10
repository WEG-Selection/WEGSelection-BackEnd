package com.example.WEG_Selection.curso.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Dados aceitos na criação ou edição de um curso.
 *
 * <p>Atende RF08-A1 (specs/003-oportunidades-e-requisitos).</p>
 *
 * @param nome              nome do curso
 * @param cargaHorariaHoras carga horária total em horas
 * @param ativo             indica se o curso está ativo
 */
@Schema(name = "CursoRequest", description = "Dados para criação ou edição de curso.")
public record CursoRequestDTO(
        @NotBlank(message = "O nome do curso é obrigatório")
        @Size(max = 200, message = "O nome deve ter no máximo 200 caracteres")
        @Schema(description = "Nome do curso.", example = "Desenvolvimento de Sistemas")
        String nome,

        @Schema(description = "Carga horária total em horas.", example = "1200")
        Integer cargaHorariaHoras,

        @Schema(description = "Indica se o curso está ativo; quando omitido assume verdadeiro.",
                example = "true")
        Boolean ativo
) {}
