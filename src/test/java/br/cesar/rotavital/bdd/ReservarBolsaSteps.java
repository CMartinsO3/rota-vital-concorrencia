package br.cesar.rotavital.bdd; 
import br.cesar.rotavital.estoque.Bolsa; 
import br.cesar.rotavital.estoque.CodigoBolsa; 
import br.cesar.rotavital.estoque.ReservaRecusadaException; 
import br.cesar.rotavital.estoque.StatusBolsa; 
import br.cesar.rotavital.estoque.TipoSanguineo; 
import br.cesar.rotavital.estoque.Validade; 
import io.cucumber.java.pt.Dado; 
import io.cucumber.java.pt.Então; 
import io.cucumber.java.pt.Quando; 
import java.time.LocalDateTime; 
import java.util.HashMap; 
import java.util.Map;
import static org.junit.jupiter.api.Assertions.*; 

public class ReservarBolsaSteps { 
    private static final LocalDateTime AGORA = LocalDateTime.of(2026, 12, 10, 10, 0); 

    private final Map<String, Bolsa> bolsas = new HashMap<>(); 
    private final Map<String, String> erros = new HashMap<>(); 
    
    @Dado("a bolsa {string} do tipo {string} disponível, com validade {string}") 
    public void aBolsaDisponivel(String codigo, String tipo, String validade) { 
        var bolsa = new Bolsa(new CodigoBolsa(codigo), new TipoSanguineo(tipo), 
            Validade.de(validade)); 
    bolsas.put(codigo, bolsa); 
    }

    @Quando("a requisição {string} reservar a bolsa {string}") 
    public void aRequisicaoReservar(String requisicao, String codigo) { 
        bolsas.get(codigo).reservar(requisicao, AGORA); 
    } 

    @Quando("a requisição {string} tentar reservar a bolsa {string}") 
    public void aRequisicaoTentarReservar(String requisicao, String codigo) { 
        try { 
            bolsas.get(codigo).reservar(requisicao, AGORA); 
        } catch (ReservaRecusadaException e) { 
            erros.put(requisicao, e.getMessage()); 
        } 
    } 

    @Então("a bolsa {string} fica reservada para {string}") 
    public void aBolsaFicaReservadaPara(String codigo, String requisicao) {
        var bolsa = bolsas.get(codigo); 
        assertEquals(StatusBolsa.RESERVADA, bolsa.status()); 
        assertEquals(requisicao, bolsa.requisicaoId()); 
    } 

    @Então("a requisição {string} recebe {string}") 
    public void aRequisicaoRecebe(String requisicao, String mensagem) { 
        assertEquals(mensagem, erros.get(requisicao)); 
    } 
}