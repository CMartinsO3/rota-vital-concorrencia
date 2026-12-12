package br.cesar.rotavital;

import br.cesar.rotavital.concorrencia.Estoque;
import br.cesar.rotavital.concorrencia.EstoqueConcorrente;
import br.cesar.rotavital.concorrencia.EstoqueInseguro;
import br.cesar.rotavital.concorrencia.EstoqueSincronizado;
import br.cesar.rotavital.concorrencia.ProdutorConsumidor;
import br.cesar.rotavital.concorrencia.Simulacao;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.IntFunction;

/** Imprime o relatório da Parte 1. É o que roda no docker run. */
public class App {
    private static final int RODADAS = 100;
    private static final int[] THREADS = { 1, 2, 4, 8 };

    public static void main(String[] args) throws InterruptedException {
        Map<String, IntFunction<Estoque>> versoes = new LinkedHashMap<>();
        versoes.put("Sem proteção", EstoqueInseguro::new);
        versoes.put("synchronized", EstoqueSincronizado::new);
        versoes.put("ConcurrentLinkedQueue", EstoqueConcorrente::new);
        System.out.println("=== Rota Vital: reserva concorrente de bolsas O- ===");
        System.out.printf("Cenário: %d bolsas, %d hospitais x %d pedidos, %d rodadas%n%n",
                Simulacao.BOLSAS, Simulacao.HOSPITAIS,
                Simulacao.PEDIDOS_POR_HOSPITAL, RODADAS);
        // 1 e 2) Corrida e correções, com 8 threads
        System.out.println("1) Violações em " + RODADAS + " rodadas (8 threads)");
        for (var v : versoes.entrySet()) {
            var r = Simulacao.executar(v.getValue(), 8, RODADAS);
            System.out.printf("   %-22s %3d violações%n", v.getKey(),
                    r.violacoes());
        }
        // Aquecimento da JVM (JIT) para a medição ficar mais justa
        for (var f : versoes.values())
            Simulacao.executar(f, 4, 50);
        // 3) Medição
        System.out.println();
        System.out.println("2) Tempo total de " + RODADAS + " rodadas (ms) | violações");
        System.out.printf("   %-22s", "Versão \\ Threads");
        for (int t : THREADS)
            System.out.printf("%14d", t);
        System.out.println();
        for (var v : versoes.entrySet()) {
            System.out.printf("   %-22s", v.getKey());
            for (int t : THREADS) {
                var r = Simulacao.executar(v.getValue(), t, RODADAS);
                System.out.printf("%14s", r.tempoMs() + " ms | " +
                        r.violacoes());
            }
            System.out.println();
        }
        // 4) Produtor e consumidor
        System.out.println();
        System.out.println("3) Produtor/consumidor (8 hospitais -> BlockingQueue -> 2 atendentes)");
        var rel = ProdutorConsumidor.executar(8, 25, 2, Simulacao.BOLSAS);
        System.out.printf("   enviados=%d processados=%d reservados=%d recusados=%d disponíveis=%d%n",
                rel.enviados(), rel.processados(), rel.reservados(),
                rel.recusados(),
                rel.disponiveisNoFim());
        System.out.println("   Nenhum pedido perdido? " + (rel.semPerda() ? "SIM" : "NÃO"));
        System.out.println("   Programa terminou: os 2 atendentes receberam a mensagem de parada.");
    }
}