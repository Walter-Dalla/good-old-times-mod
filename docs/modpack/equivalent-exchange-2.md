# Equivalent Exchange 2: a tabela de EMC

Especificação do valor de cada item, em palavras próprias, a partir do Equivalent Exchange 2 1.4.6.7 do modpack (`.reference/ftb-retro/decompiled-named/EE2ClientV1.4.6.7/`).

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
- **Entradas à espera.** Treze blocos do original (coletores, relés, condensador, fornalhas, pedestal, tocha e novas) ainda não existem no projeto. A ferramenta lista os seus nomes ao rodar e não os escreve.

## Os campos do arquivo

Cada linha de `emc.json` traz, para um id:

- `emc`: o valor, inteiro maior que zero.
- `order`: o id numérico e o meta que o item tinha na 1.2.5, com a configuração do pacote. A mesa de transmutação percorre os itens nessa ordem, e entre dois de mesmo valor oferece o primeiro. O lingote de estanho e o de cobre eram dois itens cada, um do IndustrialCraft 2 e um do RedPower; vale o menor dos dois ids.
- `listed`: se essa varredura chega ao item. O original registra, para cada id, o maior meta a percorrer (`ee/EEMaps.java`, a integração do RedPower e o Iron Chests); sem registro, só o meta 0. Um item fora da varredura, como o minério de tungstênio, tem valor, mas a mesa só o oferece quando ele é o alvo.

## Como uma execução nova acrescenta os seus itens

1. Registrar os itens e rodar o `runDatagen`.
2. Se um deles corresponde a uma entrada à espera, mover a linha de `awaiting` para `ee2` em `tools/tables/ee2-emc.json`, com o id do projeto.
3. Rodar `python3 -I tools/ee2-emc-table.py` (numa worktree, com `--reference` apontando para a pasta do checkout principal) e gravar no commit os arquivos que mudaram. Nenhum é editado à mão; `--check` diz se estão em dia.
