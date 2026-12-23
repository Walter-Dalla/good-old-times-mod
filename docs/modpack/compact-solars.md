# Compact Solars: comportamento recriado

Fonte: **Compact Solars 2.3.2.10** (cpw), do modpack FTB Retro SSP (Minecraft 1.2.5), lido como especificação em `.reference/ftb-retro/decompiled-named/mod_compactsolars-client-2.3.2.10/`, com a configuração do modpack em `.reference/ftb-retro/original/config/IC2CompactSolars.cfg`. Este documento descreve as regras com as nossas palavras; nada do código nem dos textos originais foi copiado; as texturas e os sons que existem no original são os do próprio mod, e o que ficou desenhado está em `texturas/README.md`.

Código: pacote `com.goodoldtimes.compactsolars`. A tabela `SolarArrayKind` (id, saída, nível) e a regra `SolarArrayRule` (olhada para o sol, carga do item, pacote) são a fonte única dos números abaixo. O mod depende do IndustrialCraft 2: usa a rede de EU, os itens elétricos, a chave inglesa e as receitas do IC2.

## Os painéis

Três painéis solares compactos, cada um equivalente a oito do nível anterior.

| Painel | Id | Saída (EU por tique) | Nível de carga |
|---|---|---|---|
| Low Voltage Solar Array | `good-old-times:lv_solar_array` | 8 | 1 |
| Medium Voltage Solar Array | `good-old-times:mv_solar_array` | 64 | 2 |
| High Voltage Solar Array | `good-old-times:hv_solar_array` | 512 | 3 |

A saída é ao mesmo tempo a produção por tique com sol e o maior pacote que o painel manda na rede. O nível de carga é o nível com que o painel carrega o item do seu espaço: um item de nível maior que o do painel não carrega.

## Geração

Regra em `SolarArrayRule`.

- **Olhada para o sol.** Cada painel tem um contador que começa num valor aleatório de 0 a 63. A cada tique o contador desce um; quando ele estava em 0, o painel olha para o sol e o contador volta a 64. A primeira olhada vem, portanto, entre o 1º e o 64º tique, e as seguintes a cada **65 tiques** (fase 0: tiques 1, 66, 131…; fase 63: tiques 64, 129, 194…).
- **Sol visível** quando: é dia, a dimensão tem céu, o bloco acima do painel vê o céu aberto, e não chove nem troveja, a não ser que o bioma não tenha chuva (aí a chuva não conta). É a mesma condição do painel solar do IC2 (`industrialcraft-2-geradores.md` § Painel solar).
- Antes da primeira olhada o painel não produz nada. Uma nuvem, o anoitecer ou um bloco colocado por cima só são percebidos na olhada seguinte; o sol que volta também.
- **Dimensão sem céu:** o painel não faz nada, nem olha para o sol.
- **Sem armazenamento interno.** A cada tique com sol na última olhada, a produção (a saída inteira do painel; o fator de escala do modpack é 1, um pacote por tique) primeiro carrega o item do espaço, se houver um item elétrico, com o nível do painel e o limite de transferência do item; o que o item não tomou sai na rede como **um único pacote**. O que ninguém aceita na rede se perde: o painel não guarda nada para o tique seguinte.
- Um item que toma toda a produção faz o painel não mandar nada naquele tique.

## O bloco

- Dureza 3, como um bloco de metal: precisa de picareta (qualquer uma) para cair como item. Som padrão (o de pedra).
- Sem direção: não vira para o jogador ao ser colocado, e a chave inglesa nunca o gira.
- Sem aparência acesa: a textura é a mesma com ou sem sol. Topo, fundo e lados têm texturas próprias.
- Emite em todas as faces e não recebe energia.
- Clique direito sem estar agachado abre a tela.
- Ao quebrar, cai o próprio painel e o conteúdo do espaço se espalha no chão.
- **Chave inglesa:** o painel não gira; um clique com a chave sempre o tira, e ele sai inteiro (chance 1,0). O item do espaço se espalha. Ver `industrialcraft-2-ferramentas.md` § Chave inglesa.

## Tela

- Fundo: a tela do painel solar do IC2, reaproveitada (176 × 166).
- O espaço do item em (80, 26).
- A marca do sol em (80, 45), 14 × 14, acesa enquanto o sol foi visto na última olhada.
- O nome do painel em (8, 6) e a palavra "Inventário" no lugar de costume, acima do inventário do jogador.
- Inventário do jogador a partir de (8, 84), barra de atalhos em (8, 142).
- Shift-clique: do espaço do painel vai para o inventário do jogador, a partir do último espaço da barra de atalhos para trás; do inventário principal vai para a barra de atalhos, e da barra para o inventário principal, menos o último espaço dele (o canto inferior direito): no original a faixa de destino terminava um espaço antes, e isso foi mantido. Um shift-clique no inventário nunca põe o item no espaço do painel: ele entra só arrastado.

## Receitas

Em grade 3 × 3, formato `SSS / SXS / SSS`, resultado de 1 unidade. Cada nível parte do anterior:

| Resultado | S | X |
|---|---|---|
| `lv_solar_array` | painel solar do IC2 (`ic2_solar_panel`) | transformador BT (`lv_transformer`) |
| `mv_solar_array` | `lv_solar_array` | transformador MT (`mv_transformer`) |
| `hv_solar_array` | `mv_solar_array` | transformador AT (`hv_transformer`) |

## O que mudou em relação à 1.2.5, e por quê

- **Três blocos em vez de um com metadados.** O original tinha um só bloco cujo tipo vinha dos metadados (e um modo de compatibilidade para mundos de versões anteriores). Aqui são três blocos, cada um com o seu id; o jogador não percebe diferença.
- **Fator de escala fixo em 1.** O original lia da configuração quantos tiques, em média, levava cada pacote; o valor do modpack é 1 (um pacote por tique), e é o único implementado.
- **O espaço só aceita item elétrico, e funis o alcançam**, como o espaço de carga do painel solar do IC2 recriado. No original o espaço aceitava qualquer item (pilha até 64) e só carregava os elétricos; um item que não carrega ficaria parado ali sem efeito. Aqui o espaço aceita item elétrico de qualquer nível, por todas as faces (pilha até 64, como no original); um de nível acima do painel fica ali sem carregar.
- **Técnica moderna por dentro.** Rede de EU, carga de itens elétricos e chave inglesa são as do IC2 recriado (`docs/design/energia.md`); a regra pura não usa nenhuma classe do jogo. Texturas e nomes são nossos.
