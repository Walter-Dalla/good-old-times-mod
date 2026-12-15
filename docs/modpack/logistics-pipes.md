# Logistics Pipes 0.2.5B

Índice da especificação do mod. O Logistics Pipes acrescenta uma rede logística aos canos de itens do BuildCraft: canos que anunciam o que guardam, canos que pedem, canos que fabricam e módulos que dão papéis aos canos de chassi. Cada área tem seu documento; este arquivo guarda o que todas compartilham (vocabulário, constantes, decisões do dono).

## Áreas

- `logistics-pipes-roteamento.md`: a rede de roteadores, o custo das rotas e a detecção dos canos vizinhos.
- `logistics-pipes-transporte.md`: o item em voo, a velocidade, o destino e o que acontece quando não há rota.
- `logistics-pipes-pedidos.md`: pedidos, provedores, fabricantes, satélites e o fornecimento passivo.
- `logistics-pipes-telas.md`: as telas, os slots fantasma e as mensagens enviadas ao servidor.
- `logistics-pipes-chassis.md`: os cinco chassis, os módulos que cada um aceita e o que cada módulo faz.

## O que existe

Treze canos:

- `basic_logistics_pipe`, `request_logistics_pipe`, `provider_logistics_pipe`, `crafting_logistics_pipe`, `satellite_logistics_pipe`, `supplier_logistics_pipe`, `builder_supplier_logistics_pipe`, `liquid_supplier_logistics_pipe`;
- `logistics_chassis_mk1` a `logistics_chassis_mk5`. Os chassis guardam 1, 2, 3, 4 e 8 módulos, nessa ordem.

Duas ferramentas: `logistics_network_monitor` e `logistics_remote_orderer`.

Nove módulos (um item por tipo): `logistics_module_blank`, `logistics_module_item_sink`, `logistics_module_passive_supplier`, `logistics_module_extractor`, `logistics_module_extractor_mk2`, `logistics_module_polymorphic_item_sink`, `logistics_module_quick_sort`, `logistics_module_terminus`, `logistics_module_provider`.

Um gatilho de portão, `logistics_supplier_failed`, e uma ação de portão, `logistics_disable_pipe`. O bloco com entidade de bloco de todos os canos é `logistics_pipe`.

## Vocabulário

### Prioridades de sumidouro

Quando vários destinos aceitam o mesmo item, vence a prioridade maior.

| Nome | Valor | Quem usa |
|---|---|---|
| DEFAULT_ROUTE | 0 | sumidouro de itens com a rota padrão ligada |
| TERMINUS | 1 | módulo terminus |
| ITEM_SINK | 2 | sumidouro de itens e sumidouro polimórfico |
| PASSIVE_SUPPLIER | 3 | fornecedor passivo |

### Modos de transporte e impulso de velocidade

O impulso multiplica a velocidade normal de um cano, 0,01.

| Modo | Impulso |
|---|---|
| UNKNOWN | 1 |
| DEFAULT | 10 |
| PASSIVE | 20 |
| ACTIVE | 30 |

### Modos de extração

NORMAL, LEAVE_FIRST, LEAVE_LAST, LEAVE_FIRST_AND_LAST, LEAVE_ONE.

### Módulos

Os nove ids de `ModuleKind`, na ordem do enum.

| Id | Tem tela |
|---|---|
| `logistics_module_blank` | não |
| `logistics_module_item_sink` | sim |
| `logistics_module_passive_supplier` | sim |
| `logistics_module_extractor` | sim |
| `logistics_module_extractor_mk2` | sim |
| `logistics_module_polymorphic_item_sink` | não |
| `logistics_module_quick_sort` | não |
| `logistics_module_terminus` | sim |
| `logistics_module_provider` | sim |

### Lados do extrator

| Lado | Face do inventário pedida para a extração |
|---|---|
| DEFAULT | a face voltada para o cano (o inverso da orientação do inventário) |
| TOP | a face de cima |
| SIDE | uma face horizontal fixa (a sul): não são aceitos todos os lados horizontais |
| BOTTOM | a face de baixo |

## Constantes

- Detecção: no máximo 100 canos visitados por busca, uma busca a cada 20 ticks, no máximo 50 canos entre dois canos logísticos.
- Um item sem rota espera 40 ticks no cano.

## Identidade de item

Duas pilhas são o mesmo item quando o item e todos os componentes são iguais, ignorando apenas o desgaste (o componente de dano). Decisão do dono em 2026-12-14.

## Dados salvos

- O destino de um item em voo é salvo dentro do item do cano, como subetiqueta opcional `routing`, também nos canos comuns do BuildCraft.
- O trabalho em andamento também é salvo, uma diferença em relação ao original (decisão do dono em 2026-12-15): as pilhas na fila para entrar em um cano, os pedidos que um provedor, um módulo provedor ou um cano de fabricação ainda deve, os extras de um fabricante, o que se perdeu no caminho e um cano de fabricação ou satélite ainda vai pedir de novo, e o que um fornecedor pediu e ainda não recebeu.
- Não são salvos o histórico de disponibilidade e os contadores da sessão.
- Cada documento de área lista as suas chaves.

## Não recriado

- O módulo fornecedor de líquidos: no original não existe item para ele, só o cano.
- As receitas de depuração: servem à depuração, não à progressão do jogador.
- As classes mortas `LogicBasic`, `GuiFilter` e `GuiLogisticsPipe`: arquivos inteiramente comentados no original.
- Os canos de teletransporte: são de outro mod, que não está no modpack; o original só os reconhecia por reflexão.
- A dica extra do pedido remoto, mostrada com shift: cita um terceiro; o item fica sem dica.
