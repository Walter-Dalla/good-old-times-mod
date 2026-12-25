# Equivalent Exchange 2: armaduras

As armaduras do EE2 1.4.6.7: matéria escura, matéria vermelha e as quatro peças de matéria vermelha melhoradas, que têm poderes. Código: `Ee2Armor` e o pacote `ee2.armor`; a conta da absorção está em `MatterArmorRule`, sem nenhuma classe do jogo. Os arquivos citados sem caminho são de `.reference/ftb-retro/decompiled-named/EE2ClientV1.4.6.7/ee/` (`mod_EE.java`, uma pasta acima); os do jogo e do Forge, de `minecraft-1.2.5-forge`.

## Absorção

As peças entram no passo de armadura do Forge da 1.2.5, o mesmo das peças do IndustrialCraft 2 (`industrialcraft-2-armaduras.md` § Combinação das peças; `forge/ArmorProperties.java:24-186`). Cada uma segura uma parte do golpe até um limite, contado em vinte e cinco avos de ponto:

| | Parte | Escura | Vermelha | Vermelha melhorada |
|---|---|---|---|---|
| Capacete e botas | 0,2 | 100 | 150 | 250 |
| Peitoral e calças | 0,3 | 150 | 225 | 375 |
| Botas, numa queda | 1, com prioridade 1 | 5 | 10 | 15 |
| O conjunto zera golpes de até | | 20 | 30 | 50 |
| Original | | `ItemDarkArmor.java:27-33` | `ItemRedArmor.java:15-21` | `ItemRedArmorPlus.java:15-21` |

- **Toda fonte de dano.** As peças seguram também o que atravessa a armadura comum: fome, afogamento e vazio (`ArmorProperties.java:35` só faz a pergunta à armadura comum). Um conjunto completo zera qualquer golpe dentro do limite (decisão do dono).
- **Queda.** As botas agem antes das outras peças e seguram só 0,2, 0,4 ou 0,6 de ponto; do resto, as outras três seguram 0,8. O conjunto completo, portanto, **não** zera uma queda.
- **Sem desgaste.** Nenhuma peça se gasta (`ItemDarkArmor.java:17,24-25`).
- **Barra de armadura.** Capacete e botas mostram 4 pontos, peitoral e calças 6: 20 no conjunto (`ItemDarkArmor.java:35-37`; as duas classes vermelhas herdam). Os pontos só aparecem: não seguram nada.

`tools/oracle/run.sh ee2-armor <pasta vazia>` compara a regra com os métodos do original em todos os modos de vestir peças dos três conjuntos, também misturadas, com golpes de 1 a 60 de cada tipo de fonte.
