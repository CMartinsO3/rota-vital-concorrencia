package br.cesar.rotavital.estoque;

import java.time.LocalDateTime;
import java.util.Objects;

public class Bolsa {
    private final CodigoBolsa codigo;
    private final TipoSanguineo tipo;
    private final Validade validade;
    private StatusBolsa status;
    private String requisicaoId;
    private long versao; // usada para explicar o controle otimista (Parte 4)

    public Bolsa(CodigoBolsa codigo, TipoSanguineo tipo, Validade validade) {
        this.codigo = Objects.requireNonNull(codigo, "código obrigatório");
        this.tipo = Objects.requireNonNull(tipo, "tipo obrigatório");
        this.validade = Objects.requireNonNull(validade, "validade obrigatória");
        this.status = StatusBolsa.DISPONIVEL;
    }

    /**
     * 3 / 13
     * Reserva a bolsa para uma requisição.
     * 
     * @return true se a reserva aconteceu agora; false se a bolsa já estava
     *         reservada para esta mesma requisição (mensagem repetida).
     * @throws ReservaRecusadaException se alguma regra impedir a reserva.
     */

    public boolean reservar(String requisicaoId, LocalDateTime agora) {
        if (requisicaoId == null || requisicaoId.isBlank()) {
            throw new IllegalArgumentException("Requisição obrigatória");
        }
        if (jaReservadaPara(requisicaoId)) {
            return false; // idempotente: a mesma requisição chegou de novo
        }
        garantirQuePodeSerReservada(agora);
        this.status = StatusBolsa.RESERVADA;
        this.requisicaoId = requisicaoId;
        this.versao++;
        return true;
    }

    private void garantirQuePodeSerReservada(LocalDateTime agora) {
        switch (status) {
            case RESERVADA -> throw new ReservaRecusadaException("Bolsa já reservada");
            case EXPEDIDA -> throw new ReservaRecusadaException("Bolsa já expedida");
            case DESCARTADA -> throw new ReservaRecusadaException("Bolsa descartada");
            case DISPONIVEL -> {
                /* segue */ }
        }
        if (validade.vencidaEm(agora)) {
            throw new ReservaRecusadaException("Bolsa vencida");
        }
    }

    public boolean jaReservadaPara(String requisicaoId) {
        return status == StatusBolsa.RESERVADA &&
                requisicaoId.equals(this.requisicaoId);
    }

    public void expedir() {
        if (status != StatusBolsa.RESERVADA) {
            throw new IllegalStateException("Só bolsa reservada pode ser expedida");
        }
        status = StatusBolsa.EXPEDIDA;
        versao++;
    }

    public void descartar() {
        if (status == StatusBolsa.EXPEDIDA) {
            throw new IllegalStateException("Bolsa expedida não pode ser descartada");
        }
        status = StatusBolsa.DESCARTADA;
        requisicaoId = null;
        versao++;
    }

    public boolean disponivel() {
        return status == StatusBolsa.DISPONIVEL;
    }

    public CodigoBolsa codigo() {
        return codigo;
    }

    public TipoSanguineo tipo() {
        return tipo;
    }

    public Validade validade() {
        return validade;
    }

    public StatusBolsa status() {
        return status;
    }

    public String requisicaoId() {
        return requisicaoId;
    }

    public long versao() {
        return versao;
    }
}