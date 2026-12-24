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
| Girar um bloco | 1 | `S:36,43,72,80` |
| Acertar uma criatura | 8 | `S:23` |
| Clique que não gira nada | 0 | `S:50,55,60` |
| Quebrar um bloco | 0 | a classe não trata disso |

A velocidade do ataque é a da mão: a 1.2.5 não tinha recarga.

**Age antes do bloco.** O original usa o gancho do Forge que roda antes do uso do bloco (`onItemUseFirst`, `S:27`; chamado em `J/client/SurvivalInteractionManager.java:155`). Então a chave gira o repetidor em vez de mudar o atraso, e gira o ejetor em vez de abrir a tela. Agachar não muda nada nos blocos do jogo. Quando a chave recusa, o clique segue para o uso normal do bloco.

## O que gira

Os números de direção são os da 1.2.5, que o jogo atual mantém: 0 baixo, 1 cima, 2 norte, 3 sul, 4 oeste, 5 leste.

### Repetidor

Um passo no **sentido horário visto de cima**; o atraso fica (`S:33-37`: soma 1 aos dois bits baixos e guarda os outros dois). Vale para o apagado e o aceso.

| Bits baixos | Lado da entrada | Lado da saída |
|---|---|---|
| 0 | sul (3) | norte |
| 1 | oeste (4) | leste |
| 2 | norte (2) | sul |
| 3 | leste (5) | oeste |

As entradas estão em `J/block/RepeaterBlock.java`, `shouldBePowered`, e as saídas em `hasSignal`. No jogo atual, o `facing` do repetidor é o lado da **entrada**: sul, oeste, norte, leste, sul.

O giro avisa os vizinhos, não o próprio repetidor (`J/world/World.java:436-445`): um repetidor aceso virado para longe da sua fonte só reavalia o sinal na próxima mudança ao lado dele. O bloqueio por outro repetidor, que não existia na 1.2.5, é recalculado no giro.

### Ejetor

Norte, oeste, sul, leste, norte: **anti-horário visto de cima** (`S:39-45`). A conta é `(m & 3 ^ m >> 2) + 2` sobre o número da direção.

Na 1.2.5 o ejetor não olhava para cima nem para baixo. A mesma conta leva o de baixo ao norte e o de cima ao sul, e dali ele segue o ciclo. O liberador não existia e não gira.

### Pistão e pistão grudento

Baixo, cima, norte, sul, oeste, leste, baixo (`S:74-80`).

**Só recolhido.** O original também mexe no pistão estendido: soma 1 a um número que guarda a direção e o estado, passa de 5 e volta a 0, o que o deixa recolhido e virado para baixo, com a cabeça solta no mundo. É defeito que estraga o mundo: aqui o pistão estendido fica como está e nenhum uso é gasto (decisão do dono, RA3).

O giro não faz o pistão reavaliar o sinal, pelo mesmo motivo do repetidor.
