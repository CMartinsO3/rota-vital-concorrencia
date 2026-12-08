package br.cesar.rotavital.estoque;

import java.util.Set;

public record TipoSanguineo(String valor) {

    private static final Set<String> VALIDOS =
            Set.of("A+", "A-", "B+", "B-", "AB+", "AB-", "O+", "O-");

    public TipoSanguineo {
        if (valor == null || !VALIDOS.contains(valor)) {
            throw new IllegalArgumentException("Tipo sanguíneo inválido: " + valor);
        }
    }

    @Override
    public String toString() {
        return valor;
    }
}