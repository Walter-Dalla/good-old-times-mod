# Equivalent Exchange 2: materiais

Os materiais simples do Equivalent Exchange 2 (versão 1.4.6.7, a do FTB Retro SSP), o conserto com pó de covalência, as estrelas de Klein e o modo como um custo em EMC é pago.

Os materiais não têm comportamento próprio: servem de ingrediente, de combustível de EMC ou de bloco. Todos ficam na aba criativa "Equivalent Exchange 2". A tabela que gera registro, nomes, receitas e testes é `tools/tables/ee2-materials.json`.

## Itens e blocos

| Id | Nome | Para que serve |
|---|---|---|
| `low_covalence_dust` | Low Covalence Dust | Reparar equipamento gasto, o grau mais baixo. |
| `medium_covalence_dust` | Medium Covalence Dust | Reparar equipamento gasto, o grau do meio. |
| `high_covalence_dust` | High Covalence Dust | Reparar equipamento gasto, o grau mais alto. |
| `alchemical_coal` | Alchemical Coal | Combustível de EMC: vale quatro carvões. |
| `mobius_fuel` | Mobius Fuel | Combustível de EMC: vale quatro carvões alquímicos. |
| `aeternalis_fuel` | Aeternalis Fuel | Combustível de EMC: vale quatro Mobius Fuel; entra na matéria escura e na vermelha. |
| `dark_matter` | Dark Matter | Base dos equipamentos e máquinas avançadas e da matéria vermelha. |
| `red_matter` | Red Matter | O degrau acima da matéria escura. |
| `dark_matter_block` | Dark Matter Block | Bloco decorativo e de construção, dureza e resistência 1 000 000. |
| `red_matter_block` | Red Matter Block | O mesmo, com dureza e resistência 2 000 000. |
| `iron_band` | Iron Band | Base dos anéis. |

Os blocos largam a si mesmos e pedem picareta. A dureza é tão alta que, na prática, só as ferramentas de matéria escura e vermelha os quebram; elas chegam numa execução posterior. Pistões não os movem, como no original, em que os dois blocos têm entidade de bloco.

## Receitas sem a pedra filosofal

| Resultado | Receita |
|---|---|
| 40 Low Covalence Dust | sem forma: oito pedregulhos e um carvão vegetal |
| 40 Medium Covalence Dust | sem forma: um lingote de ferro e uma redstone |
| 40 High Covalence Dust | sem forma: um diamante e um carvão mineral (o vegetal não serve) |
| 1 Dark Matter | oito Aeternalis Fuel em volta de um bloco de diamante |
| 4 Dark Matter Block | quatro Dark Matter em quadrado |
| 1 Red Matter | uma fileira de Aeternalis Fuel, uma de Dark Matter e outra de Aeternalis Fuel |
| 4 Red Matter Block | quatro Red Matter em quadrado |
| 1 Iron Band | oito lingotes de ferro em volta de um balde de lava; o balde vazio fica na bancada |

Não há receita de volta dos blocos nem cortador de pedra. Alchemical Coal, Mobius Fuel e Aeternalis Fuel só se fazem com a pedra filosofal. A variante da Iron Band com o Volcanite no lugar do balde fica para uma execução posterior.

## Fornalha

Nenhum destes itens é combustível de fornalha no original.

## Conserto com pó de covalência

Na bancada, em qualquer posição, uma ferramenta ou peça de armadura da tabela mais a quantidade exata de pós do grau dela dão um item novo do mesmo tipo. Nada do item antigo passa para o novo, nem encantamentos nem nome, e um item sem desgaste também é aceito (o pó se perde).

São 86 itens: 49 do jogo, 14 do IndustrialCraft 2 e 23 do RedPower 2. Couro, madeira, pedra e malha pedem pó baixo; ferro, ouro, bronze e gemas, pó médio; diamante, pó alto. A tabela é `data/good-old-times/ee2/repair.json`, escrita por `tools/ee2-repair-table.py`; a regra é `CovalenceRepairRecipe`.

## Estrelas de Klein

Baterias de EMC em seis níveis; cada um guarda quatro vezes o anterior. Uma por pilha. A tabela que gera registro, nomes e testes é `tools/tables/ee2-klein.json`; as regras ficam em `KleinStarRule`.

| Id | Nível | EMC |
|---|---|---|
| `klein_star_ein` | 1 | 50 000 |
| `klein_star_zwei` | 2 | 200 000 |
| `klein_star_drei` | 3 | 800 000 |
| `klein_star_vier` | 4 | 3 200 000 |
| `klein_star_sphere` | 5 | 12 800 000 |
| `klein_star_omega` | 6 | 51 200 000 |

- **Pôr e tirar.** Uma estrela só aceita um valor que caiba inteiro e só entrega um valor que tenha inteiro. Senão, nada muda.
- **Barra.** O original mostrava a carga como desgaste, de 1001 (quase vazia) a 1 (cheia), em milésimos da capacidade. A barra tem o mesmo comprimento: some com 0 pontos, tem 6 de 13 pixels na metade e 13 na estrela cheia. A carga fica no componente `good-old-times:ee2_klein_points`, e não na durabilidade, por isso nada conserta uma estrela.
- **A primeira.** Oito Mobius Fuel em volta de um diamante dão uma Ein vazia.
- **Fusão.** Quatro estrelas do mesmo nível num quadrado de 2 × 2, com qualquer carga e nada mais na bancada, dão uma do nível seguinte com a soma dos pontos, que sempre cabe. A Omega não se funde. O original só escrevia a soma quando o jogador pegava o resultado; aqui ela já aparece nele. Tipo de receita: `good-old-times:ee2_klein_merge` (`KleinMergeRecipe`).

## Como um custo é pago

Os poderes cobram das estrelas e dos combustíveis que o jogador carrega nos 36 espaços do inventário, sem contar a armadura (`FuelPayer`). As fontes são tentadas na ordem da lista, e a primeira que paga o preço **inteiro** paga sozinha: o preço nunca se divide entre duas fontes nem entre duas estrelas. Entre as estrelas, paga a primeira do inventário que tenha o valor todo. Um item pode sair de várias pilhas.

**Essência**, o projétil da pedra filosofal, por unidade:

| Ordem | Fonte | Quantidade |
|---|---|---|
| 1 | uma estrela de Klein | 384 pontos |
| 2 | pó de pedra luminosa | 1 |
| 3 | pólvora | 2 |
| 4 | carvão mineral | 6 |
| 5 | redstone | 12 |
| 6 | carvão vegetal | 24 |

**Reagente**, o combustível dos itens de poder (`equivalent-exchange-2-poder.md` § Combustível). Cada compra tira uma vez da primeira fonte que houver e soma ao medidor do item, seja qual for a falta:

| Ordem | Fonte | Combustível |
|---|---|---|
| 1 | 32 pontos de uma estrela de Klein | 4 |
| 2 | 1 Aeternalis Fuel | 1024 |
| 3 | 1 Mobius Fuel | 256 |
| 4 | 1 bloco de pedra luminosa | 192 |
| 5 | 1 Alchemical Coal | 64 |
| 6 | 1 pó de pedra luminosa | 48 |
| 7 | 1 pólvora | 24 |
| 8 | 1 carvão mineral | 16 |
| 9 | 1 redstone | 8 |
| 10 | 1 carvão vegetal | 4 |

As mesmas fontes, na mesma ordem, também vendem **duração**: 16 ticks de efeito onde a tabela dá 1 de combustível (`FuelPayer.buyDuration`). Alguns poderes cobram ainda um preço de uma fonte só: tantos de um item, somando as pilhas em ordem (`payItem`), ou tantos pontos da primeira estrela que os tenha todos (`payStar`); também aí é o preço inteiro ou nada.
