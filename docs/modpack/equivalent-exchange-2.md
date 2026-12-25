# Equivalent Exchange 2: a tabela de EMC

Especificação do valor de cada item, em palavras próprias, a partir do Equivalent Exchange 2 1.4.6.7 do modpack (`.reference/ftb-retro/decompiled-named/EE2ClientV1.4.6.7/`).

A especificação tem dezessete arquivos:

| Arquivo | Assunto |
|---|---|
| este | a tabela de EMC |
| [materiais](equivalent-exchange-2-materiais.md) | matérias, combustíveis, pós de covalência, estrelas de Klein e como um custo é pago |
| [mesa](equivalent-exchange-2-mesa.md) | mesa de transmutação, mesa portátil e tomo |
| [pedra](equivalent-exchange-2-pedra.md) | Pedra Filosofal: teclas, troca de blocos, projétil, bancada portátil e receitas |
| [armazenamento](equivalent-exchange-2-armazenamento.md) | baú e bolsas alquímicos, os quatro itens que agem dentro deles e a bola de saque |
| [energia](equivalent-exchange-2-energia.md) | coletores e relés: a rede de EMC das máquinas |
| [máquinas](equivalent-exchange-2-maquinas.md) | as duas fornalhas de matéria e o condensador |
| [novas](equivalent-exchange-2-novas.md) | as duas explosões próprias e os blocos nova |
| [pedestal](equivalent-exchange-2-pedestal.md) | o pedestal de matéria escura |
| [tocha](equivalent-exchange-2-tocha.md) | a tocha de interdição |
| [poder](equivalent-exchange-2-poder.md) | o que os itens de poder têm em comum: teclas, combustível, modos e barra rápida |
| [áreas](equivalent-exchange-2-areas.md) | as células que cada item de poder visita, em que ordem e a que custo |
| [ferramentas](equivalent-exchange-2-ferramentas.md) | as dezesseis ferramentas de matéria |
| [elementos](equivalent-exchange-2-elementos.md) | os itens de destruição e dos quatro elementos |
| [anéis](equivalent-exchange-2-aneis.md) | os anéis na mão e no inventário |
| [dispositivos](equivalent-exchange-2-dispositivos.md) | as quatro pedras, o relógio, o Mercurial Eye e as varas de adivinhação |
| [armaduras](equivalent-exchange-2-armaduras.md) | as armaduras de matéria |

O fator das máquinas (`mod_EE.props`) é 16, que também é o padrão e o máximo do original: não muda nada.

## O que é EMC

EMC é um número inteiro que diz quanto vale um item. Tudo o que o Equivalent Exchange 2 troca passa por ele: um item só é aceito na troca se tiver valor, e só sai outro se o valor pago cobrir o dele. Um item sem entrada na tabela não tem valor: não entra nem sai.

Uma ferramenta gasta vale menos: o valor é multiplicado pela fração de durabilidade que resta e arredondado para baixo.

## De onde vêm os valores

O original não calcula valores a partir das receitas. Ele escreve a tabela em código, entrada por entrada, com contas inteiras sobre as entradas anteriores (`ee/EEMaps.java`), e a completa com as integrações do IndustrialCraft 2, do RedPower 2 e do BuildCraft. O Iron Chests acrescenta os seus seis baús por conta própria. A integração do Forestry procura uma classe que não existe na versão do pacote, falha, e nenhum item do Forestry tem valor.

A tabela do projeto é extraída, nunca digitada: `tools/extract/ee2-emc.py` executa as mesmas contas, na mesma ordem, e `tools/ee2-emc-table.py` aplica os ajustes abaixo e escreve `src/main/resources/data/good-old-times/ee2/emc.json`.

Cinco contas do original leem uma entrada que ainda não foi escrita, e somam zero. Quatro resultados ficam como estavam: vara de pesca (12), cama (144), abóbora iluminada (144) e carga de fogo (298). O quinto, o pedregulho musgoso, muda pelo motivo da próxima seção.

## Ajustes (decisões do dono)

- **Oito valores baixaram.** Receitas da 26.4 rendem mais do que as da 1.2.5, e comprar os ingredientes para vender o produto criaria EMC sem fim: porta de ferro 1536 → 512, porta de carvalho 48 → 16, placa de carvalho 52 → 17, pedregulho musgoso 145 → 9, escada de tijolos 96 → 64, escada de tijolos do Nether 6 → 4, cerca de tijolos do Nether 4 → 3, botão de pedra 2 → 1.
- **A esmeralda e as seis ferramentas de esmeralda não têm valor.** No pacote, a esmeralda era uma gema do RedPower achada na mina; hoje os aldeões a vendem.
- **O suporte de poções não tem valor.** O original deu o valor ao bloco, e o item que o jogador segurava era outro, sem entrada.

## Itens do projeto sem valor no pacote

O pacote só dá valor a parte dos itens dos outros mods. O dono decidiu que um item do projeto sem valor recebe um valor derivado da receita **só quando é matéria-prima**: lingote, pó, gema, placa, liga, bloco de metal, borracha ou intermediário bruto. Aparelhos, cabos, canos, ferramentas, armaduras, itens elétricos, células, circuitos, módulos, melhorias e caixas continuam sem valor, como no pacote.

As pepitas de estanho e de prata ficam sem valor, por decisão do dono: um nono do lingote, arredondado para baixo, faria nove pepitas compradas renderem um lingote que vale mais do que elas. A pepita de ouro já era assim na 1.2.5 e não muda. A pitada de pó de ferro também fica sem valor: a receita custa 1449, mas uma planta do IndustrialCraft 2 a dá de graça, e duas fazem um pó de ferro de 256.

Os 22 itens da execução redpower-microblocks ficam todos sem valor, porque nenhum é matéria-prima:

- **ferramentas:** as cinco serras (`diamond_handsaw` e as outras quatro) e a chave de fenda (`screwdriver`);
- **aparelhos:** a mesa de projeto (`project_table`), o controle remoto, o triangulador, os dois farejadores, o mapa sem fio, o rastreador (`wireless_tracker`) e o REP;
- **peças de aparelhos:** `obsidian_stick`, `stone_bowl`, `rether_pearl`, os dois transceptores e as duas antenas, como já era com o graveto impregnado, as engrenagens e os chipsets;
- **o microbloco** (`microblock`): é um id só para todas as formas e materiais, a tabela é por id, e o valor de um corte não teria como seguir o do bloco.

A lista dos itens com valor derivado é escolhida à mão (`derived`, em `tools/tables/ee2-emc.json`); o valor, não. Ele é o custo da receita mais barata, do jogo ou do projeto:

- cada ingrediente conta pelo item mais barato que a receita aceita;
- o balde ou a garrafa que volta não conta;
- a soma é dividida pela quantidade produzida, sem o resto;
- receita que gasta fluido não serve.

O valor fica gravado em `emc.json`, com `order` = [100000, posição na lista em ordem alfabética], ou seja, depois de tudo o que vem do pacote.

Todo item do projeto que não tem valor está em `no_emc.json`, com os que as próximas etapas ainda vão registrar (`planned_without_value`).

## Nenhuma receita cria EMC

`EmcDuplicationTest` lê todas as receitas do jogo e do projeto e falha quando o resultado vale mais do que os ingredientes mais baratos. Um ingrediente sem valor conta pelo custo da sua receita mais barata, e o fluido não conta.

Ficam de fora só os ganhos que o pacote já tinha, em `src/test/resources/ee2/emc_gain_exceptions.json`, cada um com a linha do original: escada de mão, lajes, nove pepitas de ouro por um lingote, os baús do Iron Chests feitos a partir do baú de cobre ou de prata, o triturador e o compressor do IndustrialCraft 2, a tocha de resina, o papel e o pedregulho musgoso do Forestry. Um ganho novo se corrige baixando o valor em `lowered`, não com uma exceção.

## Os campos do arquivo

Cada linha de `emc.json` traz, para um id:

- `emc`: o valor, inteiro maior que zero.
- `order`: o id numérico e o meta que o item tinha na 1.2.5, com a configuração do pacote. A mesa de transmutação percorre os itens nessa ordem, e entre dois de mesmo valor oferece o primeiro. O lingote de estanho e o de cobre eram dois itens cada, um do IndustrialCraft 2 e um do RedPower; vale o menor dos dois ids.
- `listed`: se essa varredura chega ao item. O original registra, para cada id, o maior meta a percorrer (`ee/EEMaps.java`, a integração do RedPower e o Iron Chests); sem registro, só o meta 0. Um item fora da varredura, como o minério de tungstênio, tem valor, mas a mesa só o oferece quando ele é o alvo.

## Como uma execução nova acrescenta os seus itens

1. Registrar os itens e rodar o `runDatagen`.
2. Se um deles é matéria-prima sem valor no pacote, acrescentar o id a `derived`; `python3 -I tools/ee2-emc-table.py --candidates` lista os que têm receita e quanto valeriam.
3. Se um deles tem entrada no original, conferir o id em `ee2`, em `tools/tables/ee2-emc.json`. A tabela já aponta cada entrada para um id do projeto, e a ferramenta só escreve a que tem o id registrado; a que falta é listada ao rodar.
4. Rodar `python3 -I tools/ee2-emc-table.py` (numa worktree, com `--reference` apontando para a pasta do checkout principal) e gravar no commit os arquivos que mudaram. Nenhum é editado à mão; `--check` diz se estão em dia.
