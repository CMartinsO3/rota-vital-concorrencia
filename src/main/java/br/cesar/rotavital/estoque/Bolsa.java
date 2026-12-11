package br.cesar.rotavital.estoque;

import java.time.LocalDateTime;

public class Bolsa {

    private final CodigoBolsa codigo;
    private final TipoSanguineo tipo;
    private final Validade validade;
    private StatusBolsa status;
    private String requisicaoId;

    public Bolsa(CodigoBolsa codigo, TipoSanguineo tipo, Validade validade) {
        this.codigo = codigo;
        this.tipo = tipo;
        this.validade = validade;
        this.status = StatusBolsa.DISPONIVEL;
    }

    public boolean reservar(String requisicaoId, LocalDateTime agora) {
        garantirQuePodeSerReservada();
        this.status = StatusBolsa.RESERVADA;
        this.requisicaoId = requisicaoId;
        return true;
    }

    private void garantirQuePodeSerReservada() {
        if (status == StatusBolsa.RESERVADA) {
            throw new ReservaRecusadaException("Bolsa já reservada");
        }
    }

    public StatusBolsa status() {
        return status;
    }

    public String requisicaoId() {
        return requisicaoId;
    }
}