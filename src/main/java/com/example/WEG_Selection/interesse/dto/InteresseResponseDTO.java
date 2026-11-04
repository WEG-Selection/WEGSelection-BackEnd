package com.example.WEG_Selection.interesse.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;
import lombok.Getter;
import lombok.Setter;

import java.util.UUID;

/**
 * Representação de uma área de interesse devolvida pela API.
 *
 * <p>Atende RF05-A7 (specs/002-conversas-e-interesses).</p>
 */
@Builder
@Getter
@Setter
@Schema(name = "Interesse", description = "Área de interesse mantida pelo sistema.")
public class InteresseResponseDTO {

    @Schema(description = "Identificador da área de interesse", example = "1")
    private Long id;

    @Schema(description = "Nome da área de interesse", example = "Programação Back-End")
    private String nome;

    @Schema(description = "Descrição da área de interesse", example = "Desenvolvimento de APIs e serviços")
    private String descricao;

    @Schema(description = "Indica se a área está ativa", example = "true")
    private boolean ativo;
}
