# Cobble Gardens - plantações

Modelos de bloco (Java Block/Item JSON) e texturas das plantações do mod **Crashers Garden**, no estilo do Minecraft.

## Plantações

Trigo, Centeio, Cenoura, Chirívia, Rabanete, Beterraba, Batata, Morango, Mirtilo e Oxicoco.
ids: `wheat`, `rye`, `carrot`, `parsnip`, `radish`, `beetroot`, `potato`, `strawberry`, `blueberry`, `cranberry`.

Cada uma tem 3 estágios (`age=0..2`: broto, crescendo, maduro) e uma versão gigante que cabe em 1 bloco.

## Arquivos

```
assets/crashersgarden/
  blockstates/<id>.json            variantes age=0..2
  models/block/<id>_stage0..2.json modelos dos estágios
  models/block/<id>_giant.json     versão gigante (cabe em 1 bloco, x/z de 0 a 16)
  textures/block/<id>.png          atlas 32x32 por plantação (folhas, flores, texturas dos cubos)
tools/gerar_plantacoes.py          gerador (Python + Pillow): refaz texturas, modelos e blockstates
```

## Notas

- Raízes, frutas, bagas e troncos são cubos 3D; folhas são planos inclinados em leque ou diagonais.
- Trigo e centeio maduros têm 2 blocos de altura (o bloco acima precisa estar livre).
- Os blocos precisam de render type `cutout` (as folhas têm transparência).
- O gerador tem o caminho de saída fixo no topo (`BASE`); ajuste antes de rodar. Atenção: ele apaga os `.png`/`.json` da pasta de saída antes de gerar.
