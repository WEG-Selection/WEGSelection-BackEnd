package com.example.WEG_Selection.interesse.dto;

import lombok.Builder;
import lombok.Getter;
import lombok.Setter;

import java.util.UUID;
@Builder
@Getter
@Setter
public class InteresseResponseDTO {

    private Long id;
    private String nome;
    private String descricao;
    private boolean ativo;
}
