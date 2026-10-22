package com.example.WEG_Selection.interesse.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class InteresseRequestDTO {
    @NotBlank(message = "O nome é obrigatório")
    @Size(max = 120, message = "O nome deve ter no maximo 120 caracteres")
    private String nome;

    @Size(max = 225, message = "A descrição deve ter no maximo 255 caracteres")
    private String descricao;
}
