# Equivalent Exchange 2: materiais

Os materiais simples do Equivalent Exchange 2 (versão 1.4.6.7, a do FTB Retro SSP). Nenhum tem comportamento próprio: servem de ingrediente, de combustível de EMC ou de bloco. Todos ficam na aba criativa "Equivalent Exchange 2". A tabela que gera registro, nomes, receitas e testes é `tools/tables/ee2-materials.json`.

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
