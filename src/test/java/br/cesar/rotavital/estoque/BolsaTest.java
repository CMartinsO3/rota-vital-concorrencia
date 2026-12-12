package br.cesar.rotavital.estoque; 
import org.junit.jupiter.api.BeforeEach; 
import org.junit.jupiter.api.Test; 
import java.time.LocalDateTime; 
import static org.junit.jupiter.api.Assertions.*; 

/** Testes unitários do agregado: sem banco, sem Spring, só Java + JUnit. */ 

class BolsaTest { 
    private static final LocalDateTime AGORA = LocalDateTime.of(2026, 12, 10, 
    10, 0); 
    private Bolsa bolsa; 

    @BeforeEach 
    void criarBolsa() { 
        bolsa = new Bolsa(new CodigoBolsa("B-001"), new TipoSanguineo("O-"), Validade.de("2026-12-30")); 
    } 

    @Test 
    void bolsaNovaEstaDisponivel() { 
        assertEquals(StatusBolsa.DISPONIVEL, bolsa.status()); 
    } 

    @Test 
    void reservaBolsaDisponivel() { 
        assertTrue(bolsa.reservar("REQ-1", AGORA)); 
        assertEquals(StatusBolsa.RESERVADA, bolsa.status()); 
        assertEquals("REQ-1", bolsa.requisicaoId()); 
    } 


    @Test 
    void recusaBolsaJaReservadaPorOutraRequisicao() { 
        bolsa.reservar("REQ-1", AGORA); 
    
        var erro = assertThrows(ReservaRecusadaException.class, 
            () -> bolsa.reservar("REQ-2", AGORA)); 
        assertEquals("Bolsa já reservada", erro.getMessage()); 
        assertEquals("REQ-1", bolsa.requisicaoId()); // a primeira reserva continua valendo 
    } 

    @Test 
    void mesmaRequisicaoDuasVezesEhIdempotente() { 
        assertTrue(bolsa.reservar("REQ-1", AGORA)); 
        long versaoDepoisDaPrimeira = bolsa.versao(); 
        
        assertFalse(bolsa.reservar("REQ-1", AGORA)); // mensagem repetida: não muda nada 
    
        assertEquals(StatusBolsa.RESERVADA, bolsa.status()); 
        assertEquals(versaoDepoisDaPrimeira, bolsa.versao()); 
    }
 
    @Test 
    void recusaBolsaVencida() { 
        var depoisDaValidade = LocalDateTime.of(2026, 12, 31, 8, 0); 
        
        var erro = assertThrows(ReservaRecusadaException.class, 
            () -> bolsa.reservar("REQ-1", depoisDaValidade));

        assertEquals("Bolsa vencida", erro.getMessage()); 
        assertEquals(StatusBolsa.DISPONIVEL, bolsa.status()); 
    }

    @Test 
    void recusaBolsaDescartada() { 
        bolsa.descartar(); 
        
        var erro = assertThrows(ReservaRecusadaException.class, 
        () -> bolsa.reservar("REQ-1", AGORA)); 

        assertEquals("Bolsa descartada", erro.getMessage()); 
    }

    @Test 
    void recusaBolsaExpedida() { 
        bolsa.reservar("REQ-1", AGORA); 
        bolsa.expedir(); 

        assertThrows(ReservaRecusadaException.class, () -> bolsa.reservar("REQ-2", AGORA)); 
    } 

    @Test 
    void requisicaoVaziaEhRecusada() { 
        assertThrows(IllegalArgumentException.class, () -> bolsa.reservar(" ", AGORA)); 
    } 

    @Test 
    void soBolsaReservadaPodeSerExpedida() { 
        assertThrows(IllegalStateException.class, () -> bolsa.expedir()); 
    } 
}