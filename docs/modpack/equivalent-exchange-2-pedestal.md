# Equivalent Exchange 2: pedestal

O pedestal de matéria escura do EE2 1.4.6.7: o bloco, o que ele faz com qualquer item, a tela e o desenho. O que cada item faz em cima dele é um efeito à parte (`PedestalEffect`), registrado por quem tem o item. Código: `Ee2Pedestal` e o pacote `ee2.pedestal`. Os arquivos citados sem caminho são de `.reference/ftb-retro/decompiled-named/EE2ClientV1.4.6.7/ee/`.

## Bloco

| | Valor | Original |
|---|---|---|
| Dureza | 5 | `BlockEEPedestal.java:27`, `BlockEEStone.java:70-71` |
| Resistência a explosão | 5 (25 na escala da 1.2.5, que divide por 5) | `Block.setStrength` do jogo, 452-459 |
| Ferramenta | picareta de qualquer nível (material ferro) | `BlockEEPedestal.java:26` |
| Caixa do clique | 0,2 a 0,8 na horizontal, 0 a 0,7 na vertical | `BlockEEPedestal.java:111` |
| Colisão: pé | 0,2 a 0,8; altura 0 a 0,15 | `:101` |
| Colisão: haste | 0,4 a 0,6; altura 0,15 a 0,65 | `:103` |
| Colisão: prato | 0,3 a 0,7; altura 0,65 a 0,7 | `:105` |
| Luz | 15 enquanto guarda a tocha de interdição, ligado ou não; senão nenhuma | `:49-56`, `TilePedestal.java:1125-1127` |

- Guarda para que lado estava quem o colocou (`:70-92`); só o desenho usa isso.
- Não é um bloco cheio: não conduz redstone e nada se prende nele (`:58-64`).
- Quebrado, solta a si mesmo e o item, com o lugar sorteado (`:143-171`). O original perde os dados extras do item ao soltar; aqui a pilha sai inteira, como em todo contêiner do projeto.
- Receita: 4 matérias vermelhas nas pontas das duas linhas de cima, blocos de matéria escura nos outros 5 lugares (`EEMaps.java:1076`).

## Ligar e desligar

**Clique** (`BlockEEPedestal.java:121-137`, `TilePedestal.java:1156-1182`). Sem agachar, qualquer que seja o item na mão:

1. Toca sempre o som de transmutação junto do jogador, volume 0,6 e tom 1, também quando nada muda.
2. Se há item e a espera acabou, alterna. Ao ligar saem 4 chamas, ao desligar 4 fumaças que sobem a 0,02, no alto do bloco (meio + até 1/16).
3. O jogador fica anotado como quem ligou, mesmo que nada tenha mudado.

Agachado, abre a tela, também com um item na mão. Na 26.4 o jogo não chama o bloco nesse caso, por isso o clique é tratado antes (`PedestalBlock.sneakingClick`).

**Redstone** (`BlockEEPedestal.java:114-119`, `TilePedestal.java:1184-1216`). A cada aviso de vizinho, com o bloco energizado e a espera acabada:

1. Toca o mesmo som, no canto do bloco, mesmo vazio. Durante a espera não há som.
2. Com o Golpe do Arcanjo, para aqui: a redstone não o liga, e quem ligou continua anotado.
3. Senão alterna, com as mesmas partículas, e esquece quem ligou.

Não há memória do sinal. Enquanto ele dura, cada mudança de um vizinho alterna de novo, passada a espera. O fim do sinal não alterna. A espera só começa quando o efeito roda, no tick seguinte, então dois avisos no mesmo tick ligam e desligam.

É o que acontece com uma **alavanca** ao lado: na 1.2.5 ela avisa os vizinhos duas vezes ao virar (`LeverBlock.java:164,167`, `World.java:436-445`), e a da 26.4 também. O pedestal liga e desliga na hora, com o som e as partículas dos dois, e termina desligado. Um bloco de redstone colocado ao lado avisa uma vez e liga. Conferido no jogo por `Ee2PedestalGameTests`.

**Projétil** da pedra filosofal: vale como o clique de quem disparou (`equivalent-exchange-2-pedra.md`, Projétil).

## O item

Um espaço, pilha de até 64 (`TilePedestal.java:28,1252-1254`).

- Toda mudança do espaço desliga o pedestal, sem espera nem aviso ao efeito (`:122-206`). Um clique no espaço que não muda nada também desliga, porque na 1.2.5 o menu avisa antes de olhar (`InventoryMenu.java:94`).
- Um item que não é de pedestal é jogado para fora: a pilha inteira, no canto do bloco, sem poder ser pega por 10 ticks (`:171-178`). A lista do original tem doze itens (`EEMaps.java:858-871`); aqui é de pedestal o item que tem efeito registrado.
- Canos e funis alcançam o espaço por todas as faces, com qualquer item: o original é um inventário simples, sem faces próprias (`:27`). O que não é de pedestal cai para fora do mesmo jeito.

## A cada tick

Nesta ordem (`TilePedestal.java:208-336`):

1. Ligado, solta partículas (a tabela).
2. Roda o efeito do item, ligado ou não: ele decide pelo que o contexto diz.
3. A espera diminui 1.

| Partícula | Chance por tick | Onde e como |
|---|---|---|
| portal | 1 em 8 | a 0,25 do meio em x e em z, para um lado sorteado em cada eixo, altura sorteada no bloco; voa para o mesmo lado a até 2, e na vertical entre −0,25 e 0,25 (`:212-242`) |
| chama, no canto de menor x e z | 1 em 5 | quadrado de 0,2 para cada lado em volta de 0,45 a 0,51 do bloco, altura 0,3 a 0,36, parada (`:245-251`) |
| chama, nos outros sete lugares do quadrado | 1 em 8 cada | idem (`:253-279`) |

## O contrato dos efeitos

`PedestalEffects.register(item, efeito)`, na partida do mod. `PedestalContext` diz ao efeito:

- `justActivated` e `justDeactivated`: ligado ou desligado desde o último tick. Com os dois no mesmo tick (a alavanca), ambos valem e `activated` é falso.
- `setCooldown`: cada efeito escolhe a espera; o pedestal não põe nenhuma.
- `deactivate`: o efeito desliga sozinho, sem `justDeactivated`.
- `activator`: quem ligou. Nulo depois de redstone, depois de recarregar e enquanto o jogador está fora do servidor.
- `timer`: um número do efeito.

**Diferença.** No original cada efeito limpa os dois avisos (`initActivation`, `initDeactivation`); aqui o pedestal limpa depois que o efeito rodou. Só se nota no Golpe do Arcanjo: sem jogador anotado, o original guarda o aviso de ligado até alguém clicar (`:986-997`), e esse clique, que desliga, ganha a espera de 20 ticks.

## Efeitos

O que cada item faz ligado. `ItemPedestalEffects` e o pacote `ee2.pedestal.effect`; a tocha de interdição está em `equivalent-exchange-2-tocha.md`. As linhas são de `TilePedestal.java`. "A até 10 blocos" é a caixa de 10 para cada lado do **canto** do bloco, e vale quem a toca.

A espera depois de ligar é de 20 ticks; o Zero Ring não tem nenhuma. Só a atração e o relógio esperam 20 também depois de desligar. Os dois amuletos esperam 60 e se desligam sozinhos.

### Black Hole Band: atração (`:338-524`)

Todo tick, com o pedestal ligado:

| O que | Puxão por eixo, no máximo | Medido de |
|---|---|---|
| criaturas, mansas ou não, menos jogadores (`:482-524`) | 0,14 na horizontal, 0,12 na vertical | os pés |
| itens (`:441-480`) | 0,12 | o meio |
| bolas de saque | 0,12, duas vezes | o meio |

- Puxa para o meio do bloco, a até 6 blocos dele. A conta é a do baú alquímico (`AttractRule`), com outros multiplicadores.
- O que toca a caixa de −0,5 a +1,25 em volta do canto vai para um **baú encostado**, comum ou alquímico. Só o primeiro nesta ordem é tentado, cheio ou não: em cima, embaixo, leste, oeste, sul, norte (`TileEE.java:117-143`). De um baú duplo, só a metade encostada.
- **Item no chão:** entra de um em um, até onde couber, e o resto fica no mundo (`:386-409`). Uma bola de saque **em forma de item** entra fechada, como qualquer item; ela se abre no inventário de quem a tirar do baú.
- **Bola de saque solta:** cada pilha entra inteira ou não entra, e a bola some quando esvazia (`:411-439`).
- Sem baú, só puxa. O pedestal nunca guarda nada em si.
- **Diferença:** suportes de armadura não são puxados; não existiam.

### Talisman of Repair: conserto (`:768-820`)

- Tira 1 de desgaste de cada item gasto nos 36 espaços do inventário dos jogadores a até 10 blocos. A armadura vestida não conta, nem os itens do mod que se carregam (o desgaste deles era a barra de carga).
- A cada 2 ticks. O contador é um só para todos os jogadores (`:788-820`): com dois por perto, um é servido em todo tick e o outro nunca. Mantido.

### Soul Stone: cura (`:647-684`)

Cura 1 ponto (meio coração) de cada jogador ferido a até 10 blocos, com o som de cura, volume 0,8 e tom 1,5. A primeira vez no 21º tick, depois a cada 20.

### Ring of Ignition: fogo (`:686-708`)

Cada monstro a até 10 blocos tem 1 chance em 5 por tick de levar 3 de dano de fogo e queimar por 40 segundos. Nenhum bloco pega fogo.

### Zero Ring: nada (`:710-766`)

O original tem o código do congelamento, mas o tick nunca o chama (`:283-325`). A espera de 20 ticks está nesse mesmo código (`:712`), então também não acontece. O pedestal liga, não faz nada e pode ser desligado na hora: decisão do dono, EC8.

### Archangel's Smite: flechas (`:985-1038`)

- Solta uma flecha para cada criatura a até 10 blocos, monstro ou não, jogadores fora da conta. A flecha sai de 2,5 acima do canto do bloco, com o som do arco, e escolhe o alvo sozinha (`equivalent-exchange-2-aneis.md`, A flecha).
- O contador vai de 40 a 5 em silêncio e atira de 4 a 1: a primeira flecha no 37º tick, 4 ticks seguidos, e de novo a cada 39.
- Só funciona enquanto se sabe quem ligou, e é dele a flecha. Depois de recarregar o mundo fica ligado e parado: um clique desliga, outro liga. A redstone não o liga (acima).
- **Diferença:** suportes de armadura não contam.

### Amuletos: o tempo (`:552-571`, `:1040-1056`)

- **Evertide Amulet:** ao ligar, começa uma chuva de 6000 ticks; se já chove, soma 6000. Zera também o tempo bom pedido por comando, que não existia e acabaria com a chuva na hora.
- **Volcanite Amulet:** ao ligar, acaba com a trovoada e com a chuva.
- Os dois se desligam no 61º tick, quando a espera de 60 acaba, e então podem ser ligados de novo.

### Swiftwolf's Rending Gale: raios (`:573-645`)

- Cada monstro a até 10 blocos tem 1 chance em 60 por tick de levar raio. A céu aberto: 1 com tempo bom, 2 ou 3 com chuva, 2 a 4 com trovoada. Coberto: sempre 1.
- **Raio solto:** 1 chance em 1000 por tick, o dobro com chuva e o dobro de novo com trovoada (`:584`). O alvo é o bloco mais alto da primeira coluna que tenha algum, de −5 a +5 em x e depois em z (`:590-610`): sobre o chão, sempre a coluna (−5, −5).
- **Correção** (decisão do dono, EC8): o original soma o deslocamento de x ao **z** do pedestal (`:607`) e o raio cai longe. Aqui cai a −5, −5 do pedestal. A altura é a do mundo de hoje, e não 127. Sem bloco em nenhuma das 121 colunas não há raio; o original atingia o ponto 0, 0, 0.

### Harvest Goddess Band: colheita (`:822-983`)

Faz as plantas crescerem e colhe o que está maduro a até 5 blocos, como o anel ligado na barra (`equivalent-exchange-2-aneis.md`), de graça. A fumaça sai sempre.

### Watch of Flowing Time: tempo (`:526-550`, `:1137-1154`)

- Divide por 257 (4⁴ + 1) a velocidade horizontal do que se move a até 10 blocos, a cada tick, e a de queda por 1,034 (1 + 0,002 × 17). Fora disso: itens, experiência, jogadores e os projéteis do mod. É o divisor do relógio na mão com carga 3, e não 4.
- Acelera as máquinas da dimensão: ao ligar, entra na lista do fator de tempo; ao desligar, manda conferir a lista (`:1128-1135`). Nada é avisado quando o relógio sai do pedestal ou o bloco some, porque a conferência de cada tick resolve. As regras da lista estão em `equivalent-exchange-2-energia.md`.

## Salvar e recarregar

| Original (`:61-120`, `TileEE.java:27-39`) | Aqui |
|---|---|
| `Items` | igual |
| `activated` | igual |
| onze marcas do efeito em uso (`watchActive`, `volcaniteActive` …) e `attractionActive` | não salvas: o item já diz o efeito |
| `player`, quem colocou | não salvo: só a atração o lê, para poupar um jogador que ela já não puxa (`:350-352,464`) |
| `direction` | não salvo: ninguém o lê; o lado está no estado do bloco |
| três contadores, não salvos (`:47-49`) | `timer`, salvo; volta a 0 quando o item muda |

- Ligado antes, volta ligado, e o primeiro tick vale como recém-ligado (`:87-89`). Exceções: o Amuleto da Maré Eterna e o de Vulcanita. A espera não é salva, então eles se desligam no primeiro tick sem mexer no tempo de novo (`:567-570,1052-1055`).
- A espera e quem ligou não são salvos.

## Tela

Imagem `gui/ee2/pedestal.png`, 175 × 135 a partir do canto (`GuiPedestal.java:16-17,25-32`).

| Texto | Posição | Cor |
|---|---|---|
| "Pedestal" (`container.good-old-times.dark_matter_pedestal`) | (60, 6), não centralizado | 0x404040, sem sombra |
| nome do inventário do jogador | (8, 41) | idem |

| Espaço (`ContainerPedestal.java:14-24`) | Posição |
|---|---|
| do pedestal | (80, 20) |
| inventário, 3 × 9 | a partir de (8, 54), de 18 em 18 |
| barra rápida | a partir de (8, 112) |

- Não há botão, barra nem outro valor.
- Shift e clique não movem nada (`ContainerPedestal.java:31-33`).
- A tela só fecha sozinha a mais de 64 blocos do pedestal: o original compara a distância, e não o quadrado dela, com 64 (`TilePedestal.java:1262-1264`).

## Desenho

**Bloco no mundo** (`mod_EE.java:587-601`): pé, haste e prato, as três caixas da colisão, com `block/dark_matter_pedestal_side.png` em todas as faces, cada uma com o pedaço da figura que fica na posição da caixa. Não muda com o lado nem com ligado ou desligado.

**No inventário e na mão** (`mod_EE.java:542-581`): duas caixas, o pé e uma coluna de 0,3 a 0,7 e altura 0,15 a 0,7. É mais grosso que o do mundo, e assim no original.

**Item guardado** (`TilePedestalRenderer.java:20-104`), em ordem:

| Passo | Original | Aqui |
|---|---|---|
| lugar | meio do bloco, altura 0,8 | igual, já no meio da figura: 0,8833 |
| giro em volta da vertical | 180, 90, 0 ou 270 graus para quem o colocou olhando para sul, oeste, norte ou leste: a frente fica para o jogador | igual, pelo lado do bloco |
| tamanho | 1/3 | igual |
| figura | um quadrado, visto dos dois lados, um quarto dele abaixo da altura 0,8 | o modelo do item, com a espessura de 1 pixel do jogo |

O item fica parado: não gira nem flutua. Aparece ligado ou não, com a figura do estado em que está.

**Não desenhado:**

- O ramo dos blocos em três dimensões (`:46-61`), a 0,25 ou 0,5 do tamanho: nenhum dos doze itens passa por ele. A tocha é desenhada como figura (`BlockRenderer.isItem3d`, 4820-4840, não inclui a forma dela).
- A segunda cor do item (`:77-81`): nenhum dos doze tem.
