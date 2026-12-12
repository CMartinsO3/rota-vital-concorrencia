package br.cesar.rotavital.concorrencia;

import java.util.concurrent.Executors;
import java.util.function.IntFunction;


public final class Simulacao {
    public static final int BOLSAS = 10;
    public static final int HOSPITAIS = 8;
    public static final int PEDIDOS_POR_HOSPITAL = 25;

    public record Resultado(int rodadas, int violacoes, long tempoMs) {
    }

    private Simulacao() {
    }

    /**
     * @param fabrica cria um estoque novo a cada rodada (ex.:
     *                EstoqueInseguro::new)
     * @param threads tamanho do pool (1, 2, 4 ou 8)
     * @param rodadas quantas vezes repetir a simulação
     */
    public static Resultado executar(IntFunction<Estoque> fabrica, int threads, int rodadas) {
        int violacoes = 0;
        long inicio = System.nanoTime();
        for (int rodada = 0; rodada < rodadas; rodada++) {
            Estoque estoque = fabrica.apply(BOLSAS);
            try (var pool = Executors.newFixedThreadPool(threads)) {
                for (int h = 1; h <= HOSPITAIS; h++) {
                    String hospital = "H-" + h;
                    pool.submit(() -> {
                        for (int i = 0; i < PEDIDOS_POR_HOSPITAL; i++) {
                            estoque.reservar(hospital + "/REQ-" + i);
                        }
                    });
                }
            } // close() espera todas as tarefas terminarem
            if (!estoque.regraRespeitada(BOLSAS)) {
                violacoes++;
            }
        }
        long tempoMs = (System.nanoTime() - inicio) / 1_000_000;
        return new Resultado(rodadas, violacoes, tempoMs);
    }
}