# Equivalent Exchange 2: ferramentas

As dezesseis ferramentas de matéria do Equivalent Exchange 2 1.4.6.7, em palavras próprias: sete de matéria escura, sete de matéria vermelha, o Katar Vermelho e a Estrela da Manhã Vermelha. O código fica em `com.goodoldtimes.ee2.tool` e o registro em `Ee2Tools`; a tabela que gera nomes, receitas e testes é `tools/tables/ee2-tools.json`.

Os números `arquivo:linha` apontam para `.reference/ftb-retro/decompiled-named/EE2ClientV1.4.6.7/ee/`. `c` é o nível de carga. As formas das áreas e a ordem das células estão em `equivalent-exchange-2-areas.md`; o combustível, os modos e a trouxa, em `equivalent-exchange-2-poder.md`.

## O que é igual em todas

- Não empilham, não se desgastam e não aceitam encantamento. A barra mostra a carga.
- A tecla de carga sobe o nível, até 2 nas escuras, 3 nas vermelhas e 4 no katar e na estrela (as linhas `super(i, …)` de cada classe). Só funcionam na barra rápida.
- **Velocidade.** Cada uma cava depressa os blocos do seu tipo; nos outros a escura vale 1 e a vermelha 2 (`ItemDarkTool.java:27`, `ItemRedTool.java:28`), e as espadas 1,5 (`ItemDarkSword.java:113`). O "tipo" era o material do bloco; aqui são as tags de ferramenta do jogo atual.
- **O que cai de uma área** sai junto, numa trouxa. No clique ela fica no bloco clicado; no ar e na soltura, na célula da cabeça; nos modos de mineração, meio bloco acima do bloco quebrado (`ItemDarkPickaxe.java:113,138,165`).
- **Clique e ar.** Na 1.2.5, um clique num bloco que o item não dava por encerrado era seguido do uso no ar, na mesma hora (`minecraft-1.2.5-forge/net/minecraft/client/Minecraft.java:988-1007`). Por isso o machado, a enxada e a tesoura agem duas vezes num clique. O jogo atual não faz isso sozinho; o nosso item chama as duas ações.

## Números

O dano é o total do golpe. Na 1.2.5 ele não dependia do ritmo dos golpes. A velocidade de ataque do jogo atual não existia: cada ferramenta tem a da melhor do jogo do mesmo tipo (martelos e estrela como picareta, katar como espada, tesouras como a mão).

| Ferramenta | Dano escura / vermelha | Velocidade no seu tipo, escura / vermelha | Linhas |
|---|---|---|---|
| Picareta | 9 / 11 | 12+12c / 16+16c | `ItemDarkPickaxe.java:36-52`, `ItemRedPickaxe.java:35-49` |
| Pá | 7 / 10 | 14 / 18, com ou sem carga | `ItemDarkSpade.java:16`, `ItemRedSpade.java:16` |
| Martelo | 15 / 19 | 14, ou 30 com qualquer carga, nos dois | `ItemDarkHammer.java:35-43`, `ItemRedHammer.java:35,58-63` |
| Machado | 1 / 17 | 14+2c / 18+2c | `ItemDarkAxe.java:9-18`, `ItemRedAxe.java:14-19` |
| Enxada | 9 / 13 | 14+4c / 18+4c, só em terra e grama | `ItemDarkHoe.java:17-26`, `ItemRedHoe.java:17-26` |
| Espada | 12 / 14 | 15, só em teia | `ItemDarkSword.java:21,113`, `ItemRedSword.java:19` |
| Tesoura | 12 / 17 | 15 em folhas, trepadeira e teia; 5 em lã | `ItemDarkShears.java:21,57-61`, `ItemRedShears.java:21,56-60` |
| Katar | 23 | plantas e lã como a tesoura; terra 18+4c; madeira 18+2c | `ItemRedKatar.java:30,88-100` |
| Estrela da manhã | 21 | pedra 16+16c; terra 18+4c; todo o resto 2+4c | `ItemRedMace.java:48-64` |

- O machado escuro bate como a mão vazia: é o único que não herda a classe das ferramentas (`ItemDarkAxe.java:9`, `ItemEECharged.java:60`). Pelo mesmo motivo ele aparece na mão deitado, como um item comum, e não como ferramenta.
- As picaretas e a estrela quebram em instantes o bloco de matéria escura e o pedestal; o bloco de matéria vermelha, só a picareta vermelha e a estrela (`ItemDarkPickaxe.java:39-52`, `ItemRedMace.java:53,62`).

## Receitas

`M` é a matéria da ferramenta. Nas escuras, `D` é diamante; nas vermelhas, `D` é matéria escura e `T` é a mesma ferramenta de matéria escura, com qualquer carga (`EEMaps.java:1088-1147`).

| Ferramenta | Escura | Vermelha |
|---|---|---|
| Picareta | `MMM`, ` D `, ` D ` | `MMM`, ` T `, ` D ` |
| Pá | ` M `, ` D `, ` D ` | ` M `, ` T `, ` D ` |
| Enxada | `MM `, ` D `, ` D ` | `MM `, ` T `, ` D ` |
| Espada | ` M `, ` M `, ` D ` | ` M `, ` M `, ` T ` |
| Machado | `MM `, `MD `, ` D ` | `MM `, `MT `, ` D ` |
| Tesoura | ` M`, `D ` | ` M`, `T ` |
| Martelo | `MDM`, ` D `, ` D ` | `MDM`, ` T `, ` D ` |

O katar não tem forma: tesoura, machado, espada e enxada vermelhas e cinco matérias vermelhas. A estrela: martelo, picareta e pá vermelhos e seis matérias vermelhas.

## Picareta

- **Minerar:** a tecla extra troca o modo (1, três na vertical, três na horizontal, três em profundidade). Tudo de graça, com ou sem carga (`ItemDarkPickaxe.java:55-165`).
- **Clicar num minério**, com carga 1 ou mais: cai o veio inteiro, de graça. Um clique em outro bloco só balança o braço.
- **No ar, ou ao soltar a tecla:** cai o veio de cada minério a até 2 células da cabeça, cada um com o seu som (`ItemDarkPickaxe.java:169-186,263-274`).
- Um veio com ramificações cai em mais de uma trouxa: o original solta o que juntou no fim de cada ramo (`ItemDarkPickaxe.java:293`).

## Pá

- **Minerar:** os mesmos modos da picareta, em terra, areia, cascalho e afins.
- **Clicar**, com carga 1 ou mais: um quadrado de lado 2c+1. Pede uma unidade de combustível em cada bloco e não gasta nenhuma (`ItemDarkSpade.java:210-223`).
- **Clicar em cascalho:** o veio de cascalho, a 1 unidade por bloco; para quando o combustível acaba (`ItemDarkSpade.java:293-301`).
- No ar e ao soltar a tecla ela não faz nada.

## Martelo

- **Minerar:** com o modo ligado pela tecla extra, 3 × 3 em volta do bloco quebrado, de graça.
- **Clicar**, com carga 1 ou mais: um cubo de lado 2c+1 da face para dentro, a 1 unidade por bloco (`ItemDarkHammer.java:158-169`).
- No ar e ao soltar a tecla ele não faz nada.

## Machado

- **Clicar, usar no ar ou soltar a tecla**, com carga 1 ou mais: troncos e folhas em volta, x e z até 2c-1 e y de 2c+1 para cima a 2 para baixo, começando de cima (`ItemDarkAxe.java:34-36,109-111`). Cada tronco gasta 1 unidade; as folhas não gastam, mas só caem enquanto há combustível (`ItemDarkAxe.java:42-63`).
- O clique age em volta do bloco e, em seguida, em volta da cabeça. As duas trouxas são separadas.
- **Som:** soa sempre, mesmo sem carga. No clique com carga o escuro soa duas vezes e o vermelho uma (`ItemDarkAxe.java:91,107`, `ItemRedAxe.java:93`); a ação no ar soma mais uma nos dois.

## Enxada

- **Clicar sem carga:** ara um bloco de graça. Terra, por qualquer face e mesmo coberta; grama, não por baixo e só com ar em cima (`ItemDarkHoe.java:144-165`). Caminho de terra segue a regra da grama; ele não existia. É o único clique que não continua no ar.
- **Clicar com carga:** o quadrado de raio c²+1 na altura do bloco, a 1 unidade por bloco arado, enquanto houver combustível. Num clique numa planta vale o bloco de baixo (`ItemDarkHoe.java:94-142`).
- **No ar ou ao soltar a tecla:** o mesmo quadrado, dois blocos abaixo da cabeça: o chão de quem está de pé nele (`ItemDarkHoe.java:35-80`).
- Flores pequenas, cogumelos, grama, samambaia e arbusto morto em cima do quadrado saem de graça e caem no lugar, como colhidos com Fortuna I (`dropItems(…, 1.0F, 1)`, `ItemDarkHoe.java:62,118`).
- O clique ara também debaixo da planta que tirou; no ar, não: ali o original testa o que havia em cima antes de tirar (`ItemDarkHoe.java:62-66` contra `:120`).

## Espada

- **Soltar a tecla**, com carga: paga 16 unidades por nível, um de cada vez, até não conseguir. Sem pagar nenhum, só soa. Pagos todos, m = c+1; senão m é o número de níveis pagos. Atinge o que estiver a até m/1,5 + 2 dos olhos em cada eixo (`ItemDarkSword.java:69-103`).
- **Dano:** 12+2c na escura e 14+2c na vermelha, pela carga inteira, não pelos níveis pagos (`ItemDarkSword.java:106`, `ItemRedSword.java:94`).
- **Alvos:** só monstros; no outro modo, toda criatura e os outros jogadores. A tecla extra da vermelha troca o modo; a da escura não faz nada, mas ela segue o modo do jogador (`ItemDarkSword.java:104`, `ItemRedSword.java:139-142`).
- **Teia:** quebrada, cai inteira além da linha (`ItemDarkSword.java:24-30`).
- **Bloquear.** Com o botão de usar, no ar ou num bloco, com ou sem carga, como toda espada da 1.2.5 (`ItemDarkSword.java:116-131`). De um golpe `d` que a armadura poderia deter sobra (1 + d) / 2, antes da armadura, venha de onde vier (`minecraft-1.2.5-forge/net/minecraft/entity/mob/player/PlayerEntity.java:718-720`). O que ignora a armadura (queda, fogo no corpo, magia) passa inteiro. Bloquear não gasta nem interrompe a espada, nem com um golpe de machado. Usa o componente `blocks_attacks` do jogo. A 1.2.5 só tinha dano inteiro e arredondava para baixo; aqui meio ponto fica. Um golpe que valha 1 ou menos passa como veio. O andar lento é o do jogo atual, igual ao de antes.
- Uma flecha perfurante atravessa o bloqueio, regra do jogo atual que o componente não desliga; a 1.2.5 não tinha essa flecha.

## Tesoura

Trabalha com folhas, trepadeira, teia, grama, samambaia e arbusto morto. "Inteiro" quer dizer que cai o próprio bloco.

- **No ar ou ao soltar a tecla**, com carga 1 ou mais: um cubo de raio c+2 em volta da cabeça, tudo inteiro, a 1 unidade por bloco (`ItemDarkShears.java:78-115`). O som sai mesmo sem carga.
- **Clicar**, com carga: o mesmo cubo em volta do bloco, mas só enquanto o combustível está **abaixo de 1**, sem comprar, e cada bloco deixa 1 unidade de dívida (`ItemDarkShears.java:140,156`, `ItemRedShears.java:151,158`). É um engano do original, mantido. A escura dá os blocos inteiros; a vermelha, o que eles dariam a qualquer ferramenta (`ItemDarkShears.java:142-154`, `ItemRedShears.java:154-156`). Em seguida vem a ação no ar, que tem a dívida a pagar.
- **Som do clique:** a escura só com carga, a vermelha sempre; e mais um da ação no ar.
- **Minerar:** a planta dá o de sempre e mais um bloco inteiro, mas a tesoura esquece o tipo (`ItemDarkShears.java:24-48`): toda folha dá folha de carvalho, e grama ou samambaia dão o arbusto sem folhas da 1.2.5, hoje o arbusto morto.
- **Golpe numa ovelha ou coguvaca:** tira 1 de dano, curado em seguida, e tosquia (`ItemDarkShears.java:342-361`). Uma ovelha já tosquiada só leva o golpe.
  - **Sem carga**, de graça: a ovelha dá 3 ou 4 lãs da sua cor onde o jogador está; a coguvaca vira vaca, com a mesma vida, e solta 5 cogumelos.
  - **Com carga:** paga 10 unidades por nível, até onde der. Sem pagar nenhum, nada acontece. Pagando, a lã ganha mais c/8 na escura e c/4 na vermelha, em divisão inteira, o que nas duas dá 0 com a carga que elas têm.
  - **Com carga, a coguvaca não dá cogumelos:** o original os cria e nunca os põe no mundo (`ItemDarkShears.java:281-286`).
  - **Mais um animal:** chance de 1% (escura) ou 2% (vermelha) por nível pago. O novo é adulto, tem a cor do outro e aparece à mesma distância do animal que o jogador, sempre para leste e sul, no primeiro chão livre entre 5 blocos abaixo e 5 acima; sem chão, não aparece.
  - **Um animal morto pelo golpe** também é tosquiado, uma vez só: a 1.2.5 chama o ataque do item depois do dano, com o alvo vivo ou não (`minecraft-1.2.5-forge/net/minecraft/entity/mob/player/PlayerEntity.java:846-848`). A ovelha dá a lã da tosquia além do que solta ao morrer. A coguvaca solta o que solta ao morrer e vira uma vaca sem vida, que tomba, some em um segundo e não dá mais nada.
  - A coguvaca marrom, que não existia, dá os cogumelos da sua cor. Um filhote também é tosquiado, e a vaca que sai é adulta; nome e corda passam para ela.

## Katar

- **Clicar** escolhe pelo bloco (`ItemRedKatar.java:147-167`): uma planta da tesoura, com carga, faz o cubo da tesoura em volta do bloco, inteiro e pago como no ar, sem a condição de dívida do clique dela; terra ou grama com ar em cima, o clique da enxada (sem carga, um bloco de graça); um tronco, com carga, o clique do machado. Soa uma vez e só quando age com carga.
- Um clique não continua numa ação de área no ar. O que vem depois dele é o bloqueio, igual ao da espada, mesmo quando o clique trabalhou.
- **Soltar a tecla:** o golpe da espada, com 23+2c de dano, a 16 unidades por nível. Só soa quando algum nível foi pago (`ItemRedKatar.java:125`).
- **Tecla extra:** troca o modo de alvos da espada.
- **Minerar** uma planta dá o bloco inteiro do tipo certo (`ItemRedKatar.java:33-56,89-90`).
- **Ovelha e coguvaca:** como a tesoura, com 3% por nível pago e lã a mais de c/2 (`ItemRedKatar.java:422,451`).

## Estrela da manhã

- **Clicar**, com carga (`ItemRedMace.java:441-465`): num minério, o veio, de graça; em pedra, o cubo do martelo; em terra, areia, argila ou neve, o quadrado da pá, ou o veio de cascalho. O cubo e o quadrado levam pedra e terra, sem distinguir.
- **Tecla extra:** cinco modos em roda (`ItemRedMace.java:311-320`): um bloco, 3 × 3, três na vertical, três na horizontal, três em profundidade.
- **Minerar** segue o modo, de graça (`ItemRedMace.java:67-88`).
- Ao soltar a tecla e no ar ela não faz nada: o original tem a busca de veios no ar e nunca a chama (`ItemRedMace.java:287,437`).
