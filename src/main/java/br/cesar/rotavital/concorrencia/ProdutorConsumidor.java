package br.cesar.rotavital.concorrencia;

import java.util.ArrayList;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.atomic.AtomicInteger;


public final class ProdutorConsumidor {
    record Pedido(String hospital, String requisicaoId) {
    }

    /** Mensagem de parada (poison pill). Comparada por referência (==). */
    static final Pedido PARADA = new Pedido("-", "PARADA");

    public record Relatorio(int enviados, int processados, int reservados,
            int recusados,
            int disponiveisNoFim) {
        public boolean semPerda() {
            return enviados == processados && processados == reservados +
                    recusados;
        }
    }

    private ProdutorConsumidor() {
    }

    public static Relatorio executar(int hospitais, int pedidosPorHospital,
            int atendentes,
            int bolsas) throws InterruptedException {
        BlockingQueue<Pedido> fila = new ArrayBlockingQueue<>(20);
        Estoque estoque = new EstoqueSincronizado(bolsas);
        var processados = new AtomicInteger();
        var reservados = new AtomicInteger();
        var recusados = new AtomicInteger();
        // Consumidores
        var consumidores = new ArrayList<Thread>();
        for (int a = 1; a <= atendentes; a++) {
            consumidores.add(Thread.ofPlatform().name("atendente-" +
                    a).start(() -> {
                        try {
                            while (true) {
                                Pedido pedido = fila.take(); // bloqueia se a fila está vazia
                                if (pedido == PARADA)
                                    break; // mensagem de parada
                                processados.incrementAndGet();
                                if (estoque.reservar(pedido.requisicaoId())) {
                                    reservados.incrementAndGet();
                                } else {
                                    recusados.incrementAndGet();
                                }
                            }
                        } catch (InterruptedException e) {
                            Thread.currentThread().interrupt();
                        }
                    }));
        }
        // Produtores
        var produtores = new ArrayList<Thread>();
        for (int h = 1; h <= hospitais; h++) {
            String hospital = "H-" + h;
            produtores.add(Thread.ofPlatform().name(hospital).start(() -> {
                try {
                    for (int i = 0; i < pedidosPorHospital; i++) {
                        fila.put(new Pedido(hospital, hospital + "/REQ-" +
                                i)); // bloqueia se cheia
                    }
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }));
        }
        for (Thread p : produtores)
            p.join(); // todos os pedidos já estão na fila
        for (int a = 0; a < atendentes; a++)
            fila.put(PARADA); // uma parada por atendente
        for (Thread c : consumidores)
            c.join(); // programa termina
        return new Relatorio(hospitais * pedidosPorHospital,
                processados.get(),
                reservados.get(), recusados.get(), estoque.disponiveis());
    }
}
