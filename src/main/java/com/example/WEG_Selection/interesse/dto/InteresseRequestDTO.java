package com.example.WEG_Selection.interesse.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/**
 * Corpo de cadastro e de atualização de uma área de interesse.
 *
 * <p>O nome é obrigatório; a descrição é opcional. Atende RF05-A7
 * (specs/002-conversas-e-interesses).</p>
 */
@Getter
@Setter
public class InteresseRequestDTO {

    @Schema(description = "Nome da área de interesse", example = "Programação Back-End", maxLength = 120)
    @NotBlank(message = "O nome é obrigatório")
    @Size(max = 120, message = "O nome deve ter no maximo 120 caracteres")
    private String nome;

    @Schema(description = "Descrição opcional da área de interesse", example = "Desenvolvimento de APIs e serviços", maxLength = 225)
    @Size(max = 225, message = "A descrição deve ter no maximo 255 caracteres")
    private String descricao;
}
