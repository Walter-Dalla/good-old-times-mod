# Portal Gun: travessia

Fonte: **Portal Gun 1.2.5v1** (iChun), do modpack FTB Retro SSP, lido como especificação em `.reference/ftb-retro/decompiled-named/portalgun/` (o bloco de portal). Descrição com as nossas palavras; nada do código original foi copiado. Visão geral da arma em `portal-gun.md`.

Código: `com.goodoldtimes.portalgun.rule.TravelRule`, sem classes do jogo: `column` (a coluna vigiada), `passes` (se o corpo passa neste tique) e `exit` (onde, com que velocidade e virado para onde ele sai).

Cada portal ocupa duas células (dois blocos vizinhos); a célula que não é a de cima guarda a ligação com o outro portal. Num portal de parede a célula de cima é a de cima de fato; no chão e no teto, as duas ficam lado a lado no eixo longo.

**Coordenadas.** No original a altura `y` de uma entidade é a dos pés mais um deslocamento antigo: 1,62 para o jogador (a altura dos olhos daquela versão); metade da altura da caixa para as coisas cuja posição ficava no meio dela (itens soltos 0,125, orbes de experiência 0,25, blocos caindo e dinamite acesa 0,49, barcos 0,3, carrinhos 0,35, cristal do End 1, o bloco agarrado e o cubo 0,4625); e 0 para as criaturas, a torreta, o rádio, as flechas e os objetos arremessados. Várias fórmulas de saída usam esse `y`, e o deslocamento aparece somado ou subtraído conforme o caso. A regra trabalha com a altura dos pés e recebe esse deslocamento como parâmetro (`legacyOffset`, um `float` como no original: `PortalTravel.legacyOffset` decide o de cada entidade), para que as alturas de saída saiam idênticas às do original em todas elas. Fora do jogador, ele só muda uma saída: da célula de baixo de uma parede para um teto, a coisa sai mais baixa por esse tanto. Na saída, o rádio conta como criatura (pulo e velocidade horizontal de criatura), como no original, onde ele era uma criatura.

## Quem atravessa

- A cada tique, cada célula de portal ligada olha as entidades dentro da sua coluna: a própria célula mais quatro blocos à frente da face do portal. No teto, de quatro blocos abaixo até a célula; no chão, da célula até quatro acima; na parede, quatro blocos para o lado de onde o portal está virado.
- Não atravessam: o projétil da arma, as pinturas, a arma posta no pedestal e o bloco que o jogador segura (estes dois ficam para a execução 32).
- A célula só manda adiante se a ligação estiver completa: a célula de baixo precisa ter um portal ligado; a de cima precisa do par e de que o par esteja ligado.
- A célula de baixo manda para a célula de baixo do portal ligado; a de cima, para a de cima. A exceção é a saída por uma parede vindo do chão ou do teto: as duas células mandam para a célula de baixo da parede de saída, e a altura de saída é fixa.
- Enquanto uma das duas células do portal está mandando alguém, a outra não manda ninguém (evita a mesma entidade passar duas vezes no mesmo tique).
- Se o portal de destino não está mais montado ou é de outro dono, a célula procura de novo o seu par e, achando um portal novo, tenta outra vez.
- Aqui a travessia é decidida no servidor, para todas as entidades. No original o jogador era movido pelo próprio cliente; agora o servidor lê o movimento que o cliente do jogador relatou por último, move o jogador e manda ao cliente a posição e a velocidade de saída juntas. Quando a saída pede pulo, o pulo é feito no servidor e a velocidade resultante vai ao cliente logo depois. Até o cliente relatar de novo, o servidor conta com a velocidade de saída.
- Espectadores não atravessam, como nos portais do próprio jogo. As molduras de item (parentes de hoje da pintura, também penduradas num bloco) ficam como as pinturas, e quem está montado não atravessa sozinho: o veículo o leva.

**A conferir pelo dono** (nenhum gametest vê o cliente de verdade): se o jogador local continua de fato com a velocidade de saída. Casos para olhar no jogo: cair de alto num portal no chão ligado a outro portal no chão (deve sair lançado para cima, um pouco mais rápido do que entrou); andar para dentro de uma parede ligada a um portal no chão (deve sair pulando); cair num portal no chão ligado a uma parede (deve sair empurrado para fora da parede). Se a velocidade se perder no cliente, a saída prevista é um payload do servidor que põe a velocidade no jogador local.

## Quando passa

O corpo é lido pela sua caixa e pela sua velocidade em blocos por tique. Em todos os casos ele precisa estar centrado na célula, a menos de 0,45 bloco do centro:

- **Chão e teto:** a média das distâncias em x e em z entre o centro da caixa e o centro da célula.
- **Parede:** só a distância ao longo da parede (em x numa parede que olha para z, em z numa que olha para x).

E precisa estar encostando no plano do portal ou chegar nele dentro do tique:

- **Teto:** o topo da caixa está exatamente na face de baixo da célula, ou está subindo e a velocidade vertical é maior que a distância que falta até ela.
- **Chão:** os pés estão exatamente na face de cima da célula, ou está caindo e a velocidade vertical (negativa) passa da distância até ela.
- **Parede:** a face da caixa voltada para o portal está exatamente no plano, ou o dobro da velocidade horizontal na direção do portal passa da distância até ele. O dobro vale só para paredes: quem anda chega mais cedo do que quem cai.

Na parede ainda conta a altura: pela célula de cima passa quem tem a cabeça a menos de 0,15 acima do topo dela (ou mais baixa); pela de baixo, quem tem os pés a menos de 0,15 abaixo do piso dela (ou mais alto). Quem pula de leve ou está num degrau ainda passa; quem está bem acima ou abaixo do vão bate na parede.

As comparações de "exatamente" são de igualdade em ponto flutuante, como no original: um corpo parado e encostado passa, um que pare a um fio de distância só passa quando se mover para dentro.

## Saída

Em todos os casos o corpo sai no centro (em x e z) da célula de destino. As velocidades usadas são as de antes da travessia; o giro de ângulo soma ao ângulo atual e o resultado é o resto da divisão por 360 (pode ser negativo, como no original). "Diferença de tipo" é o tipo do portal de saída menos o do de entrada. "Pular" é o pulo normal de uma criatura viva, feito logo depois de posta na saída; as outras entidades (itens, carrinhos, flechas) recebem um empurrão fixo para cima no lugar.

Altura de saída: as fórmulas do original partem do `y` antigo (pés mais o deslocamento de 1,62 do jogador). Onde o deslocamento se cancela, jogador e item saem na mesma altura relativa; onde não se cancela, o jogador sai mais baixo ou mais alto que um item na mesma situação, e isso é mantido.

**Entre chão e teto**, o ângulo do corpo gira 90 graus por unidade de diferença de tipo, e a velocidade horizontal gira junto (um quarto de volta por unidade; diferença de dois inverte as duas componentes).

1. **Teto para teto.** A velocidade vertical é invertida (quem subia sai descendo). A altura dentro da célula se conserva, menos 0,2.
2. **Teto para chão.** A altura dentro da célula se conserva, mais 0,1. Se a velocidade vertical for no máximo 0,1, a criatura pula; outras entidades ganham 0,11 para cima.
3. **Chão para teto.** O topo do corpo fica 0,1 abaixo do topo da célula de saída (o corpo sai pendurado sob o teto), e a velocidade vertical se mantém (continua descendo).
4. **Chão para chão.** A altura dentro da célula se conserva, mais 0,1. A velocidade vertical é invertida e ajustada: numa criatura, perde um vigésimo se ficar abaixo de 0,7 e ganha um doze avos a partir de 0,7; nas outras entidades ganha um terço. Se o resultado for no máximo 0,1, ou se o corpo estava no chão, a criatura pula e as outras ganham 0,2. É o "lançador" clássico: cair entre dois portais no chão acelera até um pouco acima da velocidade de entrada.

**Do chão ou do teto para uma parede**, o corpo sai sempre pela célula de baixo da parede, sai virado para fora da parede (ângulo fixo conforme o lado), a velocidade vertical vira a velocidade horizontal para fora da parede e a vertical fica zero. A distância de queda é zerada.

5. **Teto para parede.** Os pés saem 0,1 acima do piso da célula. A velocidade para fora é a velocidade de subida, no mínimo 0,17.
6. **Chão para parede.** Os pés saem 0,05 acima do piso da célula. A velocidade para fora é a de queda, no mínimo 0,17, e multiplicada por 1,2.

**Da parede para o chão ou o teto**, numa criatura viva a velocidade horizontal é antes multiplicada por 4, e por 0,587167162 a mais se ela não está no chão (compensa o atrito que o jogo aplica a quem anda). O ângulo gira 90 graus por unidade de diferença de tipo. A velocidade com que o corpo entrava na parede vira a velocidade vertical e a horizontal fica zero.

7. **Parede para teto.** O corpo sai descendo, com a velocidade de entrada. Pela célula de cima, a altura dentro da célula se conserva; pela de baixo, ela cai ainda o deslocamento de 1,62 (só o jogador sai mais baixo).
8. **Parede para chão.** O corpo sai subindo, com os pés 0,1 acima do piso da célula. Se a velocidade de saída for no máximo 0,2, a criatura pula e as outras ganham 0,1.

**Entre paredes:**

9. **Parede para parede.** O ângulo gira meia volta mais 90 graus por unidade de diferença de tipo (o corpo sai de costas para a parede de saída). A altura dentro da célula se conserva, mais 0,01, e a velocidade vertical também. A velocidade horizontal gira um quarto de volta por unidade de diferença e, com os dois portais virados para o mesmo lado, inverte as duas componentes; com os portais um de frente para o outro (diferença de dois), fica como está.

## Queda

- Uma saída por parede zera a distância de queda acumulada na hora.
- Quem sai com velocidade vertical maior ou igual a zero (inclusive quem sai por uma parede, cuja velocidade vertical fica zero, e quem pula ao sair) fica guardado pelo portal de saída. A cada tique, assim que a velocidade vertical da entidade deixa de ser positiva (ou ela some), a distância de queda é zerada e ela deixa de ser guardada. Assim quem é lançado para cima por um portal no chão não leva dano pela altura que já tinha caído antes de entrar.

## Sons

- Ao entrar, um som de entrada; ao sair, um som de saída, os dois tocados na própria entidade, volume 0,1 e tom normal. Arquivos originais (decisão do dono).
- Partículas e balas (das torretas, execução 32) atravessam em silêncio.
