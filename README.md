# Rota Vital: concorrência na reserva de bolsas

Segunda Chamada de Infraestrutura de Software (ADS, CESAR School, 2026.2).

**Integrantes:** Caio Martins Oliveira e Helamã Leoni de Lima Procidio

**Vídeo da apresentação:** https://youtu.be/Km6USOlbjdE

Cenário: o hemocentro tem **10 bolsas O-**. Num pico, **8 hospitais** pedem ao mesmo
tempo, **25 vezes cada**. Uma bolsa só pode ser reservada uma vez, o estoque nunca
fica negativo e, no fim, existem exatamente 10 reservas.

Stack: Java 21, Maven, JUnit 5, Cucumber 7, Docker e GitHub Actions (sem Spring).

---

## Estrutura

```
src/main/java/br/cesar/rotavital/
├── App.java                        # imprime o relatório da Parte 1
├── estoque/                        # Parte 2: domínio (contexto Estoque)
│   ├── Bolsa.java                  # agregado
│   ├── CodigoBolsa.java            # objeto de valor
│   ├── TipoSanguineo.java          # objeto de valor
│   ├── Validade.java               # objeto de valor
│   ├── StatusBolsa.java
│   └── ReservaRecusadaException.java
└── concorrencia/                   # Parte 1: threads
    ├── Estoque.java                # interface comum às três versões
    ├── EstoqueInseguro.java        # versão sem proteção (corrida)
    ├── EstoqueSincronizado.java    # correção 1: synchronized
    ├── EstoqueConcorrente.java     # correção 2: ConcurrentLinkedQueue.poll()
    ├── LoteDeBolsas.java           # cria as 10 bolsas O-
    ├── Simulacao.java              # 8 hospitais x 25 pedidos, N rodadas
    └── ProdutorConsumidor.java     # BlockingQueue + mensagem de parada

src/test/java/br/cesar/rotavital/
├── estoque/                        # JUnit: objetos de valor e agregado (TDD)
├── concorrencia/                   # JUnit: correções sem violação, produtor/consumidor
└── bdd/                            # Cucumber: runner e passos
src/test/resources/features/        # reservar_bolsa.feature (Gherkin em português)

Dockerfile                          # multi-stage: Maven -> JRE
.github/workflows/ci.yml            # mvn test a cada push + build da imagem
evidencias/                         # prints das execuções
```

## Como rodar

### Local (precisa de Java 21 e Maven)

```bash
mvn test                          # testes unitários + cenário Cucumber
mvn package -DskipTests           # gera target/rota-vital.jar
java -jar target/rota-vital.jar   # roda a simulação e imprime o relatório
```

### Em container (precisa só do Docker)

```bash
docker build -t rota-vital .
docker run --rm rota-vital
```

---

## Parte 1: threads

### Violações com 8 threads (100 rodadas, 3 execuções)

| Versão                  | Execução 1 | Execução 2 | Execução 3 |
|-------------------------|-----------:|-----------:|-----------:|
| Sem proteção            | 4          | 3          | 6          |
| `synchronized`          | 0          | 0          | 0          |
| `ConcurrentLinkedQueue` | 0          | 0          | 0          |

### Medição: tempo total de 100 rodadas

Média de 3 execuções em Ubuntu, Java 21 (Temurin), máquina com 8 threads de hardware.
Entre parênteses, o menor e o maior valor das 3 execuções.

| Versão \ Threads        | 1                | 2                | 4                | 8                  |
|-------------------------|-----------------:|-----------------:|-----------------:|-------------------:|
| Sem proteção            | 28 ms (19–35)    | 37 ms (30–42)    | 51 ms (49–55)    | 112 ms (95–141)    |
| `synchronized`          | 44 ms (39–51)    | 45 ms (34–53)    | 63 ms (53–75)    | 99 ms (85–119)     |
| `ConcurrentLinkedQueue` | 26 ms (20–36)    | 44 ms (33–56)    | 67 ms (44–90)    | 99 ms (82–124)     |

Violações da versão sem proteção nessa medição: **0** nas 3 execuções com 1 thread;
0 a 2 com 2 threads; 0 a 3 com 4 threads; 1 a 7 com 8 threads.

**Leitura dos números.** Aumentar o número de threads não deixou nenhuma versão mais
rápida; na verdade, com 8 threads todas ficaram mais lentas do que com 1. O trabalho de
reservar uma bolsa é muito pequeno, então o custo de montar o pool de threads a cada
rodada, fazer troca de contexto e disputar o mesmo estoque pesa muito mais do que qualquer
ganho de paralelismo.

Com `synchronized`, só passa uma thread por vez e as demais ficam dormindo, esperando o
monitor ser liberado: quanto mais threads, maior a fila de espera. Na
`ConcurrentLinkedQueue` não há bloqueio, mas, quando várias threads chamam `poll()` ao
mesmo tempo, o compare-and-set falha, precisa ser repetido, e todas disputam o início da
mesma fila. No fim, com 8 threads, as duas correções empataram em 99 ms nesta máquina. E,
com 1 thread, a versão insegura não teve nenhuma falha, porque não houve disputa simultânea.

### Seção crítica

Seção crítica é o pedaço do código em que a thread lê um dado compartilhado, toma uma
decisão com base nele e altera esse dado. Se duas threads entram ali ao mesmo tempo, o
resultado passa a depender da ordem em que uma interrompe a outra.

No `EstoqueInseguro`, ela vai do `if (disponiveis > 0)` até o `reservas.add(...)`:

```java
if (disponiveis > 0) {     // lê e decide
    disponiveis--;         // escreve
    reservas.add(...);     // escreve
}
```

Duas threads podem ler `disponiveis == 1` juntas; as duas concluem que há bolsa e as duas
diminuem o contador. O estoque vai para `-1` e saem 11 reservas. É o padrão
verifica-e-depois-age (*check-then-act*). Além disso, `disponiveis--` não é atômico (por
baixo, ele lê, subtrai e grava) e o `ArrayList` não é seguro para acesso concorrente.

No `EstoqueSincronizado`, o método `reservar` inteiro é protegido com `synchronized`. Já no
`EstoqueConcorrente`, a seção crítica fica bem menor e passa para dentro do `poll()`, que
verifica e retira a bolsa numa única operação atômica.

### Por que a versão sem proteção às vezes acerta?

O erro só acontece numa intercalação bem específica: uma thread passa pelo `if`, é pausada
antes do `disponiveis--`, e outra thread entra no mesmo `if` nesse intervalo. Quem decide
quando cada thread pausa ou roda é o escalonador do sistema operacional, sem um padrão
fixo. Na maioria das vezes, a troca de thread acontece fora dessa janela crítica e o código
dá certo por sorte.

Com 1 thread só, uma não tem como interromper a outra, então nunca há erro. Como são só 10
bolsas, a disputa só existe nos primeiros pedidos, o que deixa as falhas raras. E, como
depende do escalonador, o número muda a cada execução (3, 4 ou 6 violações nas nossas
medições). Mas acertar às vezes não significa que o código está certo: o defeito continua
lá, esperando a intercalação ruim.

### Produtor e consumidor

8 hospitais fazem `put()` de 25 pedidos cada numa `ArrayBlockingQueue` (capacidade 20), e
2 atendentes fazem `take()` e reservam no `EstoqueSincronizado`. Quando todos os
produtores terminam (`join`), o programa coloca **uma mensagem de parada por atendente**.
Como a fila é FIFO, ela chega depois de todos os pedidos reais. Cada atendente sai do laço
ao recebê-la, e o programa termina.

```
enviados=200 processados=200 reservados=10 recusados=190 disponíveis=0
Nenhum pedido perdido? SIM
```

---

## Parte 2: domínio e testes

- **Objetos de valor** (`record`, imutáveis, validados no construtor): `CodigoBolsa`
  (`B-001`), `TipoSanguineo` (só os 8 tipos), `Validade` (vale até o fim do dia).
- **Agregado `Bolsa`**: `reservar(requisicaoId, agora)` recusa bolsa já reservada,
  expedida, descartada ou vencida. Se a **mesma** requisição reserva de novo, o método não
  muda nada e retorna `false` (idempotência).
- **TDD**: `BolsaTest` e `ObjetosDeValorTest`, só JUnit, sem banco e sem framework. O ciclo
  vermelho → verde → refatoração está nos commits `test: reserva dupla deve ser recusada
  (vermelho)`, `feat: recusar reserva de bolsa já reservada (verde)` e
  `refactor: extrair garantirQuePodeSerReservada` (CI #3, #4 e #5).
- **BDD**: `features/reservar_bolsa.feature`, executado pelo `mvn test` via
  `RunCucumberTest` (cucumber-junit-platform-engine).
- **Ligação com a Parte 1**: as duas versões corrigidas do estoque guardam objetos `Bolsa`
  e chamam `bolsa.reservar()`.

### O agregado, sozinho, impede a reserva dupla com 8 threads?

Não impede. O agregado `Bolsa` cuida das regras de negócio (não deixar reservar o que já
está reservado, vencido ou descartado), mas parte do princípio de que as chamadas chegam
uma de cada vez. Dentro do `reservar()` acontece o mesmo verifica-e-depois-age: ele confere
se o status é `DISPONIVEL` e depois o muda para `RESERVADA`. Se duas threads chamarem
`reservar()` na mesma bolsa ao mesmo tempo, as duas podem ver `DISPONIVEL`, as duas
"ganham", e a segunda sobrescreve o `requisicaoId` da primeira. Além disso, os campos não
têm `volatile` nem lock, então não há garantia de que uma thread enxergue imediatamente o
que a outra escreveu.

Quem segura a concorrência no nosso código é o estoque: o `EstoqueSincronizado` deixa
entrar uma thread por vez, e o `EstoqueConcorrente` entrega cada bolsa a uma única thread
pelo `poll()`. Resumindo: o agregado cuida da regra, e o estoque cuida da concorrência.

---

## Parte 3: container e esteira

- `Dockerfile` multi-stage: o estágio `build` usa `maven:3.9-eclipse-temurin-21` e gera o
  jar; o estágio final usa só `eclipse-temurin:21-jre` e recebe apenas o jar. A imagem final
  ficou com **457 MB**, contra **814 MB** da imagem do Maven usada no build.
- `.github/workflows/ci.yml`: a cada push, o job `testes` roda `mvn -B test` (JUnit +
  Cucumber). Se passar, o job `imagem` constrói a imagem e executa a simulação
  (`needs: testes`).

## Evidências

| Arquivo | O que mostra |
|---|---|
| `evidencias/01-tdd-vermelho-local.png` | Teste da reserva dupla falhando localmente (vermelho) |
| `evidencias/02-actions-vermelho.png` | A mesma falha na esteira (CI #3) |
| `evidencias/03-actions-verde.png` | Histórico com vermelho (#3) seguido de verde (#4) |
| `evidencias/04-cucumber.png` | `mvn test` com o cenário Gherkin e 40 testes passando |
| `evidencias/05-relatorio-parte1.png` | Relatório da simulação (`java -jar`) |
| `evidencias/06-docker-run.png` | O mesmo relatório executando no container |
| `evidencias/07-actions-final.png` | Esteira com os jobs `testes` → `imagem` verdes |

---

## Parte 4: do processo à nuvem

### 1. Duas instâncias atrás de um load balancer

A nossa correção com `synchronized` deixa de proteger a reserva. Cada instância tem a
própria JVM, a própria memória e o próprio lock. Se o load balancer mandar um pedido para a
instância A e outro para a instância B ao mesmo tempo, as duas podem ler a mesma bolsa
disponível no banco e reservá-la. Como o estado compartilhado agora é o banco, a trava
precisa ficar lá.

No banco, há três formas de resolver:

- **`SELECT ... FOR UPDATE`** (bloqueio pessimista): trava a linha durante a transação e
  faz a outra instância esperar.
- **Controle otimista por versão**: faz o `UPDATE` exigindo a mesma `versao` (por exemplo,
  `SET versao = versao + 1 ... WHERE codigo = 'B-001' AND versao = 3`); se nenhuma linha for
  afetada, outra transação ganhou antes, e a aplicação tenta outra bolsa. O campo `versao`
  do agregado `Bolsa` existe para isso.
- **Restrição única**: `UNIQUE(bolsa_codigo)` na tabela de reservas, para o banco barrar a
  segunda tentativa.

A escolha que faz mais sentido aqui é `SELECT ... FOR UPDATE SKIP LOCKED`, com a restrição
única como rede de segurança. No pico, todos querem bolsa O-: com o controle otimista
haveria muita colisão e muitas novas tentativas, enquanto com o `SKIP LOCKED` cada
transação pula as bolsas já travadas e pega outra disponível (como o `poll()` da fila, só
que no banco), mantendo a transação curta.

### 2. Fila com entrega "pelo menos uma vez"

Idempotência é garantir que executar a mesma operação duas vezes dá exatamente o mesmo
resultado de executá-la uma vez só. Aqui, a chave é o `requisicaoId`, que vem junto com o
pedido e não muda se a mensagem se repetir.

Amarramos isso em três camadas:

1. **No agregado `Bolsa`:** se a bolsa já estiver reservada para o mesmo `requisicaoId`, o
   `reservar()` não altera nada e retorna `false`. Não é erro de conflito, é só repetição:
   o teste `BolsaTest.mesmaRequisicaoDuasVezesEhIdempotente` confere que nem a versão muda.
2. **No estoque:** antes de pegar uma bolsa nova, o `EstoqueSincronizado` verifica se já
   existe reserva para aquele `requisicaoId`; se existir, retorna sucesso sem gastar outra
   bolsa (coberto por `EstoqueConcorrenciaTest.mesmaRequisicaoRepetidaNaoReservaDuasBolsas`).
3. **No banco:** `UNIQUE(requisicao_id)` na tabela de reservas, para impedir duplicidade
   mesmo se duas instâncias pegarem a mensagem ao mesmo tempo.

A mensagem só sai da fila depois que a reserva foi salva. Se a instância cair antes, a
mensagem volta, e a idempotência absorve a repetição.

### 3. Lei de Little: 40 pedidos/s, 50 ms na seção crítica, um lock só

Pela Lei de Little (`L = λ × W`), em que `L` é a quantidade de pedidos no sistema, `λ` é a
taxa (de chegada ou vazão) e `W` é o tempo de permanência:

- Com um único lock, só um pedido cabe na seção crítica por vez (`L = 1`). Com
  `W = 50 ms = 0,05 s`, a vazão máxima é `λ = 1 / 0,05 = 20 pedidos/s`.
- Chegando `40 pedidos/s`, a utilização fica `ρ = 40 × 0,05 = 2` (200%). Como é maior que 1,
  o sistema não se estabiliza.
- A fila cresce `40 − 20 = 20 pedidos por segundo`. Em 10 segundos de pico, já são cerca de
  200 pedidos na fila, e o último espera uns 10 segundos, o que é inaceitável numa
  emergência. Para aguentar 40 pedidos/s sem a fila crescer, a seção crítica teria de durar
  menos de `25 ms`.

Para reduzir o problema:

- **Encolher a seção crítica:** tirar do lock tudo o que não precisa estar lá dentro
  (validação, montagem de objetos, log, notificação). Se sobrar só o necessário e o tempo
  cair para `5 ms`, a capacidade sobe para `200 pedidos/s`, a utilização vai para `0,2` e,
  pela Lei de Little, o número médio de pedidos dentro da seção crítica cai para
  `L = 40 × 0,005 = 0,2`.
- **Lock por tipo sanguíneo:** separa, por exemplo, `A+` de `O-`. Ajuda quando os pedidos se
  dividem entre os tipos, mas, se todos querem `O-` no pico, sozinho não resolve.
- **Lock por bolsa ou fila por tipo** (como no `EstoqueConcorrente`): cada pedido disputa só a
  bolsa que pegou, e a parte serial fica bem curta (microssegundos no `poll()`).

### 4. A reserva deveria virar uma função serverless?

Hoje, não colocaríamos a reserva em serverless. Os três pontos pesam contra:

- **Estado em memória:** cada execução roda num ambiente isolado e temporário. O
  `synchronized` e o estoque em memória não guardam estado entre chamadas; tudo teria de ir
  para o banco.
- **Conexões com o banco:** num pico, várias instâncias sobem de uma vez e cada uma abre
  conexões, o que pode estourar o limite do banco na pior hora (exigindo um pool ou proxy,
  como o RDS Proxy).
- **Cold start:** quando não há instância pronta, subir o ambiente e o runtime (ainda mais a
  JVM) pode acrescentar de centenas de milissegundos a alguns segundos. Em emergência,
  latência instável é um risco. Dá para amenizar (concorrência provisionada, SnapStart), mas
  isso custa mais e tira parte da vantagem do modelo.

Faz mais sentido manter a reserva no serviço sempre ativo (o monolito modular) e usar
serverless para tarefas assíncronas que aceitam atraso, como enviar e-mail ou notificação,
gerar relatórios ou rodar a rotina diária de descarte de bolsas vencidas.

### 5. Mais threads, mais instâncias ou um serviço separado?

A Lei de Amdahl mostra que o ganho ao paralelizar tem um teto definido pela parte serial:
`S(n) = 1 / ((1 − p) + p/n)`, em que `p` é a parte paralelizável e `n` é o número de
trabalhadores. Se metade do tempo é serial (`1 − p = 0,5`), o ganho máximo é `2x`, não
importa quantas threads ou instâncias sejam colocadas. Foi o que vimos na medição: com 8
threads, nenhuma versão ficou mais rápida. A parte serial impede o ganho, e o custo de
coordenar as threads ainda deixou tudo mais lento.

- **Mais threads:** quando sobra CPU ou as threads passam tempo esperando entrada e saída
  (rede, banco) e a parte serial é pequena. É o caminho mais simples e barato, porque não
  mexe na arquitetura.
- **Mais instâncias:** quando uma máquina chega ao limite (CPU, memória) ou quando é preciso
  alta disponibilidade (se uma cai, a outra assume). Exige tirar o estado compartilhado da
  memória e levá-lo para o banco.
- **Separar um serviço:** só quando uma parte tem ritmo de escala, de deploy ou de equipe bem
  diferente. Separar traz custo de rede, falhas parciais e consistência eventual, e não
  diminui a parte serial.

Por isso o monolito modular da Unidade II faz sentido: mantém um deploy simples, com
fronteiras bem definidas (como o módulo `Estoque` com o agregado `Bolsa`), e só extrai um
serviço se os números realmente pedirem. Antes de escalar qualquer coisa, diminuir a parte
serial (como na pergunta 3) é o que mais aumenta o teto da Lei de Amdahl.

---

## Referências

- Oracle. *Java Tutorials: Concurrency* e Javadoc de `java.util.concurrent` (Java 21).
- JUnit 5 User Guide; Cucumber: instalação para Java.
- Docker: multi-stage builds; GitHub Actions: building and testing Java with Maven.
- PostgreSQL: Explicit Locking; AWS SQS: standard queues.
- TANENBAUM, A.; BOS, H. *Sistemas Operacionais Modernos*. 4. ed. Pearson, 2016. Cap. 2.