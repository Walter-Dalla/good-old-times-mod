# Forestry: moinhos (silvicultor, fazedor de chuva e moinho de seiva)

Fonte: **Forestry 1.4.4.5-FTB**, do modpack FTB Retro SSP (Minecraft 1.2.5), lido como especificação em `.reference/ftb-retro/decompiled-named/forestry-client-A-1.4.4.5-FTB/forestry/` (`TileMill.java`, `ForestryCore.java` e, em `cultivation/`, `Mill.java`, `MillGrower.java`, `MillForester.java`, `MillRainmaker.java`, `MillTreetap.java` e `OvergrowthTyped.java`), com a madeira de seringueira do IndustrialCraft 2 1.95b (`BlockRubWood.java`). Este documento descreve o comportamento com as nossas palavras; nada do código nem dos textos originais foi copiado.

Código: pacote `com.goodoldtimes.forestry.cultivation`, em Java puro (sem classe do jogo), testado sem abrir o jogo. A varredura da área (`AreaCursor`) está em `forestry-cultivo.md`.

## O giro

Código: `MillRule`.

Os três moinhos são armados, giram algumas voltas e disparam o seu efeito. O moinho guarda a carga (0 parado, de 1 a 7 armado), quanto da volta já foi feito, a metade da volta em que está e a velocidade.

1. **Armar** põe a carga em 1 e define a velocidade.
2. A cada atualização a volta avança pela velocidade. Ao passar da **metade** da volta, a carga sobe 1, até 7.
3. Ao passar do **fim** da volta, ela recomeça. Se a carga já é 7, o moinho **dispara** e a carga volta a 0.
4. Com carga 0, uma volta que ficou pela metade vai até o fim, sem disparar, e o moinho para.

São **duas atualizações por tique do jogo**, como no original. Do armar ao disparar:

| Moinho | Velocidade | Atualizações | Tiques | Tempo |
|---|---|---|---|---|
| silvicultor | 0,01 | 606 | 303 | 15,2 s |
| fazedor de chuva, carga de iodo | 0,01 | 606 | 303 | 15,2 s |
| fazedor de chuva, carga de dissipação | 0,02 | 306 | 153 | 7,7 s |
| moinho de seiva | 0,025 | 246 | 123 | 6,2 s |

Os números saem da soma passo a passo em ponto flutuante, não de uma divisão.

## Receitas

O silvicultor, o moinho de seiva e o fazedor de chuva se fazem na bancada. O catalisador tem oito receitas de bancada, e as duas cargas se fazem na carpinteira com 1000 de água; todas estão em `forestry-integracoes.md` § As receitas que faltavam.

## Silvicultor

Código: `ForesterRule`.

O silvicultor (`forester`) faz crescer na hora uma planta em volta dele, por um catalisador. MJ: mínimo 10, máximo 50, ativação 200, capacidade 500.

**Passo de trabalho:** com o moinho parado, gasta os 200 MJ. Se há catalisador no compartimento, arma o moinho; **sem catalisador os MJ são gastos do mesmo jeito**. Com o moinho girando, nada é gasto.

**Disparo:** quatro nuvens de pó verde saem em volta, e o silvicultor procura uma planta na área de 21 × 3 × 21, que começa uma camada abaixo dele:

| Planta | Cresceu quando |
|---|---|
| muda do jogo, de qualquer madeira | a muda já não está no lugar |
| Muda de Fazenda | a muda já não está no lugar |
| Muda de Seringueira de Fazenda | o bloco vira madeira de seringueira |
| trigo de idade 0 a 6 | o trigo chega à idade 7 |

- A planta que cresce gasta **um catalisador** e termina a procura. A que não cresce, por falta de espaço, não gasta nada, e a procura segue.
- O próximo disparo **continua do bloco seguinte**, e só volta ao começo quando a área acaba. Quando ela acaba, aquele disparo termina ali, mesmo sem ter achado nada.
- Não crescem: o Cogumelo de Fazenda, a muda de seringueira do IC2 e o fungo do Nether.

**Automação:** canos e funis põem só catalisador, por qualquer face, e não retiram nada.

## Fazedor de chuva

Valores: `MillRule.RainCharge`.

O fazedor de chuva (`rainmaker`) não usa MJ. Ele é armado por uma carga, e só quando está parado: clicando com ela na mão ou por um cano. A carga é gasta ao armar.

| Carga | Velocidade | Efeito no disparo |
|---|---|---|
| Carga de Iodo (`iodine_charge`) | 0,01 | começa a chover, por 10000 tiques (8 min 20 s) |
| Carga de Dissipação (`dissipation_charge`) | 0,02 | a chuva para |

O disparo tem um trovão e quatro nuvens de fumaça. A dissipação só desliga a chuva: o contador de tempo da chuva fica como estava.

No jogo atual existe também um tempo de céu limpo garantido (o do comando de clima), que é lido antes da chuva. Para a Carga de Iodo funcionar, esse tempo é zerado junto.

## Moinho de seiva

Código: `TreetapMillRule`.

O moinho de seiva (`forestry_treetap`) tira resina das seringueiras em volta. MJ iguais aos do silvicultor. Não tem compartimento, e nada entra nem sai por cano.

**Passo de trabalho:** parado, arma o moinho e gasta os 200 MJ; girando, não gasta nada.

**Disparo:** procura, na área de 21 × 13 × 21 que começa duas camadas abaixo dele, a primeira madeira de seringueira com resina, e continua de onde parou no disparo anterior, como o silvicultor.

| Estado da madeira | Serve |
|---|---|
| `natural` (tronco crescido, sem furo) | sim |
| `wet` (furo cheio) | sim |
| `dry` (furo vazio) | sim |
| `none` (sem resina) | não |

A madeira passa a `none` e **de 1 a 3 resinas** caem um bloco a leste dela, com a mesma chance para cada número. Quem as recolhe é o jogador, o lenhador ou o colhedor de borracha.

Uma madeira esvaziada não enche de novo. Na seringueira de fazenda só os furos servem, porque o resto do tronco já nasce `none` (`forestry-cultivo.md`, seção Árvores e cogumelos de fazenda).

## Dados salvos

- Os três: carga, quanto da volta foi feito, a metade da volta e a velocidade.
- Silvicultor e moinho de seiva: a posição da procura, o aviso de área terminada e os MJ. O silvicultor também guarda o catalisador.
- Fazedor de chuva: a duração e se a carga é a de dissipação.

Ao recarregar o mundo, o moinho continua o giro e a procura de onde parou.

## Diferenças e manias

- **Velocidade salva:** o original não guardava a velocidade, e um giro de dissipação recarregado seguia devagar, como o de iodo. Aqui ela é salva.
- **Procura salva:** ao recarregar, a procura do original recomeçava do canto, e o moinho de seiva perdia até a carga. Aqui tudo continua de onde parou (regra do dono, 2026-12-15).
- **Silvicultor sem catalisador gasta MJ:** é assim no original e foi mantido.
- **Furo vazio também dá resina** ao moinho de seiva, e o tronco natural sem furo também. Com a Torneira de Seiva do IC2, o tronco sem furo não dá nada, e insistir num furo vazio pode fechá-lo.
- **Mudas novas:** o silvicultor aceita as mudas de madeiras que não existiam na 1.2.5, e também o propágulo de mangue já plantado. A azaleia não é uma muda do jogo, e o propágulo pendurado na árvore também não: os dois ficam como estão. O catalisador é gasto quando a muda deixa de estar no lugar, porque uma árvore nova pode pôr ali outro bloco que não um tronco; para as árvores da 1.2.5 dá no mesmo.
- **Cantos da procura:** o canto de início da área nunca é olhado (`forestry-cultivo.md`, seção Varredura da área).
- **Carga adiantada no desenho:** entre duas sincronizações o cliente gira o moinho por conta própria, e pode mostrar a carga subir ou zerar uma atualização antes do servidor. No original a carga só mudava no servidor. É só o desenho: cada envio do servidor substitui o que o cliente tinha, e só o servidor dispara.
- **Carga vinda de cano:** o original armava o fazedor de chuva no instante em que o cano entregava a carga. Aqui ela espera o tique seguinte num compartimento sem tela, que guarda uma carga só.
