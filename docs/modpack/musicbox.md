# MusicBox: comportamento recriado

Fonte: **MusicBox 1.2.5v1**, do modpack FTB Retro SSP (Minecraft 1.2.5), lido como especificação em `.reference/ftb-retro/decompiled-named/mod_MusicBox/`, junto com `SoundEngine.playRecord` do jogo de então (`.reference/ftb-retro/decompiled-named/minecraft-1.2.5-forge/net/minecraft/client/sound/SoundEngine.java`). Este documento descreve as regras com as nossas palavras; nada do código nem dos textos originais foi copiado.

Código: pacote `com.goodoldtimes.musicbox`. A regra pura `MusicBoxRule` (borda do sinal de redstone e voltas da lista) é a fonte única do que segue em § Redstone e § Tela.

## Bloco

Um bloco só, a caixa de música (`good-old-times:music_box`), com uma entidade de bloco que guarda a música escolhida.

- Material de pedra: som de pedra, quebra na hora (sem tempo de mineração), e só cai como item quando quebrado com uma picareta de qualquer nível. Fonte: `mod_MusicBoxBlock.java` (material de pedra) e o registro em `mod_MusicBox.java` `load`, que não dá dureza ao bloco.
- Aparência: a textura do bloco musical do jogo em todas as faces.
- Só aparece na lista do modo criativo; não tem receita, como no original (que registrava o bloco sem nenhuma receita).
- Clique com a mão sobre o bloco abre a tela de escolha da música (§ Tela).

## Redstone

A caixa olha, a cada tick, se recebe sinal de redstone de algum vizinho, e guarda uma marca "ligada" (começa desligada, com música vazia). A cada tick, nesta ordem:

1. se está ligada e não há sinal, desliga;
2. se está desligada e há sinal, toca a música escolhida e liga.

Por isso só a borda de subida toca: sinal mantido não repete a música, e é preciso tirar o sinal e dá-lo de novo para tocar outra vez. A marca "ligada" e a música são salvas com o mundo, com as chaves `Powered` e `Song`. Fonte: `mod_MusicBoxTile.java` `tick`, `readNbt` e `writeNbt`.

## Tocar

- Há um único canal de música das caixas: uma música nova de qualquer caixa para a que outra caixa tinha começado.
- A música de uma caixa para a música de fundo do jogo enquanto toca: nenhuma outra começa, e a espera até a próxima fica parada até a música da caixa acabar.
- Ouve-se a até 64 blocos da caixa (o original usava 16 × 4 de alcance).
- Uma caixa sem música escolhida, ou com uma música que não existe, para a que estava tocando e não toca nada.

Fonte: `SoundEngine.playRecord` (para o canal de streaming, para a música de fundo, alcance 64), `SoundEngine.tickMusic` (não faz nada enquanto o canal de streaming toca) e `mod_MusicBox.java` `onPlayStreaming` (nome desconhecido não acha som).

## Tela

- Dois botões de 25 × 20, `<` à esquerda e `>` à direita, no meio da tela, e o nome da música escolhida centralizado acima deles.
- `<` vai para a música anterior e, antes da primeira, volta para a última; `>` vai para a seguinte e, depois da última, volta para a primeira.
- O clique escolhe na hora: não há botão de confirmar.
- Ao abrir, a tela começa na música guardada na caixa; se ela não está na lista, começa na primeira.

Fonte: `mod_MusicBoxGUI.java`.

## Músicas

A lista é a das músicas de disco do jogo (o registro de músicas de toca-discos) mais as três que vinham no jar do original: `stillalive.ogg`, `wantyougone.ogg` e `OOT_Secret.wav`. Essas três são músicas de jogos comerciais de terceiros; foram copiadas por decisão do dono do projeto em 2026-12-13, pela regra de `docs/modpack/README.md` § Regra de uso do material original. Os nomes que a tela mostra para elas são nossos.

## Diferenças

- Os toca-discos do jogo não cortam a música de uma caixa nem são cortados por ela: o canal único vale só entre caixas de música.
- A lista da tela é ordenada pelo id da música (o original seguia a ordem interna de um mapa de nomes).
- A tela mostra a descrição da música, não o nome do arquivo que o original mostrava.
