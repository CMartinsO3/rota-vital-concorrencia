package br.cesar.rotavital.concorrencia;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/** Garante que as duas correções fecham 100 rodadas sem violação. */
class EstoqueConcorrenciaTest {
    @Test
    void synchronizedNaoTemViolacaoEm100Rodadas() {
        var r = Simulacao.executar(EstoqueSincronizado::new, 8, 100);
        assertEquals(0, r.violacoes());
    }

    @Test
    void filaConcorrenteNaoTemViolacaoEm100Rodadas() {
        var r = Simulacao.executar(EstoqueConcorrente::new, 8, 100);
        assertEquals(0, r.violacoes());
    }

    @Test
    void mesmaRequisicaoRepetidaNaoReservaDuasBolsas() {
        var estoque = new EstoqueSincronizado(10);
        assertTrue(estoque.reservar("REQ-1"));
        assertTrue(estoque.reservar("REQ-1")); // mensagem duplicada da fila
        assertEquals(1, estoque.totalReservas());
        assertEquals(9, estoque.disponiveis());
    }

    @Test
    void produtorConsumidorNaoPerdePedidoETermina() throws InterruptedException {
        var rel = ProdutorConsumidor.executar(8, 25, 2, 10);
        assertEquals(200, rel.processados());
        assertEquals(10, rel.reservados());
        assertEquals(190, rel.recusados());
        assertEquals(0, rel.disponiveisNoFim());
        assertTrue(rel.semPerda());
    }
}