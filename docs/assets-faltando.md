# CC Gardens: checklist de modelos e assets

Estado em 2026-12-20, conferido nos arquivos do `CC Client` (`main`, versão 0.19.0). Marque `[x]` quando o arquivo final estiver no lugar.

Convenções:
- Raiz dos assets: `CC Client/src/main/resources/assets/ccclient/`.
- **Existe (gerado)**: o arquivo já está lá, feito pelo `tools/gerar_plantacoes.py`. Vale como provisório e pode ser trocado pelo seu.
- **Falta**: não existe arquivo ou usa textura emprestada do Minecraft.
- Item: PNG 16x16. Textura de bloco: atlas 32x32 por planta, como os que já existem.

## Resumo

| Grupo | Total | Situação |
|---|---|---|
| Texturas de item (sementes, colheitas, regador) | 35 | **20 prontas** (10 sementes e 10 colheitas dos crops, ainda fora do repositório); **faltam 15**: 7 sementes e 7 colheitas das flores, e o regador |
| Modelos de item próprios | 35 | existem, mas apontam para texturas vanilla; passam a apontar para `ccclient:item/<id>` |
| Plantas e flores (blocos, modelos, texturas) | 17 | existem (geradas); arte final opcional |
| Ícones, partículas, telas, sons | veja seções 3 a 7 | **faltam** |

## 1. Itens (35 texturas)

Cada linha: textura nova `textures/item/<id>.png` e o modelo `models/item/<id>.json` trocando `layer0` para `ccclient:item/<id>`.

### 1.1 Sementes e colheitas dos crops

20 texturas 16x16 já feitas pelo dono (numeradas 1 a 20 na conversa). A numeração abaixo é a **minha leitura** das imagens: colheitas 1 a 9 e 20, sacos de semente 10 a 19. Os `(conferir)` são palpites sobre qual saco é de qual planta. **Instaladas** no CC Client (branch `texturas-itens-crops`, textura em `textures/item/` e os 20 modelos apontando para `ccclient:item/<id>`); os `[ ] .json` abaixo desses ficam como feitos quando a branch for mesclada.

| Planta | Semente (textura) | Semente (modelo) | Colheita (textura) | Colheita (modelo) |
|---|---|---|---|---|
| Trigo | [x] `wheat_seeds.png` (arte nº 19) (conferir) | [ ] `wheat_seeds.json` | [x] `wheat_harvest.png` (arte nº 20) | [ ] `wheat_harvest.json` |
| Centeio | [x] `rye_seeds.png` (arte nº 14) (conferir) | [ ] `rye_seeds.json` | [x] `rye_harvest.png` (arte nº 4) | [ ] `rye_harvest.json` |
| Cenoura | [x] `carrot_seeds.png` (arte nº 12) | [ ] `carrot_seeds.json` | [x] `carrot_harvest.png` (arte nº 3) | [ ] `carrot_harvest.json` |
| Chirívia | [x] `parsnip_seeds.png` (arte nº 13) (conferir) | [ ] `parsnip_seeds.json` | [x] `parsnip_harvest.png` (arte nº 5) | [ ] `parsnip_harvest.json` |
| Rabanete | [x] `radish_seeds.png` (arte nº 18) | [ ] `radish_seeds.json` | [x] `radish_harvest.png` (arte nº 9) | [ ] `radish_harvest.json` |
| Beterraba | [x] `beetroot_seeds.png` (arte nº 11) (conferir) | [ ] `beetroot_seeds.json` | [x] `beetroot_harvest.png` (arte nº 2) | [ ] `beetroot_harvest.json` |
| Batata | [x] `potato_seeds.png` (arte nº 10) (conferir) | [ ] `potato_seeds.json` | [x] `potato_harvest.png` (arte nº 1) | [ ] `potato_harvest.json` |
| Morango | [x] `strawberry_seeds.png` (arte nº 17) | [ ] `strawberry_seeds.json` | [x] `strawberry_harvest.png` (arte nº 7) | [ ] `strawberry_harvest.json` |
| Mirtilo | [x] `blueberry_seeds.png` (arte nº 15) | [ ] `blueberry_seeds.json` | [x] `blueberry_harvest.png` (arte nº 6) | [ ] `blueberry_harvest.json` |
| Oxicoco | [x] `cranberry_seeds.png` (arte nº 16) (conferir) | [ ] `cranberry_seeds.json` | [x] `cranberry_harvest.png` (arte nº 8) | [ ] `cranberry_harvest.json` |

### 1.2 Sementes e colheitas das flores

| Flor | Semente (textura) | Semente (modelo) | Colheita (textura) | Colheita (modelo) |
|---|---|---|---|---|
| Flor vermelha | [ ] `red_flower_seeds.png` | [ ] `red_flower_seeds.json` | [ ] `red_flower_harvest.png` | [ ] `red_flower_harvest.json` |
| Flor amarela | [ ] `yellow_flower_seeds.png` | [ ] `yellow_flower_seeds.json` | [ ] `yellow_flower_harvest.png` | [ ] `yellow_flower_harvest.json` |
| Flor azul | [ ] `blue_flower_seeds.png` | [ ] `blue_flower_seeds.json` | [ ] `blue_flower_harvest.png` | [ ] `blue_flower_harvest.json` |
| Flor laranja | [ ] `orange_flower_seeds.png` | [ ] `orange_flower_seeds.json` | [ ] `orange_flower_harvest.png` | [ ] `orange_flower_harvest.json` |
| Flor verde | [ ] `green_flower_seeds.png` | [ ] `green_flower_seeds.json` | [ ] `green_flower_harvest.png` | [ ] `green_flower_harvest.json` |
| Flor roxa | [ ] `purple_flower_seeds.png` | [ ] `purple_flower_seeds.json` | [ ] `purple_flower_harvest.png` | [ ] `purple_flower_harvest.json` |
| Flor arco-íris | [ ] `rainbow_flower_seeds.png` | [ ] `rainbow_flower_seeds.json` | [ ] `rainbow_flower_harvest.png` | [ ] `rainbow_flower_harvest.json` |

### 1.3 Regador

- [ ] `textures/item/watering_can.png` (hoje usa `minecraft:item/water_bucket`).
- [ ] Variante cheia e vazia (`watering_can_empty.png`, `watering_can_full.png`) e o modelo `models/item/watering_can.json` escolhendo por estado. **Decisão sua:** uma só textura ou duas?
- [ ] Ícone da carga de água do regador (barra ou número) para a tela e o item.
- [ ] **Tiers do regador (ccclient 0.22.0):** `watering_can` agora é o de **latão**; ferro, ouro e diamante usam provisoriamente a textura do regador atual (`minecraft:item/water_bucket`). Faltam 3 texturas e trocar a linha `layer0` de cada modelo:
  - [ ] `textures/item/watering_can_iron.png` (`models/item/watering_can_iron.json`)
  - [ ] `textures/item/watering_can_gold.png` (`models/item/watering_can_gold.json`)
  - [ ] `textures/item/watering_can_diamond.png` (`models/item/watering_can_diamond.json`)

## 2. Plantas e flores (17): modelos, blockstates e texturas

Tudo isso **existe (gerado)**. A coluna de arte final serve só para você marcar quando pintar por cima. Cada planta tem 1 blockstate, 8 modelos de bloco e as texturas de bloco.

Modelos de bloco por planta (`models/block/`): `<id>_stage0`, `<id>_stage1`, `<id>_stage2`, `<id>_stage2_gold`, `<id>_stage2_strange`, `<id>_giant`, `<id>_giant_gold`, `<id>_giant_strange`.

### 2.1 Crops

| Planta | Blockstate | 8 modelos | Textura normal | Textura dourada | Textura estranha |
|---|---|---|---|---|---|
| Trigo | [x] `wheat.json` | [x] `wheat_*` | [ ] arte final `wheat.png` | [ ] `wheat_gold.png` | [ ] `wheat_strange.png` |
| Centeio | [x] `rye.json` | [x] `rye_*` | [ ] arte final `rye.png` | [ ] `rye_gold.png` | [ ] `rye_strange.png` |
| Cenoura | [x] `carrot.json` | [x] `carrot_*` | [ ] arte final `carrot.png` | [ ] `carrot_gold.png` | [ ] `carrot_strange.png` |
| Chirívia | [x] `parsnip.json` | [x] `parsnip_*` | [ ] arte final `parsnip.png` | [ ] `parsnip_gold.png` | [ ] `parsnip_strange.png` |
| Rabanete | [x] `radish.json` | [x] `radish_*` | [ ] arte final `radish.png` | [ ] `radish_gold.png` | [ ] `radish_strange.png` |
| Beterraba | [x] `beetroot.json` | [x] `beetroot_*` | [ ] arte final `beetroot.png` | [ ] `beetroot_gold.png` | [ ] `beetroot_strange.png` |
| Batata | [x] `potato.json` | [x] `potato_*` | [ ] arte final `potato.png` | [ ] `potato_gold.png` | [ ] `potato_strange.png` |
| Morango | [x] `strawberry.json` | [x] `strawberry_*` | [ ] arte final `strawberry.png` | [ ] `strawberry_gold.png` | [ ] `strawberry_strange.png` |
| Mirtilo | [x] `blueberry.json` | [x] `blueberry_*` | [ ] arte final `blueberry.png` | [ ] `blueberry_gold.png` | [ ] `blueberry_strange.png` |
| Oxicoco | [x] `cranberry.json` | [x] `cranberry_*` | [ ] arte final `cranberry.png` | [ ] `cranberry_gold.png` | [ ] `cranberry_strange.png` |

### 2.2 Flores

As flores têm uma textura por estágio, além do dourado e do estranho.

| Flor | Blockstate | 8 modelos | Estágio 0 | Estágio 1 | Estágio 2 | Dourada | Estranha |
|---|---|---|---|---|---|---|---|
| Flor vermelha | [x] `red_flower.json` | [x] `red_flower_*` | [ ] `red_flower_stage0.png` | [ ] `red_flower_stage1.png` | [ ] `red_flower_stage2.png` | [ ] `red_flower_gold.png` | [ ] `red_flower_strange.png` |
| Flor amarela | [x] `yellow_flower.json` | [x] `yellow_flower_*` | [ ] `yellow_flower_stage0.png` | [ ] `yellow_flower_stage1.png` | [ ] `yellow_flower_stage2.png` | [ ] `yellow_flower_gold.png` | [ ] `yellow_flower_strange.png` |
| Flor azul | [x] `blue_flower.json` | [x] `blue_flower_*` | [ ] `blue_flower_stage0.png` | [ ] `blue_flower_stage1.png` | [ ] `blue_flower_stage2.png` | [ ] `blue_flower_gold.png` | [ ] `blue_flower_strange.png` |
| Flor laranja | [x] `orange_flower.json` | [x] `orange_flower_*` | [ ] `orange_flower_stage0.png` | [ ] `orange_flower_stage1.png` | [ ] `orange_flower_stage2.png` | [ ] `orange_flower_gold.png` | [ ] `orange_flower_strange.png` |
| Flor verde | [x] `green_flower.json` | [x] `green_flower_*` | [ ] `green_flower_stage0.png` | [ ] `green_flower_stage1.png` | [ ] `green_flower_stage2.png` | [ ] `green_flower_gold.png` | [ ] `green_flower_strange.png` |
| Flor roxa | [x] `purple_flower.json` | [x] `purple_flower_*` | [ ] `purple_flower_stage0.png` | [ ] `purple_flower_stage1.png` | [ ] `purple_flower_stage2.png` | [ ] `purple_flower_gold.png` | [ ] `purple_flower_strange.png` |
| Flor arco-íris | [x] `rainbow_flower.json` | [x] `rainbow_flower_*` | [ ] `rainbow_flower_stage0.png` | [ ] `rainbow_flower_stage1.png` | [ ] `rainbow_flower_stage2.png` | [ ] `rainbow_flower_gold.png` | [ ] `rainbow_flower_strange.png` |

### 2.3 Marca de pólen (`!`)

- [x] Modelo `models/block/pollen_mark.json` e `pollen_mark_giant.json` (gerados).
- [ ] Arte final de `textures/block/pollen_mark.png`.

### 2.4 Verificar no jogo

- [ ] O Dourado e o Estranho (gerados por troca de cor) ficaram bonitos em **todas** as 17 plantas; onde ficar feio, pintar à mão.
- [ ] Tom do solo mudando com a água (o GDD pede). Não achei textura de solo no repositório; conferir se existe e como aparece.

## 3. Ícones de água e de estado

- [x] `textures/gui/jardim/agua_baixa.png` (existe).
- [x] `textures/gui/jardim/agua_seca.png` (existe).
- [ ] Ícone de hidratação cheia (opcional, só se quiser mostrar sempre).
- [ ] Ícones dos níveis de hidratação 1 a 5, se o holograma e a tela mostrarem o nível.

## 4. Partículas

Não achei nenhuma partícula do mod no repositório (textura ou código). Cada uma pede textura em `textures/particle/` e um arquivo em `particles/`.

- [ ] Gotas ao regar.
- [ ] Brilho de mutação nova.
- [ ] Brilho do Dourado.
- [ ] Efeito do Estranho.
- [ ] Estrelas na colheita de 3★.
- [ ] Pólen coletado (flores).

## 5. Telas do `/jardinagem` (tema pedra, madeira e dourado)

As telas hoje usam o tema do CC Client (molduras, cards, abas). Não há arte própria do jardim além dos 2 ícones de água.

- [ ] Ícone das 4 abas: Perfil, Index, Feira, Vender.
- [ ] Retrato ou card de cada planta no Index (17), com estado de bloqueado e de descoberto.
- [ ] Ícone de estrela (1★, 2★, 3★) para etiqueta e telas, se não usar só o texto.
- [ ] Ícones das mutações no Index e na etiqueta (Gigantesco, Dourado, Estranho, Molhado e as de evento).
- [ ] Ícone de cada mulch na tela (8: coarse, growth, humid, loamy, peat, rich, sandy, surprise). A textura do item vem do Cobblemon; só o ícone de tela é nosso, se quiser.
- [ ] Ícones de recompensa do Index (marcos 25%, 50%, 75%, 100%).
- [ ] Ícone de estoque e de cota na Feira; selo de esgotado.
- [ ] Barra de XP e selo de nível (se quiser arte própria).

## 6. Holograma ao olhar a planta

- [ ] Fundo e moldura do painel (umidade, tempo, mutações, dono). O código desenha o painel; não achei arte dedicada.
- [ ] Ícones pequenos das linhas (gota, relógio, estrela, dono).

## 7. Sons (opcional)

Nenhum som do mod hoje.

- [ ] Regar.
- [ ] Colher.
- [ ] Plantar.
- [ ] Coletar pólen.
- [ ] Mutação nova.

## Como entregar

1. Itens: um PNG 16x16 por item em `textures/item/<id>.png`. Diga quais já estão prontos e eu ajusto os 35 modelos de item para apontar para eles.
2. Plantas e flores: se pintar por cima do gerado, mantenha o atlas de 32x32 e os mesmos nomes; senão o gerador `tools/gerar_plantacoes.py` refaz tudo.
3. Ícones, partículas e telas: nomes e tamanhos na seção correspondente; o código das telas ajusta as posições quando a arte chegar.
