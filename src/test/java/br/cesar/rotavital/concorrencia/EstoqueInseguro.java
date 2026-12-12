package br.cesar.rotavital.concorrencia;

import java.util.ArrayList;
import java.util.List;

public class EstoqueInseguro implements Estoque {
    int disponiveis;
    final List<String> reservas = new ArrayList<>();

    public EstoqueInseguro(int bolsas) {
        disponiveis = bolsas;
    }

    @Override
    public boolean reservar(String requisicaoId) {
        if (disponiveis > 0) { // verifica...
            Thread.yield(); // (alarga a janela da corrida)
            disponiveis--; // ...e só depois age
            reservas.add(requisicaoId);
            return true;
        }
        return false;
    }

    @Override
    public int disponiveis() {
        return disponiveis;
    }

    @Override 
    public int totalReservas() { 
        return reservas.size(); 
    }
}