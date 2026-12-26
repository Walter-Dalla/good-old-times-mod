# RedPower 2: implantador, acendedor e montador

As três máquinas que agem no mundo pela face de trabalho. O motor comum, as faces, os quatro sinais e as telas estão em `redpower-2-maquinas.md`; aqui fica o que é só delas.

Fonte: **RedPower 2 pr5b2**, lido como especificação em `.reference/ftb-retro/decompiled-named/`. Texto em palavras próprias. `M/` = `RedPowerMachine-2.0pr5b2/eloraam/machine/`, `C/` = `RedPowerCore-2.0pr5b2/eloraam/core/`, `G/` = `minecraft-1.2.5-forge/net/minecraft/`.

"Em frente" é a célula encostada na face de trabalho.

## Implantador

`M/TileDeploy.java`, `M/TileDeployBase.java`.

### Quando usa

- Lê redstone pelas cinco faces que não são a de trabalho.
- Redstone ligada e máquina inativa: fica ativa e usa um item.
- Redstone desligada e máquina ativa: marca 5 ticks. No fim deles fica inativa, mesmo que a redstone já tenha voltado; nesse caso o próximo uso só vem com um novo aviso de um bloco vizinho.
- Um pulso que chega nesses 5 ticks se perde.

### Que item usa

Percorre os 9 slots em ordem e para no primeiro que **funciona**. Não há lista de itens aceitos: qualquer um é tentado. Os da tag `good-old-times:deployer_blocked` são pulados; a tag vem vazia e existe para quem monta um pacote.

Com cada pilha, tenta nesta ordem:

1. **No bloco em frente, antes de tudo**, os itens que na 1.2.5 agiam antes do bloco (`onItemUseFirst`) sem agachar: chave inglesa, chave de fenda, medidor de EU, transmissor de frequência, melhoria de baú, controle remoto, bolsa do Ender, laser de mineração.
2. **No bloco abaixo da célula em frente, na face de cima**, os demais. É assim que um bloco cai em frente e uma semente vai para a terra lavrada. Corantes, farinha de osso e carrinhos são a exceção: agem no próprio bloco em frente (a planta, o trilho).
3. **No ar**, olhando para fora da máquina: baldes, bolas de neve, ovos. Só conta se a pilha mudou de quantidade ou virou outro item. Comida e arco não fazem nada.
4. **Numa criatura**, a mais próxima na linha que sai do centro da máquina e anda 2,5 blocos: tosquear, tingir, alimentar, selar.

O bloco nunca é acionado: diante de um baú ou de uma alavanca, a máquina não os abre nem vira.

Casos do passo 2, com um item de bloco:

| Embaixo da célula em frente | O bloco vai para |
|---|---|
| bloco comum | a célula em frente |
| ar | a célula de baixo |
| neve fina, grama alta, trepadeira | o lugar deles |
| água, lava ou fogo | a célula em frente |

### De onde usa

O jogador de mentira fica com os olhos 0,01 bloco para fora da face de trabalho e olha para fora. Alcança 5 blocos, como na 1.2.5. Não está agachado. Um bloco que gira ao ser colocado é posto como por um jogador que olha para onde a máquina aponta.

**Baldes.** A linha do olhar anda até 5 blocos: um balde cheio só se esvazia se ela encontra um bloco, e a água fica encostada nele. **Virada para baixo** é diferente. O original punha os olhos 0,01 para **dentro** da máquina, e a linha batia no fundo dela mesma:

- o balde **cheio** se esvazia sempre na célula em frente, até sobre um buraco fundo. Mantido;
- o balde **vazio** nunca pegava nada. É um defeito da posição dos olhos e foi corrigido: pega o líquido que está em frente, com o alcance das outras cinco direções.

### O que fica na máquina

O jogador de mentira recebe os itens da máquina só durante o uso. O que o uso deu a mais (o balde vazio, o segundo de uma pilha de baldes) volta para os slots da máquina; o que não cabe cai em frente. Nenhum item fica com ele, mesmo que o uso do item termine em erro. Nesse caso o erro vai para o log uma vez por item e a máquina segue para o próximo.

O original perdia itens que iam para fora dos 9 primeiros lugares do jogador; aqui não.

Diferenças pedidas pelo jogo atual: uma armadura não é vestida (na 1.2.5 usá-la no ar não fazia nada), e um item que se usa segurando o botão, como o pincel, conta como quem não fez nada.

A máquina não age, e fica ativa como sempre, se o mundo ao alcance dela não está carregado.

## Acendedor

`M/TileIgniter.java`, `M/BlockMachine.java:52-59`. Sem slots, sem tela.

- Lê redstone pelas seis faces.
- **Liga:** põe fogo na célula em frente, só se for ar. Nunca troca um bloco. O fogo segue as regras do jogo: sem chão firme nem nada que queime ao lado, some na hora; dentro de uma moldura de obsidiana, abre o portal.
- **Desliga:** tira da célula em frente o fogo ou o portal do Nether, tenha sido ele quem acendeu ou não.
- **Pausa:** depois de agir, espera 5 ticks sem agir. A redstone que muda nesse meio fica anotada; no fim da pausa, se o estado é outro, ele age uma vez, e essa vez não abre outra pausa.
- **O fogo que não acaba:** com o acendedor ligado e a face de trabalho para cima, o fogo em cima dele não envelhece até sumir e a chuva não o apaga. Desligado, ou virado para outro lado, é um bloco como os outros. O jogo atual pergunta isso a uma tag de blocos, que não vê o estado; por isso há um mixin (`IgniterFireMixin`).
