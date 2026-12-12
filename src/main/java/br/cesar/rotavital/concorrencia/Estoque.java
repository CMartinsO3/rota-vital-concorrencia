package br.cesar.rotavital.concorrencia;

public interface Estoque {

    boolean reservar(String requisicaoId);

    int disponiveis();

    int totalReservas();

    default boolean regraRespeitada(int bolsasIniciais) {
        return disponiveis() == 0 && totalReservas() == bolsasIniciais;
    }
}