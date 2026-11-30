package com.gabeefranco.ui;

import java.math.BigDecimal;
import java.util.Locale;

public class Formatos {

    private Formatos() {
    }

    // Valor em reais sempre com 2 casas decimais, ex.: 150,00
    public static String moeda(BigDecimal valor) {
        return String.format(Locale.of("pt", "BR"), "%.2f", valor);
    }
}
