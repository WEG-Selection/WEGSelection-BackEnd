package com.example.WEG_Selection.aprendiz.dto;

import java.math.BigDecimal;

public record NotaResponseDTO(
        String codigoMateria,
        String nomeMateria,
        BigDecimal nota
) {}