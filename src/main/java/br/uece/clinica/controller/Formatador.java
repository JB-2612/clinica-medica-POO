package br.uece.clinica.controller;

import br.uece.clinica.service.ErroClinica;
import java.math.BigDecimal;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Set;


public class Formatador {
    private static final Locale PT_BR = Locale.forLanguageTag("pt-BR");
    private static final DateTimeFormatter DATA = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter DATA_HORA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    public static String data(LocalDate data) {
        return DATA.format(data);
    }

    public static String dataHora(LocalDateTime dataHora) {
        return DATA_HORA.format(dataHora);
    }

    public static String dinheiro(BigDecimal valor) {
        return NumberFormat.getCurrencyInstance(PT_BR).format(valor);
    }

    public static String nota(double media) {
        return String.format(PT_BR, "%.1f ★", media);
    }

    public static String estrelas(int quantidade) {
        return "★".repeat(quantidade);
    }

    public static int lerIdade(String texto) {
        try {
            return Integer.parseInt(texto.trim());
        } catch (RuntimeException erro) {
            throw new ErroClinica("Informe uma idade numérica válida.");
        }
    }

    public static BigDecimal lerValor(String texto) {
        try {
            return new BigDecimal(texto.trim().replace(",", "."));
        } catch (RuntimeException erro) {
            throw new ErroClinica("Informe um valor numérico válido, como 200.00.");
        }
    }

    
    public static Set<String> lerPlanos(String texto) {
        Set<String> planos = new LinkedHashSet<>();
        for (String parte : texto.split(",")) {
            if (!parte.isBlank()) planos.add(parte.trim());
        }
        return planos;
    }
}
