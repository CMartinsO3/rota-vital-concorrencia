package br.cesar.rotavital.concorrencia;

import br.cesar.rotavital.estoque.Bolsa;
import java.util.ArrayList;
import java.util.List;

/**
 * Correção 1: EXCLUSÃO MÚTUA com synchronized.
 * 
 * O método inteiro é a seção crítica: procurar uma bolsa disponível,
 * reservá-la e registrar a reserva acontecem como um bloco só.
 * Enquanto uma thread está dentro, as outras esperam o monitor
 * (o "cadeado" do objeto this) ser liberado.
 * 
 * O estoque guarda objetos Bolsa e quem aplica a regra de negócio
 * é o agregado (bolsa.reservar). O synchronized cuida só da concorrência.
 */

    public class EstoqueSincronizado implements Estoque {
        private final List<Bolsa> bolsas;
        private final List<String> reservas = new ArrayList<>();

        public EstoqueSincronizado(int quantidade) {
            this.bolsas = LoteDeBolsas.criar(quantidade);
        }

    @Override 
    public synchronized boolean reservar(String requisicaoId) { 
        // --- início da seção crítica 
        // Idempotência: se esta requisição já tem bolsa, não pega outra. 
        for (Bolsa bolsa : bolsas) { 
            if (bolsa.jaReservadaPara(requisicaoId)) { 
                return true; 
            } 
        } 
        for (Bolsa bolsa : bolsas) { 
            if (bolsa.disponivel()) { 
                Thread.yield();                      // mesma "janela" da versão insegura 
                bolsa.reservar(requisicaoId, LoteDeBolsas.AGORA); 
                reservas.add(requisicaoId); 
                return true; 
            } 
        }   
        return false;                                // --- fim da seção crítica 
    }

    @Override
    public synchronized int disponiveis() {
        return (int) bolsas.stream().filter(Bolsa::disponivel).count();
    }

    @Override
    public synchronized int totalReservas() {
        return reservas.size();
    }
}