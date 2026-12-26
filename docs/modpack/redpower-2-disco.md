# RedPower 2: disquetes e unidade de disco

Fonte: **RedPower 2 pr5b2**, lido como especificação em `.reference/ftb-retro/decompiled-named/`. Texto em palavras próprias. `K/` = `RedPowerControl-2.0pr5b2/eloraam/control/`, `C/` = `RedPowerCore-2.0pr5b2/eloraam/core/`, `G/` = `minecraft-1.2.5-forge/`.

Os registradores, os cinco comandos e os erros da unidade estão em `redpower-2-computador.md` § Disco. Aqui ficam os itens, o bloco e os arquivos.

## Bobina e motor

`copper_coil` e `blulectric_motor` são só ingredientes (`RedPowerMachine.java:382-387`). A unidade de disco leva um motor.

| Item | Receita |
|---|---|
| Bobina de cobre | fio fino de cobre nos quatro cantos, barras de ferro nos quatro lados, lingote de ferro no centro |
| Motor bluelétrico | bobinas no centro e em cima dele, lingote de liga azul embaixo, lingotes de ferro nas duas colunas de fora |

## Disquetes

O original tem um item com dois tipos (`K/ItemDisk.java`); aqui são dois itens da mesma classe, `DiskItem`. Nenhum dos dois empilha.

| Item | Receita | O que é |
|---|---|---|
| `floppy_disk` | sete tábuas em volta, lingote de ferro embaixo no meio, centro vazio | guarda dados; nasce sem série e sem nome |
| `forth_boot_disk` | um disquete vazio e uma redstone, em qualquer lugar | só se lê; o nome aparece na cor de item incomum |

A receita do disquete de sistema aceita um disquete já usado: o resultado não herda a série nem o nome dele, e o arquivo antigo fica no mundo sem dono. O original faz igual.

### Série e nome

São dois componentes do item, salvos com ele e enviados ao cliente:

| Componente | O que é | Quem põe |
|---|---|---|
| `good-old-times:disk_serial` | a série, 16 algarismos de `0-9a-f` | a unidade, na primeira vez que precisa dela |
| `good-old-times:disk_label` | o nome dado por um programa, até 64 letras | a unidade, no comando 2 |

O nome toma o lugar do nome do item (`K/ItemDisk.java:32-38`). Um nome vazio também conta: o disquete aparece sem nome, como no original. Um nome dado na bigorna do jogo aparece por cima, e a unidade não o vê.

## Arquivos

O conteúdo de um disquete é o arquivo `<mundo>/redpower/disk_<série>.img`, os setores de 128 bytes um depois do outro, como no original (`C/DiskLib.java`). Quem lê e grava é `DiskFiles`.

- **A série nasce na primeira leitura, gravação ou pergunta por ela** (`K/TileDiskDrive.java:179-206`): 16 algarismos sorteados, com um arquivo vazio criado na hora. Se o arquivo já existe, sorteia de novo.
- **O caminho vem só de `DiskRule.fileName`**, e o resultado ainda precisa estar dentro de `<mundo>/redpower/`. Uma série que não tem 16 algarismos de `0-9a-f` não vira arquivo: ler e gravar dão erro. O original aceitava qualquer texto como parte do caminho.
- **Nada fica aberto.** Cada comando abre o arquivo, lê ou grava, e fecha.
- **O mod nunca apaga um arquivo.** Um disquete destruído deixa o seu no mundo.
- **Tamanho:** no máximo 2049 setores, 262 272 bytes. O arquivo cresce até o último setor gravado; o que ficou no meio lê zeros.
- **Arquivo sumido:** ler dá erro; gravar cria outro, com a mesma série.

**Um disquete copiado divide o arquivo.** Duas pilhas com a mesma série (no criativo, com o botão do meio) são o mesmo disquete: o que uma grava, a outra lê. O nome é de cada item. O original faz igual. Cópias feitas antes de haver série ganham cada uma a sua.

O disquete de sistema não tem arquivo nem série de item: o conteúdo é o recurso `redpower/system_disk.img` dos pacotes de dados (`ControlImages`).

## A unidade

Bloco `disk_drive`: dureza 1, resistência a explosão 2, picareta, cubo cheio que não conduz sinal nem sufoca, como o processador. Receita: o motor no centro, uma pastilha dopada vermelha à direita dele, um cabo de fita embaixo, tábuas no resto.

- **Frente** para quem coloca (`K/TileDiskDrive.java:100-102`). O desenho dela muda (`K/RenderDiskDrive.java:23-41`): vazia, com disquete, ou trabalhando. "Trabalhando" vale mesmo que um cano tenha tirado o disquete no meio.
- **Pôr o disquete:** clique com ele na unidade vazia, agachado ou não, em qualquer face. Ele sai da mão também no criativo, senão haveria dois com a mesma série (`K/ItemDisk.java:44-54`).
- **Tirar:** clique com qualquer outra coisa, ou com a mão vazia, sem agachar. O disquete salta pela frente, a 0,3 bloco por tique, e só pode ser apanhado depois de 10 tiques (`C/MachineLib.java:111-140`). Trabalhando, ela não solta, e o clique segue para o item da mão (`K/TileDiskDrive.java:104-141`).
- **Canos e tubos** põem e tiram por qualquer face, a qualquer momento (é um inventário de um espaço: 442-508). O que não for disquete entra e é cuspido pela frente no tique seguinte; no original, na hora.
- **Quebrar** solta o bloco e o disquete.
- **Barramento:** endereço 2 de fábrica, classe de ligação do cabo de fita em todas as faces (38, 88-94). O endereço é salvo.

## O disquete de sistema nas masmorras

**V8: o que quer dizer o número 1,0 da linha 144 do registro (`RedPowerControl.java`)?** É o peso do disquete nos sorteios do baú de masmorra. A chamada só leva o item e o peso; o Forge completa com a quantidade, de 1 a 1 (`G/forge/MinecraftForge.java:283-297`, `G/forge/DungeonLoot.java`).

- **Sorteios:** 8 por baú (`MinecraftForge.java:32`), cada um na lista inteira, com chance igual ao peso dividido pela soma (325-344).
- **Lugar:** um dos 27 espaços, ao acaso, por cima do que já estiver ali (`G/net/minecraft/world/gen/feature/DungeonFeature.java:93-98`).

| Pesos no modpack | Soma |
|---|---|
| sela, lingote de ferro, pão, trigo, pólvora, linha, balde e corante marrom, 1,0 cada; redstone 0,5; dois discos de música, 0,05 cada; maçã dourada 0,01 (`MinecraftForge.java:590-601`) | 8,61 |
| disquete de sistema | 1,0 |
| zangão do Forestry (`forestry-colmeias.md` § Zangão das masmorras) | 0,1 |
| Portal Gun, desligado no pacote (`mod_PortalGun.properties:87`) | 0 |
| **total** | **9,71** |

Por sorteio, 1 em 9,71: 10,3 em 100, o mesmo que a sela. Sem contar o que é coberto, 1 − (8,71 / 9,71)⁸ = 58,1 em 100 baús. Contando, 53,3 em 100 baús ficam com um disquete ou mais, e 15,9 em 100 com dois ou mais.

**Hoje:** um grupo próprio na tabela `minecraft:chests/simple_dungeon`, com 8 sorteios de 9,08 em 100 cada (`RedPowerDisks.DUNGEON_DISK_CHANCE`). Dá os mesmos dois números: 53,3 em 100 baús com um disquete ou mais e 16,0 com dois ou mais. O resto do baú é o do jogo atual. Um pacote de dados que troque a tabela fica sem o disquete.

## O que é salvo

A tabela de chaves está em `redpower-2-computador.md` § O que cada parte guarda. Um comando escrito e ainda não cumprido quando o mundo fecha é cumprido no primeiro tique depois de abrir, e a luz continua de onde estava.
