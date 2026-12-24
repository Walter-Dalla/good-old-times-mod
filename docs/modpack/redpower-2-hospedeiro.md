# RedPower 2: o bloco dos microblocos

Fonte: **RedPower 2 pr5b2** (`RedPowerCore-2.0pr5b2`), lido como especificação em `.reference/ftb-retro/decompiled-named/`. Texto em palavras próprias. `C/` = `RedPowerCore-2.0pr5b2/eloraam/core/`.

O que cabe junto, onde fica cada peça e que caixas se desenham são regras puras, em `redpower-2-microblocos.md`. Aqui está o bloco que guarda as peças: `MicroHostBlock`, `MicroHostBlockEntity`, `MicroPart` e o item `MicroItem`.

## Bloco e formato salvo

Um só bloco (`microblock`), uma só entidade de bloco e um só item servem a todas as formas e materiais. O bloco não tem item próprio: os itens são as peças.

| Propriedade | Valor |
|---|---|
| Dureza e resistência | 0,1 (`RedPowerCore-2.0pr5b2/eloraam/base/BlockMicro.java:12-15`); a de cada peça é a do seu material |
| Luz | passa; o bloco não emite |
| Peças | até 29, uma por lugar (0 a 28) |

**O que o original guarda.** `C/TileCovered.java:10-11` tem dois campos: a máscara dos lugares ocupados (zero ao nascer) e 29 valores, um por lugar. `C/TileCoverable.java` não tem nenhum. Nada roda por tique: a entidade diz que não se atualiza (`C/TileCovered.java:17-19`). O nosso também não.

**Chaves salvas.** O original grava `cvm`, a máscara, e `cvs`, dois bytes por lugar ocupado: o número do material e o da forma (`C/TileCovered.java:117-156`). Esses números dependem da ordem de registro. Aqui se grava a lista `parts`, com um registro por peça:

| Chave | Valor |
|---|---|
| `place` | o lugar, 0 a 28 |
| `shape` | o texto da forma, `cover_1` a `column_3` |
| `material` | o id do material em `MicroMaterials` |

O item leva o componente `good-old-times:microblock` com os mesmos `shape` e `material`. Texto no lugar de número: um material novo na tabela não muda o significado do que já está salvo.

**Ao carregar:**

- um lugar fora de 0 a 28, uma forma desconhecida ou de outra família que a do lugar, um registro sem material e um lugar repetido são pulados, cada um com uma linha de log. O resto carrega;
- um **material desconhecido fica**: é gravado de novo como veio e aparece com a textura de falta do jogo;
- o encaixe não é conferido de novo.

O cliente recebe a mesma lista, com o chunk e a cada mudança.

## Forma

O contorno e a colisão são a soma das caixas inteiras das peças (`MicroGeometry.bounds`; `C/TileCoverable.java:81-172`). A cobertura oca conta inteira: ninguém passa nem mira pelo furo. São dois métodos, `aimShape` e `collisionShape`, hoje iguais.

## Nomes e busca

- O nome do item é o da forma com o nome do bloco do material no meio: "Laje de Mármore". São 31 chaves, `item.good-old-times.microblock.<forma>`. Um material desconhecido mostra o seu id.
- Só têm nome sem número as placas de 1, 2 e 4 oitavos (cobertura, painel e laje, inteiras ou ocas). As outras formas dizem a espessura; a coluna diz o lado, que é o dobro do número da forma: `column_1` é a "Coluna (2/8)", feita da "Tira (2/8)".
- Os microblocos não estão em aba nenhuma do modo criativo. A busca acha os 1.829 (31 formas em 59 materiais), na ordem da tabela de materiais.
- A tabela de saque do bloco é vazia: o que cai são as peças, e quem as conhece é o código.

## Diferenças

- **Bloco vazio.** No original, um bloco sem peças some quando um vizinho muda (`C/TileCovered.java:27-31`). Aqui o bloco sem peças, que só um comando cria, fica: não tem caixa nem desenho.
