# RedPower 2: lâmpadas

Especificação do módulo Lighting do RedPower 2.0pr5b2, a versão do FTB Retro SSP. O original foi lido como especificação em `.reference/ftb-retro/decompiled-named/RedPowerLighting-2.0pr5b2/` (`RedPowerLighting`; em `eloraam/lighting/`, `BlockLamp`, `ItemLamp` e `RenderLamp`) e em `RedPowerCore-2.0pr5b2/eloraam/core/RedPowerLib.java` (leitura da energia); o texto abaixo descreve o comportamento com palavras próprias.

## Bloco

São 16 lâmpadas, uma por cor de tintura: `<cor>_lamp`. Todas iguais, salvo a cor.

| Propriedade | Valor |
|---|---|
| Dureza e resistência | 0,5 |
| Ferramenta | nenhuma: quebra à mão e deixa cair ela mesma, sempre apagada |
| Forma | cubo inteiro |
| Cor no mapa | madeira |
| Luz | 15 acesa, 0 apagada |

O original tinha dois blocos, um apagado e um aceso, com a cor no valor extra do bloco. Aqui há um bloco por cor com o estado `lit`, e é esse estado que o mundo salva.

## Energia

- A lâmpada está acesa enquanto qualquer uma das seis faces recebe sinal de redstone, de qualquer força, direto ou através de um bloco sólido.
- A leitura é feita quando a lâmpada aparece no mundo (colocada, criada por comando ou empurrada por pistão) e a cada mudança de um vizinho.
- Acende e apaga no mesmo tique da mudança. A lâmpada de redstone do próprio jogo espera 4 tiques para apagar; esta não espera.
- O pó de redstone se vira para a lâmpada, como para outro componente de redstone. A lâmpada não emite sinal.

## Receita

| Grade | Resultado |
|---|---|
| `GLG` / `GLG` / `GRG` | 1 lâmpada da cor do lumar |

G é vidro comum (`minecraft:glass`), L é o lumar da cor, R é pó de redstone.

## Aparência

- **Apagada:** cubo com a textura `<cor>_lamp`, iluminado pelo ambiente. O item tem sempre esta aparência.
- **Acesa:** cubo com a textura `<cor>_lamp_lit`, com brilho máximo e igual em todas as faces, dentro de uma casca translúcida da cor da lâmpada (`<cor>_lamp_glow`) que passa 5% do bloco para cada lado (de -0,8 a 16,8 no modelo), também com brilho máximo.

## Diferenças

- **Mistura da casca.** O original somava a cor da casca, a meia força, à imagem de trás, e por isso ela só clareava. Um modelo de bloco de hoje não tem mistura aditiva: a casca é translúcida comum, também a meia força, e pode escurecer um fundo mais claro que ela. A conferência do visual é do dono.
