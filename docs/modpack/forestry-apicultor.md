# Forestry: baú do apicultor, armadura e conquistas das abelhas

Fonte: **Forestry 1.4.4.5-FTB**, do modpack FTB Retro SSP (Minecraft 1.2.5), lido como especificação em `.reference/ftb-retro/decompiled-named/forestry-client-A-1.4.4.5-FTB/forestry/` (em `apiculture/`, `MachineApiaristChest.java`, `ContainerApiaristInventory.java`, `GuiApiaristInventory.java`, `ItemArmorApiarist.java` e `AchievementsBee.java`; e `PickupHandler.java`, `config/Config.java` e `plugins/PluginForestryApiculture.java`), com a armadura e a coleta do Minecraft 1.2.5 (`ArmorItem__Tier.java`, `ItemEntity.java`). Este documento descreve o comportamento com as nossas palavras; nada do código nem dos textos originais foi copiado.

Código: `ForestryApiarist` (registro), `ApiaristChestBlockEntity`, `ApiaristChestMenu` e `ForestryBeeAdvancements`, no pacote `com.goodoldtimes.forestry`; `ApiaristChestScreen`, `BeeInventoryPanel` e `ApiaristChestGeometry`, no cliente. Os dados são de `ForestryApiaristData`.

## Baú do apicultor

`good-old-times:apiarist_chest` guarda **125 abelhas** (rainha, princesa ou zangão) e nada mais (`MachineApiaristChest.java:19, 62-65`). Não usa energia nem trabalha sozinho (`:47-59`).

- **Canos e funis:** de qualquer lado, uma abelha entra no primeiro espaço livre, e sai a do primeiro espaço ocupado (`:62`, `:112-126`). O que não é abelha não entra.
- **Quebrado**, larga as abelhas e a si mesmo.
- **Bolsa do apicultor:** agachar e usar a bolsa no baú troca as abelhas entre os dois (`forestry-mochilas.md` § Troca com um baú). É a tag de bloco `good-old-times:apiarist_bag_targets`.
- **Receita**, na bancada: vidro no meio de cima, um baú no centro e favo de mel nos outros cinco espaços de baixo e dos lados (os cantos de cima ficam vazios).

### Tela

A tela é a mesma da bolsa do apicultor (`GuiApiaristInventory.java`), sem título:

- **Cinco páginas** de 5 × 5 espaços, com os botões `<` e `>` e o número da página (`:71, 108-109, 112-119`). O primeiro espaço fica em 100, 21 (`ContainerApiaristInventory.java:16-20`).
- Só os espaços da **página aberta** existem na tela. Nenhum clique alcança uma abelha de outra página, e o clique com Shift só enche a página aberta.
- **Ao fechar**, o que não for abelha cai no chão (`ContainerApiaristInventory.java:33-41`). Só um comando põe algo assim lá dentro.
- **À esquerda**, quatro contagens do mundo: espécies, rainhas, princesas e zangões (`GuiApiaristInventory.java:148-153`).

**A contagem de espécies pode passar do total.** O total mostrado é 25, o das espécies que contam; a contagem inclui também as que não contam (`:149`).

### Painel da abelha

Um clique que termina sobre uma abelha troca as contagens pelos dados dela (`:121-146`). Um clique que termina em qualquer outro lugar traz as contagens de volta. Uma abelha sem genes não muda o que está na tela.

O painel mostra a espécie ativa em cima e a inativa embaixo, cada uma com o nome, o desenho do zangão e as suas mutações, cinco na primeira linha e o resto na segunda (`:155-182`):

- **Mutação já encontrada** neste mundo: o zangão da outra espécie do par, com uma moldura.
- **Mutação ainda não encontrada:** um sinal de interrogação.
- A cor da moldura ou do sinal indica a chance, em seis faixas: abaixo de 5, de 5, de 10, de 12, de 15 e de 20 para cima (`:202-263`).
- As mutações secretas não aparecem, encontradas ou não (`:163`).

O que foi encontrado vem do servidor, do registro do mundo (`BeeTracker`).

## Armadura

Quatro peças: `apiarist_helmet`, `apiarist_chestplate`, `apiarist_leggings` e `apiarist_boots`, de seda tecida (`good-old-times:woven_silk`) nas formas comuns de armadura (`config/Config.java:325-328`).

| Peça | Proteção | Durabilidade | Valor de encantamento |
|---|---|---|---|
| Capacete | 1 | 100 | 15 |
| Peitoral | 3 | 100 | 15 |
| Calças | 2 | 100 | 15 |
| Botas | 1 | 100 | 15 |

A proteção e o encantamento são os do couro da 1.2.5 (`ArmorItem__Tier.java:4`). A durabilidade é 100 em **todas** as peças: o original troca por esse número a que a fórmula do material daria (`ItemArmorApiarist.java:12-13`).

Hoje o jogo só encanta o que está nas tags `minecraft:head_armor`, `chest_armor`, `leg_armor` e `foot_armor`, e as peças estão nelas (§ Diferenças).

### O que ela segura

Cada peça vestida enfraquece os efeitos das abelhas sobre o **jogador**. Conta a tag de item `good-old-times:apiarist_armor`. A regra completa está em `forestry-abelhas.md` § Efeitos; em resumo:

| Peças | Dano (agressiva, misantropa, radioativa) | Veneno, em ticks | Chance de fogo ou explosão | Fogo, em segundos | Força da explosão |
|---|---|---|---|---|---|
| 0 | 4 | 2000 | 5% | 500 | 12 |
| 1 | 3 | 1400 | 3,5% | 350 | 10 |
| 2 | 2 | 800 | 2% | 200 | 8 |
| 3 | 1 | 400 | 0,5% | 50 | 6 |
| 4 | 0 | nenhum | nenhuma | nenhum | não provoca |

## Conquistas

São sete avanços, numa aba própria, em `good-old-times:forestry/bees/`. O primeiro é a raiz da aba, e os outros seis são filhos dele (`AchievementsBee.java:11-33`).

| Id | Como se ganha | Ícone |
|---|---|---|
| `craft_scoop` | fabricar o coletor de abelhas (`:35-39`) | coletor |
| `first_bee` | pegar do chão uma abelha da Floresta ou dos Prados (`:43-44`) | rainha da Floresta |
| `tropical_bee` | uma Tropical (`:45-46`) | rainha Tropical |
| `wintry_bee` | uma do Inverno (`:47-48`) | rainha do Inverno |
| `modest_bee` | uma Humilde (`:49-50`) | rainha Humilde |
| `ended_bee` | uma do End (`:53-54`); é um desafio | rainha do End |
| `valiant_bee` | uma Valente (`:51-52`) | rainha Valente |

- Vale **pegar do chão** rainha, princesa ou zangão; conta a espécie **ativa**. Tirar a abelha de um apiário ou de um baú não vale.
- O avanço vem **antes** de a abelha ser guardada (`PickupHandler.java:18`; `ItemEntity.java:135`). Por isso vale também a que vai para a bolsa, e até a que fica no chão por falta de espaço.
- **Nenhum dos seis vem antes do primeiro**, como na 1.2.5, que não dava uma conquista sem a anterior (`ClientPlayerEntity.java:374`). Uma abelha pega antes de fabricar o coletor não conta; a próxima, sim.
- A aba só aparece depois do primeiro avanço.

## Diferenças

- **Enfeites e conserto da armadura.** As peças aceitam os enfeites da mesa de ferraria, porque as tags que permitem encantá-las também os permitem, e a seda tecida as conserta na bigorna. Nenhuma das duas coisas existia na 1.2.5 (decisão do orquestrador, 2026-12-23, à espera da revisão do dono).
