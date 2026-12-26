# RedPower 2: chave de fenda

Fonte: **RedPower 2 pr5b2**, lido como especificação em `.reference/ftb-retro/decompiled-named/`. Texto em palavras próprias. `S` = `RedPowerCore-2.0pr5b2/eloraam/base/ItemScrewdriver.java`; `J/` = `minecraft-1.2.5-forge/net/minecraft/`.

A chave de fenda gira o bloco clicado. Regra pura: `ScrewdriverRule`; item: `ScrewdriverItem`; peças que giram: `Rotatable`.

## O item

- **201 usos**: o original declara 200 (`S:18`) e a 1.2.5 só quebrava a ferramenta quando o desgaste passava do número (`J/item/ItemStack.java`, `takeDamageAndBreak`).
- Um por pilha (`S:19`).
- **Receita:** uma barra de ferro e, na diagonal abaixo e à direita, um graveto (`RedPowerBase.java:350`).
- **Dano 6** em qualquer alvo, no total (`S:84-85`; na 1.2.5 o número do item é o dano inteiro, `J/entity/mob/player/PlayerInventory.java:365-367`).
- Duas chaves gastas se juntam na grade de fabricação, como as ferramentas do jogo: a 1.2.5 juntava todo item que se desgasta e não pede o contrário (`J/crafting/CraftingManager.java:208`, `J/item/Item.java:434-436`), e a chave não pede.
- A mesa de encantamentos não a aceita: ela não tem valor de encantamento.

| Ação | Usos | Onde |
|---|---|---|
| Girar um bloco | 1 | `S:37,45,71,79` |
| Acertar uma criatura | 8 | `S:23` |
| Clique que não gira nada | 0 | `S:52,57,62` |
| Abrir o endereço de uma parte do barramento | 0 | § Endereço no barramento |
| Quebrar um bloco | 0 | a classe não trata disso |

A velocidade do ataque é a da mão: a 1.2.5 não tinha recarga.

**Age antes do bloco.** O original usa o gancho do Forge que roda antes do uso do bloco (`onItemUseFirst`, `S:27`; chamado em `J/client/SurvivalInteractionManager.java:155`). Então a chave gira o repetidor em vez de mudar o atraso, e gira o ejetor em vez de abrir a tela. Agachar não muda nada nos blocos do jogo. Quando a chave recusa, o clique segue para o uso normal do bloco.

## O que gira

Os números de direção são os da 1.2.5, que o jogo atual mantém: 0 baixo, 1 cima, 2 norte, 3 sul, 4 oeste, 5 leste.

### Repetidor

Um passo no **sentido horário visto de cima**; o atraso fica (`S:35-39`: soma 1 aos dois bits baixos e guarda os outros dois). Vale para o apagado e o aceso.

| Bits baixos | Lado da entrada | Lado da saída |
|---|---|---|
| 0 | sul (3) | norte |
| 1 | oeste (4) | leste |
| 2 | norte (2) | sul |
| 3 | leste (5) | oeste |

As entradas estão em `J/block/RepeaterBlock.java`, `shouldBePowered`, e as saídas em `hasSignal`. No jogo atual, o `facing` do repetidor é o lado da **entrada**: sul, oeste, norte, leste, sul.

O giro avisa os vizinhos, não o próprio repetidor (`J/world/World.java:436-445`): um repetidor aceso virado para longe da sua fonte só reavalia o sinal na próxima mudança ao lado dele. O bloqueio por outro repetidor, que não existia na 1.2.5, é recalculado no giro.

### Ejetor

Norte, oeste, sul, leste, norte: **anti-horário visto de cima** (`S:41-47`). A conta é `(m & 3 ^ m >> 2) + 2` sobre o número da direção.

Na 1.2.5 o ejetor não olhava para cima nem para baixo. A mesma conta leva o de baixo ao norte e o de cima ao sul, e dali ele segue o ciclo. O liberador não existia e não gira.

### Pistão e pistão grudento

Baixo, cima, norte, sul, oeste, leste, baixo (`S:74-80`).

**Só recolhido.** O original também mexe no pistão estendido: soma 1 a um número que guarda a direção e o estado, passa de 5 e volta a 0, o que o deixa recolhido e virado para baixo, com a cabeça solta no mundo. É defeito que estraga o mundo: aqui o pistão estendido fica como está e nenhum uso é gasto (decisão do dono, RA3).

O giro não faz o pistão reavaliar o sinal, pelo mesmo motivo do repetidor.

### Peças que giram

Qualquer outro bloco gira se a sua block entity implementa `Rotatable` (no original, `IRotatable`; `S:49-72`):

1. A block entity diz qual peça o jogador mira (`aimedPart`): o número do lugar num bloco de microblocos, 0 nos demais. Sem peça na mira (−1), a chave recusa (`S:55-58`).
2. Ela diz a última rotação da peça (`maxRotation`). Com 0, a peça não gira e a chave recusa (`S:60-63`).
3. A rotação aumenta 1 e, passado o máximo, volta a 0; o giro gasta 1 uso.

O máximo, a rotação e o giro recebem se o jogador está agachado (`S:28-31`): uma peça pode girar outra coisa nesse caso. A mira e o máximo são perguntados também no cliente, que por isso precisa conhecer a peça.

**Portas lógicas.** De pé, a chave gira a placa um quarto de volta, em quatro posições. Agachado, ela passa à próxima configuração da porta, mirando a placa ou a cobertura fina que está sobre ela. Uma porta sem configurações recusa o clique agachado. As configurações de cada porta estão em `redpower-2-portas.md`; as regras, em `FacePartCore.maxRotation` e `GateCore.maxRotation`. As peças sem fio giram do mesmo jeito, de pé, e não têm configuração.

## Endereço no barramento

Agachado, o clique com a chave abre a tela do endereço no monitor, na unidade de disco, no expansor de E/S, no transmissor e no receptor sem fio (`BusIdMenu`). Não gasta uso e não gira a peça. O processador fica de fora: o endereço dele está na tela dele. O bloqueador também: não é parte do barramento. Quem não pode usar a chave no bloco, como no modo aventura, não abre a tela nem troca o endereço. A tela está em `redpower-2-computador.md`, § Barramento.
