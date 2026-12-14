# Portal Gun: travessia

Fonte: **Portal Gun 1.2.5v1** (iChun), do modpack FTB Retro SSP, lido como especificação em `.reference/ftb-retro/decompiled-named/portalgun/` (o bloco de portal). Descrição com as nossas palavras; nada do código original foi copiado. Visão geral da arma em `portal-gun.md`.

Código: `com.goodoldtimes.portalgun.rule.TravelRule`, sem classes do jogo: `column` (a coluna vigiada), `passes` (se o corpo passa neste tique) e `exit` (onde, com que velocidade e virado para onde ele sai).

Cada portal ocupa duas células (dois blocos vizinhos); a célula que não é a de cima guarda a ligação com o outro portal. Num portal de parede a célula de cima é a de cima de fato; no chão e no teto, as duas ficam lado a lado no eixo longo.

**Coordenadas.** No original a altura `y` de uma entidade é a dos pés mais um deslocamento antigo: 1,62 para o jogador (a altura dos olhos daquela versão) e 0 para as outras entidades. Várias fórmulas de saída usam esse `y`, e o deslocamento aparece somado ou subtraído conforme o caso. A regra trabalha com a altura dos pés e recebe esse deslocamento como parâmetro (`legacyOffset`, um `float` como no original: `1.62F` para jogadores, `0` para o resto), para que as alturas de saída saiam idênticas às do original nos dois tipos de entidade.

## Quem atravessa

- A cada tique, cada célula de portal ligada olha as entidades dentro da sua coluna: a própria célula mais quatro blocos à frente da face do portal. No teto, de quatro blocos abaixo até a célula; no chão, da célula até quatro acima; na parede, quatro blocos para o lado de onde o portal está virado.
- Não atravessam: o projétil da arma, as pinturas, a arma posta no pedestal e o bloco que o jogador segura (estes dois ficam para a execução 32).
- A célula só manda adiante se a ligação estiver completa: a célula de baixo precisa ter um portal ligado; a de cima precisa do par e de que o par esteja ligado.
- A célula de baixo manda para a célula de baixo do portal ligado; a de cima, para a de cima. A exceção é a saída por uma parede vindo do chão ou do teto: as duas células mandam para a célula de baixo da parede de saída, e a altura de saída é fixa.
- Enquanto uma das duas células do portal está mandando alguém, a outra não manda ninguém (evita a mesma entidade passar duas vezes no mesmo tique).
- Se o portal de destino não está mais montado ou é de outro dono, a célula procura de novo o seu par e, achando um portal novo, tenta outra vez.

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

Em todos os casos o corpo sai no centro (em x e z) da célula de destino. As velocidades usadas são as de antes da travessia; o giro de ângulo soma ao ângulo atual e o resultado é o resto da divisão por 360 (pode ser negativo, como no original).

## Queda

- Uma saída por parede zera a distância de queda acumulada na hora.
- Quem sai com velocidade vertical maior ou igual a zero (inclusive quem sai por uma parede, cuja velocidade vertical fica zero, e quem pula ao sair) fica guardado pelo portal de saída. A cada tique, assim que a velocidade vertical da entidade deixa de ser positiva (ou ela some), a distância de queda é zerada e ela deixa de ser guardada. Assim quem é lançado para cima por um portal no chão não leva dano pela altura que já tinha caído antes de entrar.

## Sons

- Ao entrar, um som de entrada; ao sair, um som de saída, os dois tocados na própria entidade, volume 0,1 e tom normal. Arquivos originais (decisão do dono).
- Partículas e balas (das torretas, execução 32) atravessam em silêncio.
