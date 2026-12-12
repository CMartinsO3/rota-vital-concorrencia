# language: pt 
Funcionalidade: Reservar bolsa 
Cenário: Duas requisições disputam a mesma bolsa 
Dado a bolsa "B-001" do tipo "O-" disponível, com validade "2026-12-30" 
Quando a requisição "REQ-1" reservar a bolsa "B-001" 
E a requisição "REQ-2" tentar reservar a bolsa "B-001" 
Então a bolsa "B-001" fica reservada para "REQ-1" 
E a requisição "REQ-2" recebe "Bolsa já reservada"