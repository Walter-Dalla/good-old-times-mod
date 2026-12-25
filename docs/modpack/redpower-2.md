# RedPower 2: visão geral

Fonte: **RedPower 2 pr5b2**, do modpack FTB Retro SSP (Minecraft 1.2.5), com sete módulos, lido como especificação em `.reference/ftb-retro/decompiled-named/`. Os sprites do original são reaproveitados; o código e os textos são nossos. Este documento descreve o comportamento em palavras próprias.

## O que esta execução cobre

A primeira parte do RedPower 2: o módulo de mundo (minérios, pedras, plantas), o módulo de iluminação (lâmpadas), os itens de base (materiais, ferramentas de gema, tintas e pincéis) e a fornalha de liga. A segunda parte acrescenta os microblocos, as serras, a chave de fenda e a mesa de projeto. A terceira parte acrescenta os fios e cabos e as portas lógicas. Os tubos, as máquinas e a eletricidade azul ficam para as execuções listadas em "Adiado".

Um documento por área:

- `redpower-2-minerios.md`
- `redpower-2-pedras.md`
- `redpower-2-plantas.md`
- `redpower-2-ferramentas.md`
- `redpower-2-pintura.md`
- `redpower-2-fornalha-de-liga.md`
- `redpower-2-lampadas.md`
- `redpower-2-ajustes.md`
- `redpower-2-microblocos.md` (as peças e as suas regras)
- `redpower-2-hospedeiro.md` (o bloco que as guarda, o desenho e o contrato do núcleo)
- `redpower-2-serras.md`
- `redpower-2-chave-de-fenda.md`
- `redpower-2-bancada.md` (mesa de projeto)
- `redpower-2-fios.md` (fios, cabos e a fronteira com a redstone do jogo)
- `redpower-2-portas.md` (as 25 portas lógicas, as matrizes e as telas)

## Decisões

Do dono do projeto (2026-12-13):

- Não há geração extra de esmeralda: a esmeralda do jogo é a do RedPower.
- Os blocos próprios são `basalt`, `basalt_cobblestone` e `basalt_brick`; o primeiro aparece como "Basalto".
- O vulcão procura lava entre Y -64 e -33 e é cortado no chunk e nos oito vizinhos.
- Os ajustes de musgo e de rachadura e a receita do tijolo cinzelado 2 x 2 são recriados.
- A Disjunção vai em qualquer espada, com peso 10.

Do planejador (o dono pode revisar):

- Usam-se o cobre, a esmeralda, a pepita de ferro e a pepita de cobre do jogo.
- Não há seringueira do RedPower, nem passada de árvores na selva, nem as receitas de madeira de borracha: a madeira de borracha do IC2 já vira tábuas e, na fornalha, tronco de selva.
- As origens dos minérios sobem 4, como na passada do estanho, e só em pedra.
- As ferramentas de gema batem com o dano da 1.2.5 e a velocidade de ataque do jogo.
- Há um bloco de lâmpada por cor, com um estado aceso.
- Quando duas receitas da fornalha de liga servem, vale a de menor id.
- A semente de linho é um drop a mais da grama; a chance do trigo do jogo continua.

## Materiais

Itens simples da base, sem comportamento próprio: pilha de 64, um modelo plano e uma entrada na aba criativa, na ordem da tabela.

| Id | Nome | Origem |
|---|---|---|
| `red_alloy_ingot` | Lingote de Liga Vermelha | fornalha de liga (`redpower-2-fornalha-de-liga.md`) |
| `blue_alloy_ingot` | Lingote de Liga Azul | fornalha de liga |
| `brass_ingot` | Lingote de Latão | fornalha de liga |
| `silicon_boule` | Tarugo de Silício | fornalha de liga, de carvão ou carvão vegetal com areia |
| `silicon_wafer` | Pastilha de Silício | cortada com a serra de diamante (`redpower-2-serras.md`) |
| `blue_doped_wafer` | Pastilha Dopada Azul | fornalha de liga, da pastilha de silício com nikolita |
| `red_doped_wafer` | Pastilha Dopada Vermelha | fornalha de liga, da pastilha de silício com redstone |
| `tinplate` | Folha de Flandres | fornalha de liga; matéria-prima da lata de tinta (`redpower-2-pintura.md`) |
| `fine_copper_wire` | Fio Fino de Cobre | feito com a trefila de diamante |
| `fine_iron_wire` | Fio Fino de Ferro | feito com a trefila de diamante |
| `silver_nugget` | Pepita de Prata | nove por lingote de prata; nove pepitas voltam ao lingote |
| `tin_nugget` | Pepita de Estanho | nove por lingote de estanho; nove pepitas voltam ao lingote |
| `<cor>_lumar` (16) | Lumar <Cor> | redstone, dois corantes da cor (`c:dyes/<cor>`, então o corante índigo vale como azul) e pó de glowstone dão dois |

As etiquetas `c:ingots/red_alloy`, `c:ingots/blue_alloy`, `c:ingots/brass`, `c:nuggets/silver` e `c:nuggets/tin` (cada uma também em `c:ingots` ou `c:nuggets`) deixam as receitas aceitarem os itens de outros mods. As pepitas de ferro e de cobre do original não têm item novo: o jogo já tem as duas.

## Reposição da mão

No modpack é o RedPower que repõe o item da mão. Quando a última unidade do espaço selecionado acaba, ou quando a ferramenta ou a arma na mão quebra, o jogo olha a coluna daquele espaço no inventário, de baixo para cima:

- Se a fileira logo acima da barra tem o mesmo item, a pilha desce para a mão.
- As outras duas fileiras descem um espaço cada, enquanto tiverem o mesmo item. A primeira que tiver outra coisa, ou nada, encerra a descida.
- Se a fileira logo acima não tem o mesmo item, nada se move.

"O mesmo item" ignora o desgaste: uma picareta usada substitui a que quebrou, com o desgaste que já tinha. Num item que não se desgasta, a variante precisa ser igual: uma poção de outro tipo não desce.

A reposição vale quando a ação é do item: colocar um bloco, usar o item no ar, usá-lo numa criatura (tingir a ovelha, selar o porco), quebrar a ferramenta. Não vale, como no original:

- ao comer ou beber, que termina depois do uso: o último pão deixa a mão vazia;
- quando quem pega o item é a criatura ou o bloco: o último trigo dado à vaca ou posto na composteira não é reposto;
- ao vestir uma peça com o clique direito: ela mudou de espaço, não acabou.

Só a mão principal é reposta. No criativo nada se gasta, então nada é reposto. Regra em `HandRefillRule`, aplicação em `HandRefill`.

## Adiado

- Pincel que pinta um bloco (só o tubo é pintável): `redpower-machines`.
- Tubos e máquinas: `redpower-machines`.
- Eletricidade azul, que o fio de liga azul ainda não leva, e molduras: `redpower-blutricity-frames`.
- Bobina de cobre e motor blulétrico: `redpower-blutricity-frames`.
