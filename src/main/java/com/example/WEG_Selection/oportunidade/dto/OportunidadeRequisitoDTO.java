package com.example.WEG_Selection.oportunidade.dto;

import java.math.BigDecimal;
import java.util.Set;

public record OportunidadeRequisitoDTO(
        Long id,
        String descricao,
        String tipo,
        Boolean obrigatorio,
        BigDecimal notaMinima,
        Set<Long> disciplinasIds
) {}