# Energia: decisões de projeto

Decidido com o dono do projeto em 2026-12-10. Segue as regras de base do `CLAUDE.md`: experiência da 1.2.5 por fora, técnica atual por dentro.

## Decisão

1. **O EU segue a regra do IndustrialCraft 2 1.95b.** A tensão é o tamanho do pacote de energia, não um tipo de energia. Foi descartada a alternativa de um tipo de energia por nível de tensão com explosão para qualquer tipo diferente, porque mudaria a jogabilidade.
2. **Uma interface só para o EU**, com a tensão como número.
3. **Os níveis nomeados (baixa, média, alta, extrema) existem só como rótulo**, derivados do número, para dicas de item, telas e mensagens.
4. **A rede de EU é própria do mod.** Blocos expõem a capacidade de receber, emitir ou conduzir EU pelo API Lookup do Fabric.
5. **A ligação com outros mods é um adaptador na borda** para a biblioteca Team Reborn Energy (versão 5.x para a 26.1 em diante). Ela não é o sistema interno, porque não modela tensão, perda nem pacotes.
6. **MJ do BuildCraft e blutricity do RedPower seguem a mesma lógica:** regras próprias por dentro, adaptador na borda.
   - **Como o MJ ficou (execução `bc-energy`):** regra própria em Java puro, sem classe do jogo, em `com.goodoldtimes.buildcraft.energy`: `MjBuffer` é o reservatório de quem recebe e `EngineRule` a regra comum dos motores. Um bloco recebe MJ expondo um `MjReceiver` pelo API Lookup `good-old-times:mj` (`BuildCraftEnergy.MJ`); os motores respondem em todas as faces. A especificação do comportamento está em `docs/modpack/buildcraft-energia.md`.
   - **Como os motores do Forestry ficaram (execução `forestry-core`):** têm regra própria em Java puro, em `com.goodoldtimes.forestry.energy`: `ForestryEngineRule` cuida da energia e do calor, o estágio (`HeatStage`) sai do calor e o motor nunca explode. Por baixo usam o mesmo `MjBuffer` dos motores do BuildCraft e entregam MJ pelo mesmo API Lookup (`BuildCraftEnergy.MJ`). O motor elétrico (`ElectricalEngineRule`: recebe EU, entrega MJ) e o gerador biológico (`BioGeneratorRule`: biomassa ou biocombustível viram EU) são blocos do modpack e convertem só o que o original convertia; para todo o resto continua valendo "Conversão entre EU, MJ e blutricity: nenhuma". A especificação está em `docs/modpack/forestry-energia.md`.
   - **Como os itens elétricos ficaram (execução `ic2-electric-items`):** a regra é Java puro em `com.goodoldtimes.ic2.item` (`ElectricRule`, `ElectricSpec` e as regras de cada item: `WrenchRule`, `ScannerRule`, `LaserRule`, `SaberRule`, `ArmorRule`, `JetpackRule`, `QuantumRule`). A carga é o componente `good-old-times:charge` da pilha, escrito só por `Ic2Electric`; nenhum outro código lê ou grava o componente direto.

## Comportamento do original que precisa ser preservado

Lido no código descompilado do IC2 1.95b; os números são os do original.

- **Entrada máxima por máquina.** Pacote maior que a entrada máxima explode a máquina. Pacote menor ou igual é aceito. Exemplos: macerador 32, forno de indução 128.
- **Baterias** explodem ao receber pacote maior que a própria saída.
- **Transformadores** convertem entre faixas: 32↔128 (baixa), 128↔512 (média), 512↔2048 (alta).
- **Cabos** perdem energia por bloco, com um valor por tipo de cabo, de modo que o pacote chega menor que saiu.
- **Limites do cabo.** Cada tipo tem um limite acima do qual a isolação se rompe e outro acima do qual o cabo se destrói. A rede usa o menor limite do caminho.
- **Melhoria de transformador.** Cada uma multiplica a entrada máxima da máquina por 4 e sobe o nível em 1.
- **Melhoria de armazenamento.** Cada uma soma 10000 à capacidade da máquina.
- **Pedido de energia.** A máquina só pede energia enquanto couber mais um pacote inteiro no armazenamento.

A tabela dos cabos, a distribuição entre vários destinos, os blocos de armazenamento e os transformadores estão documentados em `docs/modpack/industrialcraft-2.md`. Os geradores e as máquinas estão em `docs/modpack/industrialcraft-2-geradores.md` e `docs/modpack/industrialcraft-2-maquinas.md` (execução `ic2-machines`). Os itens elétricos estão em `docs/modpack/industrialcraft-2-itens.md` (baterias e regra de carga), `docs/modpack/industrialcraft-2-ferramentas.md` e `docs/modpack/industrialcraft-2-armaduras.md` (execução `ic2-electric-items`).

**Regra dos itens elétricos.** Um item carrega ou descarrega só de uma fonte (ou para um consumidor) de nível igual ou maior que o dele; cada movimento é cortado no limite de transferência do item, a não ser quando quem chama o ignora, e depois no que cabe ou no que o item tem; uma pilha de mais de um nunca carrega nem descarrega (um item que empilha fica em pilha de um enquanto tem carga). Um uso que gasta EU puxa antes e depois das peças vestidas que fornecem energia, de nível igual ou maior. Um item elétrico feito na bancada nasce com a soma da carga dos ingredientes elétricos, cortada na carga máxima: receita do tipo `good-old-times:electric_shaped`.

## Pontos em aberto

| Ponto | Situação |
|---|---|
| Nível de tensão da energia que entra de outro mod pelo adaptador | Proposta: o adaptador declara o nível; padrão baixa tensão. Não decidido |
| Taxa de conversão entre EU e a unidade da Team Reborn Energy | Falta conferir a convenção usada pelo TechReborn |
| Conversão entre EU, MJ e blutricity | Decidido: nenhuma, como no modpack original (dono, 2026-12-12) |
| Cobre | O Minecraft atual tem cobre próprio; IC2 e RedPower geravam cada um o seu. Proposta: usar o do jogo e criar só estanho, prata e urânio. Não decidido |
