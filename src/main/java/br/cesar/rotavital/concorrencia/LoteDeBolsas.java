package br.cesar.rotavital.concorrencia;

import br.cesar.rotavital.estoque.Bolsa;
import br.cesar.rotavital.estoque.CodigoBolsa;
import br.cesar.rotavital.estoque.TipoSanguineo;
import br.cesar.rotavital.estoque.Validade;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;


final class LoteDeBolsas {
    
    static final LocalDateTime AGORA = LocalDateTime.of(2026, 12, 10, 10, 0);

    private LoteDeBolsas() {
    }

    static List<Bolsa> criar(int quantidade) {
        var bolsas = new ArrayList<Bolsa>(quantidade);
        for (int i = 1; i <= quantidade; i++) {
            bolsas.add(new Bolsa(
                    new CodigoBolsa("B-%03d".formatted(i)),
                    new TipoSanguineo("O-"),
                    new Validade(LocalDate.of(2026, 12, 30))));
        }
        return bolsas;
    }
}