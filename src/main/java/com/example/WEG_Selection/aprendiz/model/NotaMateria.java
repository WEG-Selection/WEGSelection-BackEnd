package com.example.WEG_Selection.aprendiz.model;

import com.example.WEG_Selection.aprendiz.model.enums.Materia;
import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import lombok.*;

import java.math.BigDecimal;

/**
 * Nota de um aprendiz em uma matéria, embutida na entidade {@link Aprendiz}.
 *
 * <p>Atende RF07-A6 (specs/001-aprendizes-e-turmas).</p>
 */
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