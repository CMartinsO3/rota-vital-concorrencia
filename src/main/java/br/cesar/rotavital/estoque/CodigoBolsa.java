package br.cesar.rotavital.estoque;

import java.util.regex.Pattern;

public record CodigoBolsa(String valor) {

    private static final Pattern FORMATO = Pattern.compile("B-\\d{3,}");

    public CodigoBolsa {
        if (valor == null || !FORMATO.matcher(valor).matches()) {
            throw new IllegalArgumentException("Código de bolsa inválido: " + valor);
        }
    }

    @Override
    public String toString() {
        return valor;
    }
}