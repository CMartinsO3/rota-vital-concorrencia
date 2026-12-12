package br.cesar.rotavital.concorrencia;

import br.cesar.rotavital.estoque.Bolsa;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;

public class EstoqueConcorrente implements Estoque {
    private final Queue<Bolsa> disponiveis;
    private final Queue<Bolsa> reservadas = new ConcurrentLinkedQueue<>();

    public EstoqueConcorrente(int quantidade) {
        this.disponiveis = new ConcurrentLinkedQueue<>(LoteDeBolsas.criar(quantidade));
    }

    @Override 
    public boolean reservar(String requisicaoId) { 
        Bolsa bolsa = disponiveis.poll();   // retirada atômica 
        if (bolsa == null) { 
        return false;                   // acabou o estoque 
    } 
    Thread.yield();                     // mesma "janela" da versão insegura 
    bolsa.reservar(requisicaoId, LoteDeBolsas.AGORA); // só esta thread tem a bolsa 
    reservadas.add(bolsa); 
    return true; 
    }

    @Override
    public int disponiveis() {
        return disponiveis.size();
    }

    @Override
    public int totalReservas() {
        return reservadas.size();
    }
}