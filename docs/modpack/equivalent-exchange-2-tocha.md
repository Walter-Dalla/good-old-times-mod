# Equivalent Exchange 2: tocha de interdição

A Interdiction Torch do EE2 1.4.6.7: o bloco, o que ela empurra, o efeito do redstone e o que ela faz no pedestal e no baú alquímico. Código: `Ee2Torch` e o pacote `ee2.torch`; a conta está em `InterdictionRule`, sem nenhuma classe do jogo. Os arquivos citados sem caminho são de `.reference/ftb-retro/decompiled-named/EE2ClientV1.4.6.7/ee/`; os do jogo, de `minecraft-1.2.5-forge`.

## Bloco

| | Valor | Original |
|---|---|---|
| Luz | 15 | `BlockEETorch.java:37-39` |
| Dureza e resistência | nenhuma: quebra na hora, com a mão | nunca definidas (`BlockEETorch.java:23-27`, `EEBlock.java:41-46`) |
| Som | o de pedra | nunca definido |
| Colisão | nenhuma | `BlockEETorch.java:29-31` |
| Pistão | quebra e cai como item | material de decoração (`BlockEETorch.java:24`) |
| Partícula | só fumaça, sem chama: a 0,7 de altura no meio; na parede, 0,27 para o lado dela e 0,22 mais alta | `BlockEETorch.java:205-224` |

- **Dois blocos.** O original guarda o lado no metadado. Aqui são `interdiction_torch`, no chão, e `interdiction_wall_torch`, na parede, com um item só, como as tochas do jogo de hoje. Onde ela se prende também é a regra da tocha do jogo de hoje.
- **Receita** (`EEMaps.java:1227-1230`): tocha de redstone nas pontas de cima, diamantes no meio de cima e dos dois lados, a pedra filosofal no centro e três pós de pedra luminosa embaixo. Faz 2, e a pedra fica na grade.

## O que ela empurra

Três classes da 1.2.5 (`BlockEETorch.java:229-245`), aqui com as de hoje:

| Original | Hoje | |
|---|---|---|
| `MonsterEntity` | `Monster` | zumbi, esqueleto, aranhas, creeper, enderman, verme, blaze e os monstros mais novos da mesma classe |
| `ArrowEntity` | `AbstractArrow` | toda flecha, também a do jogador; hoje, o tridente |
| `FireballEntity` | `AbstractHurtingProjectile` | a bola de fogo do ghast e a do blaze; hoje, também a do dragão e a caveira do wither. A carga de vento, da mesma classe, não (ver Diferenças do original) |

Slime, cubo de magma, ghast e dragão **não** são empurrados: na 1.2.5 eles não são `MonsterEntity`. A lista de criaturas hostis do mod (`EEBase.java:1246-1259`), que inclui os três primeiros, não é usada pela tocha. Jogadores, aldeões e animais também não.

**Onde procura.** Uma caixa de 5 blocos para cada lado, contada do canto de menor coordenada do bloco, não do meio (`BlockEETorch.java:227-243`). Por isso o alcance é um bloco maior para um lado que para o outro.

**Quanto empurra** (`BlockEETorch.java:247-283`). A distância também é contada do canto, até a posição da entidade (os pés). Passando de 6 blocos, nada (`:256`). Senão, a velocidade ganha:

- em x e em z, sempre 0,22 para longe do canto, ou nada quando a entidade está alinhada com ele (`:260-264`, `:272-276`);
- em y, 4,32 vezes a diferença de altura, dividido pela distância à quarta potência (`:257-259`). Se isso passa de 0,2 para cima ou de 0,1 para baixo, vira 0,12 para cima (`:266-270`): o que está logo abaixo é levantado, não afundado.

Não é uma força que cresce com a proximidade: na horizontal é a mesma a meio bloco e a 6 blocos.

**Quando.** Um empurrão por tick (`BlockEETorch.java:104-120`). O bloco também recebe ticks aleatórios (`:25`), que valem um empurrão a mais; aqui também.

## Redstone

- Cada aviso de vizinho com o bloco energizado dá 3 empurrões na hora e põe a contagem em 16 (`BlockEETorch.java:136-143`).
- Enquanto a contagem não acaba, cada tick gasta 1 e dá 2 empurrões em vez de 1 (`:106-111`).
- O sinal mantido não renova a contagem; só um novo aviso renova.

No original a contagem é um campo do bloco, uma só para todas as tochas do mundo (`:21`): energizar uma acelerava qualquer outra, e cada tocha gastava da mesma conta. Aqui cada tocha tem a sua (decisão do dono).

O original não salva nada. Aqui a tocha tem uma entidade de bloco, que faz o tick e salva a contagem em `powered_ticks`.

## No pedestal

Efeito `TorchPedestalEffect` (`TilePedestal.java:1058-1123`); o resto do pedestal está em `equivalent-exchange-2-pedestal.md`.

- **Ligado**, dá um empurrão por tick nas mesmas três classes, com a mesma conta. Desligado, nada.
- Procura até 9 blocos para cada lado do canto (`:1069`), mas a conta para nos 6 de distância (`:1096`): na prática empurra até 6 blocos, contra os 5 da tocha sozinha em linha reta.
- Ligar começa uma espera de 20 ticks até poder alternar de novo (`:1059-1062`); desligar, não (`:1064-1066`).
- O redstone só o liga e desliga: não há os empurrões a mais da tocha sozinha.
- A luz 15 é do próprio pedestal e vale também com ele desligado.

## No baú alquímico

Dentro do baú alquímico ela só o faz brilhar: `equivalent-exchange-2-armazenamento.md` § Baú alquímico.

## Diferenças do original

| Original | Aqui |
|---|---|
| Uma contagem de redstone para todas as tochas | Uma por tocha (decisão do dono) |
| Uma flecha presa num bloco não se mexe, mas acumula velocidade: quando o bloco dela é quebrado, sai em disparada (`ArrowEntity.java:146-158`, no jogo) | A flecha presa não se mexe nem acumula. Na 26.4 o cliente a soltaria ao receber a velocidade, e ela apareceria voando e voltando |
| Uma entidade exatamente no canto do bloco divide por zero e fica com a velocidade inválida | Não é empurrada |
| Toda entidade da classe das bolas de fogo é empurrada | A carga de vento, que não existia, fica de fora: o próprio jogo a faz ignorar empurrões (`AbstractWindCharge.push`), e ela não é uma bola de fogo |
