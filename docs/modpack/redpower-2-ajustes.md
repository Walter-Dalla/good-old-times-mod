# RedPower 2: ajustes em blocos do jogo

Especificação dos ajustes que o módulo World do RedPower 2.0pr5b2, a versão do FTB Retro SSP, faz em blocos do próprio jogo. O original foi lido como especificação em `.reference/ftb-retro/decompiled-named/RedPowerWorld-2.0pr5b2/` (`RedPowerWorld`; em `eloraam/world/`, `BlockCobbleMossifier` e `BlockBrickMossifier`); o texto abaixo descreve o comportamento com palavras próprias.

O original tinha duas opções de configuração: uma para o musgo e a rachadura, outra para a receita do tijolo cinzelado. O pacote usava a configuração padrão, com as duas ligadas, então aqui os ajustes valem sempre.

A regra do musgo e a da rachadura estão em `MossRule` (sem classe do Minecraft, testada em `MossRuleTest`).

## Musgo

O pedregulho musgoso e o tijolo de pedra musgoso espalham musgo pela mesma regra, a cada tique aleatório:

1. O bloco acima da fonte precisa ser ar e não ver o céu. Senão nada acontece.
2. A regra olha os quatro vizinhos horizontais, na ordem norte, sul, oeste, leste. Só interessam o pedregulho, que vira pedregulho musgoso, e o tijolo de pedra comum, que vira tijolo de pedra musgoso. Qualquer outro é pulado.
3. O vizinho é pulado se o bloco acima dele não é ar. Se é ar e vê o céu, o tique inteiro acaba ali: os vizinhos seguintes nem são olhados.
4. O vizinho precisa estar molhado: água, parada ou corrente, em um dos quatro lados horizontais dele.
5. Um vizinho molhado é convertido com chance de 1 em 2. O sorteio só é feito para vizinho molhado.

Um mesmo tique pode converter mais de um vizinho.

## Rachadura

Um tijolo de pedra comum que tem lava e água ao mesmo tempo entre os seis vizinhos, paradas ou correntes, vira tijolo de pedra rachado com chance de 1 em 2 por tique aleatório. Só uma das duas não basta, e nesse caso nem há sorteio.

## Tijolo cinzelado

4 tijolos de pedra comuns em 2 × 2 dão 4 tijolos de pedra cinzelados. Aqui é a receita `good-old-times:chiseled_stone_bricks_from_stone_bricks`. A receita do jogo, de duas lajes, continua valendo, e nenhuma outra do jogo ou do mod usa quatro tijolos de pedra em 2 × 2 (gametest `fourStoneBricksCraftChiseled`).

## Como

O original trocava os blocos do jogo por versões próprias. Aqui um mixin (`RandomTickTweaksMixin`) faz os três blocos do jogo (pedregulho musgoso, tijolo de pedra musgoso e tijolo de pedra) receberem tiques aleatórios e chama a regra em cada um, por `MossTweaks` (decisão do dono). Os blocos continuam os do jogo, sem id novo.

O mixin age no estado do bloco, em dois pontos: o estado dos três responde que recebe tiques aleatórios, e o tique aleatório chama a regra antes de seguir para o do jogo, que nesses blocos não faz nada.

"Vê o céu" é o `canSeeSky` do jogo: luz do céu 15 na posição. Vidro no teto conta como céu aberto, como no original. Água e lava são lidas pela tag de fluido, parada ou corrente; um bloco alagado conta como água.

### Mundos salvos antes do mod

Cada seção de chunk guarda a contagem dos blocos que recebem tiques aleatórios e, com a contagem em zero, não sorteia nenhum. Essa contagem não é salva: ao carregar o chunk, a 26.4 monta a seção a partir dos blocos e conta de novo (construtor de `LevelChunkSection`, chamado por `SerializableChunkData.parse`). Por isso os blocos colocados antes do mod passam a receber tiques assim que o chunk carrega, sem precisar mexer neles. O gametest `savedSectionsCountTheTickedBlocks` confere a contagem de uma seção montada desse jeito; um mundo salvo de verdade não foi aberto para o teste.
