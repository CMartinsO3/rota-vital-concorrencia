package br.cesar.rotavital.estoque;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

class ObjetosDeValorTest {

    // ---------- CodigoBolsa ----------

    @Test
    void codigoValidoEhAceito() {
        assertEquals("B-001", new CodigoBolsa("B-001").valor());
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"001", "B-1", "X-001", "b-001", "B-00A"})
    void codigoInvalidoEhRecusado(String valor) {
        assertThrows(IllegalArgumentException.class, () -> new CodigoBolsa(valor));
    }

    @Test
    void codigosComMesmoValorSaoIguais() {
        assertEquals(new CodigoBolsa("B-001"), new CodigoBolsa("B-001"));
    }

    // ---------- TipoSanguineo ----------

    @ParameterizedTest
    @ValueSource(strings = {"A+", "A-", "B+", "B-", "AB+", "AB-", "O+", "O-"})
    void osOitoTiposSaoAceitos(String valor) {
        assertEquals(valor, new TipoSanguineo(valor).valor());
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"O", "C+", "o-", "AB"})
    void tipoInvalidoEhRecusado(String valor) {
        assertThrows(IllegalArgumentException.class, () -> new TipoSanguineo(valor));
    }

    // ---------- Validade ----------

    @Test
    void validadeNulaEhRecusada() {
        assertThrows(IllegalArgumentException.class, () -> new Validade(null));
    }

    @Test
    void validadeEmTextoInvalidoEhRecusada() {
        assertThrows(IllegalArgumentException.class, () -> Validade.de("30/12/2026"));
    }

    @Test
    void bolsaValeAteOFimDoDiaDaValidade() {
        var validade = new Validade(LocalDate.of(2026, 12, 30));
        assertFalse(validade.vencidaEm(LocalDateTime.of(2026, 12, 30, 23, 59)));
        assertTrue(validade.vencidaEm(LocalDateTime.of(2026, 12, 31, 0, 0)));
    }
}