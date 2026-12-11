package br.cesar.rotavital.estoque;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

class BolsaTest {

    private static final LocalDateTime AGORA = LocalDateTime.of(2026, 12, 10, 10, 0);

    private Bolsa bolsa;

    @BeforeEach
    void criarBolsa() {
        bolsa = new Bolsa(new CodigoBolsa("B-001"), new TipoSanguineo("O-"),
                Validade.de("2026-12-30"));
    }

    @Test
    void reservaBolsaDisponivel() {
        assertTrue(bolsa.reservar("REQ-1", AGORA));
        assertEquals(StatusBolsa.RESERVADA, bolsa.status());
    }

    @Test
    void recusaBolsaJaReservadaPorOutraRequisicao() {
        bolsa.reservar("REQ-1", AGORA);

        var erro = assertThrows(ReservaRecusadaException.class,
                () -> bolsa.reservar("REQ-2", AGORA));

        assertEquals("Bolsa já reservada", erro.getMessage());
    }
}