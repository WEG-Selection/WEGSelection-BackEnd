package com.example.WEG_Selection.compartilhado;

import org.junit.jupiter.api.Tag;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Marca um teste que reproduz uma não conformidade ainda aberta no Relatório de Não
 * Conformidades (Anexo B). O teste descreve o comportamento CORRETO e, por isso, falha
 * enquanto o defeito existir.
 *
 * <p>Esses testes ficam fora do gate padrão ({@code mvn test}/{@code mvn verify}) e rodam
 * com {@code mvn test -Pnao-conformidades}. Quando o defeito for corrigido, remove-se a
 * anotação e o teste passa a valer como regressão.</p>
 */
@Target({ElementType.TYPE, ElementType.METHOD})
@Retention(RetentionPolicy.RUNTIME)
@Documented
@Tag(NaoConformidade.TAG)
public @interface NaoConformidade {

    /** Tag JUnit usada pelo Maven Surefire para incluir/excluir estes testes. */
    String TAG = "nao-conformidade";

    /**
     * ID da não conformidade no relatório (ex.: {@code "NC-03"}).
     *
     * @return o identificador da não conformidade
     */
    String value();
}
