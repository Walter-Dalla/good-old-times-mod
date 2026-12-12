# BuildCraft: líquidos e energia nos canos

Fonte: **BuildCraft 3.1.5**, do modpack FTB Retro SSP (Minecraft 1.2.5), lido como especificação em `.reference/ftb-retro/decompiled-named/buildcraft-client-B-transport-3.1.5/` (o módulo de transporte) e `buildcraft-client-A-core-3.1.5/` (o núcleo). Este documento descreve as regras com as nossas palavras; nada do código ou dos textos originais foi copiado.

Os tipos de cano, as conexões e os números de cada tipo (vazão, espera, perda) estão em `buildcraft-canos.md`; o MJ e o reservatório, em `buildcraft-energia.md`.

Código: pacote `com.goodoldtimes.buildcraft.transport`, em Java puro (sem classe do jogo), testado sem abrir o jogo. O mundo entra como parâmetro: o tempo do mundo como um número, os vizinhos como interfaces pequenas declaradas junto de cada regra. Os blocos que ligam estas regras ao mundo vêm de outra execução.

## Líquidos

Um cano de líquido tem **sete seções**: uma em cada uma das seis faces e uma no centro. Cada seção guarda **um líquido só**, até 250 unidades mais a vazão do cano (uma unidade é um milésimo de balde). Com a vazão de 20, uma seção do cano de pedra guarda 270; no de ouro, com vazão 80, guarda 330.

Uma seção que tem líquido recusa outro líquido: a resposta é "aceitei 0". Uma seção vazia aceita qualquer líquido, e o novo passa a ser o dela.

O líquido é um valor opaco de quem chama: a regra só compara dois líquidos para ver se são o mesmo.

### Entrada, espera e vazão

- **Entrar.** O líquido entra por uma face e vai para a seção dessa face. A face passa a ser uma **entrada** a cada tentativa de encher, mesmo que nada tenha entrado (seção "Líquidos: saídas").
- **Esperar.** O que entra numa seção espera a espera do cano em tiques (6 no cano comum, 2 no de ouro) antes de poder seguir. Na contagem exata: o que entra no tique *t* fica pronto no tique *t* + espera − 1.
- **Seguir.** A cada tique, cada seção manda adiante no máximo a vazão do cano daquilo que está pronto; o que foi mandado leva de novo espera − 1 tiques para chegar ao destino. De uma face de entrada, o destino é o centro; do centro, as faces de saída; de uma face de saída, o vizinho.
- **Sem lugar.** O que chega a um destino sem espaço volta a ficar pronto na seção de origem e tenta de novo num tique seguinte.

**Exemplo, cano de pedra (espera 6, vazão 20).** Um tanque tenta pôr 1000 unidades na face de baixo a cada tique, a partir do tique 0.

| Tique | Aceito pela face | Na face | No centro |
|---|---|---|---|
| 0 | 270 (a seção inteira) | 270 | 0 |
| 1 a 10 | 0 (cheia) | 270 | 0 |
| 11 | 0 | 250 | 20 |
| 12 a 19 | 20 por tique | 250 | 40 … 180 |

O líquido do tique 0 fica pronto no tique 5 (0 + 6 − 1); no tique 6 as primeiras 20 unidades são mandadas ao centro e chegam no tique 11 (6 + 6 − 1). Daí em diante passam 20 por tique, a vazão. No cano de ouro (espera 2, vazão 80) a face aceita 330 de uma vez e as primeiras 80 unidades chegam ao centro no tique 3.

Sem nenhuma saída, o cano trava depois de 20 tiques (seção "Líquidos: saídas"): no exemplo, o centro para em 180.

### O que o desenho mostra

Para o desenho do cano, cada seção informa o seu líquido e o seu **nível**, de 0 a 1: a média das unidades da seção nos últimos 100 tiques, cortada em 250, dividida por 250. Uma seção com líquido nunca mostra média 0 (vale pelo menos 1 unidade). O original desenha 40 alturas sobre essas 250 unidades.

**Exemplo.** No cano acima, depois do tique 0 a face guarda 270 unidades, mas a média dos últimos 100 tiques é 270 / 100 = 2 (inteiro): o nível é 2 / 250 = 0,008. Depois de 100 tiques a face tem 90 e o centro 180; as médias são 117 e 151, os níveis 0,468 e 0,604.

O líquido entra no tempo do mundo: a espera conta tiques do mundo, não tiques do cano.

Código: `FluidPipeRule` (`fill` para encher uma face, `tick` uma vez por tique do mundo; `units`, `liquid` e `level` de cada seção).
