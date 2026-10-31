package com.example.WEG_Selection.aprendiz.model;

import com.example.WEG_Selection.aprendiz.model.enums.Materia;
import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import lombok.*;

import java.math.BigDecimal;

@Embeddable
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class NotaMateria {

    @Enumerated(EnumType.STRING)
    @Column(name = "materia", nullable = false)
    private Materia materia;

    @Column(name = "nota", precision = 4, scale = 2, nullable = false)
    private BigDecimal nota;
}