package br.cesar.rotavital.estoque;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;

public record Validade(LocalDate data) {

    public Validade {
        if (data == null) {
            throw new IllegalArgumentException("Validade não pode ser nula");
        }
    }

    public static Validade de(String texto) {
        try {
            return new Validade(LocalDate.parse(texto));
        } catch (DateTimeParseException | NullPointerException e) {
            throw new IllegalArgumentException("Validade inválida: " + texto);
        }
    }

    public boolean vencidaEm(LocalDateTime agora) {
        return agora.toLocalDate().isAfter(data);
    }
}