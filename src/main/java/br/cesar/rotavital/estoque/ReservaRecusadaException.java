package br.cesar.rotavital.estoque;

public class ReservaRecusadaException extends RuntimeException {
    public ReservaRecusadaException(String mensagem) {
        super(mensagem);
    }
}