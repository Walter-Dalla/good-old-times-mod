# Mapa Insanity: conversão da 1.2.5 para a 26.4

Plano para trazer o mapa padrão do modpack de origem ("Insanity") para a 26.4 sem perder nada.

**Situação: rascunho, escrito em 2026-12-15. Revisar quando todos os mods de `docs/OBJETIVO.md` estiverem recriados**, antes de virar pendência ou execução. O que revisar está na última seção.

## Por que esperar

O mapa é feito quase todo de mods que ainda não existem no projeto: cerca de 70% dos blocos são do RedPower 2, e o funcionamento depende também do Wireless Redstone e do Equivalent Exchange 2. Um mapa convertido antes disso não é jogável.

## O mapa

Medido em 2026-12-15, lendo os arquivos de região do original (`C:\Users\walter\Desktop\Map_Insanity`, 28 MB, formato Anvil da 1.2.5, `version` 19133, sem `DataVersion`).

- **Overworld:** mundo vazio (gerador YUNoMakeGoodMap), 5.450 chunks salvos, cerca de 16 mil blocos, todos entre y 189 e 226.
- **Nether:** vazio, 784 chunks, 22 blocos, um baú alquímico e uma placa.
- **End:** o do jogo, intacto: dragão vivo, 22 cristais, nenhuma tile entity.
- **`level.dat`:** nome "Insanity", sobrevivência, nascimento em (7, 217, -2), tempo 1.942.439, inventário do jogador vazio.
- **Arquivos laterais:** `EnderStorage/` (25 inventários por frequência), `EnderChest/` (6), `RedstoneEther/` nas três dimensões, `mod_PortalGun_world.properties` (regras do Portal Gun por mundo), `NEI.cfg` (não se converte).

### Blocos e tile entities por mod

| Mod | Blocos (id numérico) | Tile entities |
|---|---|---|
| RedPower 2 | pedra do mod 143:1 (8.177); microbloco 128 (1.927); lâmpadas 132 e 133 (380); moldura 135 (185); lógica 134 (105); painel de máquina 137 (87); máquina 136 (72); aparelho 127 (1); periféricos 130 e 131 (3) | `Covers` 998, `Redwire` 558, `RedCable` 171, `InsRedwire` 136, `Bluewire` 30, `RPFrame` 185, `RPLgSmp` 89, `RPLgPtr` 11, `RPLgStor` 2, `RPLgAr` 2, `RPLgAdv` 1, `RPGrate` 54, `RPAccel` 33, `RPMotor` 32, `RPTube` 26, `RPRTube` 5, `RPBatBox` 18, `RPRegulate` 18, `RPTranspose` 2, `RPFilter` 1, `RPRetrieve` 1, `RPAdvBench` 1, `RPConCPU` 1, `RPConDisp` 1, `RPConIOX` 1, `RPConRibbon` 3 |
| Wireless Redstone | 180 (153) | `Wireless Receiver` 110, `Wireless Transmitter` 43 |
| Equivalent Exchange 2 | baú 177 (19 + 1 no Nether); tocha 178 (98) | `Alchemical Chest` 20 |
| IndustrialCraft 2 | cabo 228 (40); bloco elétrico 227 (11); máquina 250:14 (1) | `Cable` 40, `MFSU` 10, `HV-Transformer` 1, `Mass Fabricator` 1 |
| EnderStorage | 209 (7) | `Ender Chest` 7 |
| MusicBox | 215 (3), dono do id não conferido | `MusicBox` 3 (com a música escolhida) |
| Jogo base | cerca de 45 tipos; os maiores: arenito 24 (1.561), placa de parede 68 (216), tocha 50 (85), laje 44 (70), glowstone 89 (46) | `Sign` 217 (texto), `MobSpawner` 7, `Cauldron` 3 (suporte de poções), `Chest` 1, `Airportal` 1 |

### Itens dentro de inventários

Além dos mods acima: Forestry (cápsulas refratárias, 9 princesas com genética na tag, ferramentas), Logistics Pipes (canos e módulos) e BuildCraft (balde de óleo). Itens de EE2 trazem tag de carga (`chargeLevel`, `chargeGoal`, `chargeTicks`). Três ids de item não aparecem nas configurações e ficam por identificar: 4067, 7493 (o dano é uma frequência; deve ser a bolsa do EnderStorage) e 13463.

## Por que não o upgrade do jogo

Os blocos e itens dos mods são números definidos nas configurações do modpack de origem. O conversor do jogo só conhece os números do próprio jogo e descartaria o resto. Não foi conferido se a 26.4 ainda abre um save da 1.2.5; o plano não depende disso.

## Plano

1. **Guardar o original.** Copiar o mapa para `.reference/` (fora do git, como os jars) e anotar o hash. Toda conversão parte dessa cópia, nunca de um mapa já convertido.
2. **Inventário como lista de conferência.** Um script do repositório lê os `.mca` e o NBT antigos e conta blocos (id, meta), tile entities, entidades e itens. É ele que prova que nada se perdeu. A contagem acima veio de um rascunho desse script, que não foi guardado.
3. **Tabela de legado por mod.** (id numérico, meta, dados da tile entity) para bloco e entidade de bloco de hoje; (id de item, dano, tag) para item de hoje. Fontes: as configurações em `.reference/ftb-retro/original/` e o código em `decompiled-named/`. Só precisa cobrir o que o inventário lista.
4. **Importador dentro do mod, só para desenvolvimento.** Um comando lê os `.mca` antigos e coloca blocos e entidades de bloco num mundo vazio da 26.4 pelos registros reais do mod. O save que sai é nativo da 26.4; nada escreve o formato de chunk por fora. As coordenadas não mudam.
5. **Dados laterais.** `EnderStorage/*.dat` para o dado salvo do EnderStorage; `RedstoneEther/` para o do Wireless Redstone; `level.dat` (nascimento, tempo, modo de jogo); `mod_PortalGun_world.properties` para as regras do Portal Gun.
6. **Geração vazia.** Overworld e Nether com gerador vazio, para os chunks novos continuarem vazios.
7. **Verificação.** Reler o mundo convertido, comparar as contagens com o inventário, exigir zero entradas sem mapeamento, e a conferência visual do dono.

## Pontos difíceis

- **Computador do RedPower.** Não há unidade de disco no mapa: o programa vive só nos 8 KB de RAM e nos registradores salvos em `RPConCPU`. Para continuar rodando, o emulador recriado tem de ser compatível byte a byte com o original.
- **Coberturas e fios no mesmo bloco.** Os campos `cvm` e `cvs` descrevem as coberturas; o modelo de dados dos microblocos está em `docs/modpack/redpower-2-hospedeiro.md`; o mapeamento ainda está por fazer.
- **Estado elétrico.** Cargas de blutricity (`vcap`, `chg`, `stor`), energia das MFSU, temporizadores (`RPLgPtr`), contadores (`RPLgStor`).
- **Princesas com genética.** A tag do item precisa do modelo de genoma da `forestry-finish`.
- **Bioma.** O mundo vazio original tem biomas normais, então monstros nascem nas plataformas. O preset vazio do jogo usa um bioma onde nada nasce; manter o comportamento pede uma dimensão própria por datapack.

## Decisões do dono, em aberto

1. **End:** converter bloco a bloco ou deixar o jogo gerar um novo (está intacto; o terreno mudaria).
2. **Bioma do mundo vazio:** biomas normais, como no original, ou o bioma vazio do jogo.
3. **Onde fica o mapa convertido.** É obra de terceiros (equipe do FTB); a sugestão é mantê-lo fora do git, como os jars.

## O que revisar quando os mods estiverem prontos

- Refazer o inventário (passo 2) e conferir cada linha da tabela contra os ids de `docs/modpack/ids.md`: todo bloco, tile entity e item do mapa tem destino?
- Conferir o dono dos ids 215, 4067, 7493 e 13463 e o que é a pedra 143:1.
- Conferir se cada entidade de bloco recriada guarda o estado que o original guardava (os campos das amostras: frequências, cargas, RAM da CPU, música, direção, coberturas). O que faltar vira pendência de fidelidade do mod, não remendo do importador.
- Conferir na 26.4 as APIs do passo 4 e do passo 6 (`docs/fabric-delta/`, `scripts/mc-api.sh`) e se o jogo ainda abre saves da 1.2.5.
- Fechar as três decisões do dono e então criar a pendência e a linha em `docs/PLANO-MESTRE.md`.
