# -*- coding: utf-8 -*-
"""Gera texturas, modelos, blockstates, modelos de item e textos (lang) das 7 flores do ccgardens (arte PROVISORIA, procedural).
As flores sao crops do ccclient: mesmo bloco, mesmas propriedades. Modelo em cruz (dois planos); gigante/dourado/estranho sao variantes.
Uso: python gerar_flores.py --saida <raiz de recursos do ccclient>"""
import argparse, json, os, sys
from PIL import Image
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import gerar_plantacoes as g

NS = "ccclient"
# id, nome pt, nome en, cor das petalas (RGB) ou lista (arco-iris), icone vanilla provisorio
FLORES = [
    ("red_flower", "Flor vermelha", "Red flower", (216, 58, 58), "poppy"),
    ("yellow_flower", "Flor amarela", "Yellow flower", (242, 210, 48), "dandelion"),
    ("blue_flower", "Flor azul", "Blue flower", (58, 110, 224), "cornflower"),
    ("orange_flower", "Flor laranja", "Orange flower", (240, 138, 28), "orange_tulip"),
    ("green_flower", "Flor verde", "Green flower", (92, 207, 106), "lily_of_the_valley"),
    ("purple_flower", "Flor roxa", "Purple flower", (154, 74, 216), "allium"),
    ("rainbow_flower", "Flor arco-íris", "Rainbow flower", [(216, 58, 58), (240, 138, 28), (242, 210, 48), (92, 207, 106), (58, 110, 224), (154, 74, 216)], "torchflower"),
]
VERDE = (60, 140, 50, 255); VERDE_ESC = (36, 96, 36, 255); MIOLO = (92, 52, 20, 255)

def pintar(cor, estagio):
    im = Image.new("RGBA", (16, 16), (0, 0, 0, 0)); px = im.load()
    def p(x, y, c):
        if 0 <= x < 16 and 0 <= y < 16: px[x, y] = c
    alt = (4, 9, 13)[estagio]            # altura da haste
    for y in range(16 - alt, 16): p(7, y, VERDE); p(8, y, VERDE_ESC)
    if estagio >= 1:
        for i in range(3): p(5 + i, 12 - i // 2 + (1 if estagio == 1 else 0), VERDE); p(9 + i, 11 + i // 2 - (0 if estagio == 2 else 0), VERDE_ESC)
    cy = 16 - alt
    if estagio == 0:
        for dx in (-1, 0, 1): p(7 + dx + (1 if dx > 0 else 0), cy - (1 if dx else 0), VERDE)
        return im
    if estagio == 1:
        c = tuple(int(v * 0.8) for v in (cor if isinstance(cor, tuple) else cor[0])) + (255,)
        for dx, dy in ((0, -1), (1, -1), (0, -2), (1, -2), (0, 0), (1, 0)): p(7 + dx, cy + dy, c)
        return im
    # estagio 2: flor aberta, 5 petalas em volta do miolo
    petalas = [(-2, 0), (2, 0), (0, -2), (0, 2), (-1, -1), (1, -1), (-1, 1), (1, 1), (-2, -1), (2, -1), (-2, 1), (2, 1), (-1, -2), (1, -2), (-1, 2), (1, 2)]
    cx = 7
    for i, (dx, dy) in enumerate(petalas):
        c = cor[i % len(cor)] if isinstance(cor, list) else cor
        sombra = 0.82 if dy > 0 else 1.0
        p(cx + dx + (1 if dx > 0 else 0), cy + dy, tuple(int(min(255, v * sombra)) for v in c) + (255,))
    for dx in (0, 1):
        for dy in (-1, 0, 1): p(cx + dx, cy + dy, MIOLO)
    return im

def escrever(p, obj):
    os.makedirs(os.path.dirname(p), exist_ok=True)
    with open(p, "w", encoding="utf-8") as f: json.dump(obj, f, indent=2, ensure_ascii=False)

def modelo_cruz(tex): return {"parent": "minecraft:block/cross", "render_type": "minecraft:cutout", "textures": {"cross": f"{NS}:block/{tex}"}}

def modelo_gigante(tex):
    plano = lambda rot, x0, x1, z0, z1: {"from": [x0, 0, z0], "to": [x1, 24, z1], "rotation": {"angle": rot, "axis": "y", "origin": [8, 0, 8]} if rot else {"angle": 0, "axis": "y", "origin": [8, 0, 8]},
        "shade": False, "faces": {"north": {"uv": [0, 0, 16, 16], "texture": "#cross"}, "south": {"uv": [0, 0, 16, 16], "texture": "#cross"}}}
    return {"render_type": "minecraft:cutout", "textures": {"cross": f"{NS}:block/{tex}", "particle": f"{NS}:block/{tex}"},
            "elements": [plano(0, -4, 20, 8, 8), {**plano(0, 8, 8, -4, 20), "faces": {"east": {"uv": [0, 0, 16, 16], "texture": "#cross"}, "west": {"uv": [0, 0, 16, 16], "texture": "#cross"}}}]}

def main():
    ap = argparse.ArgumentParser(); ap.add_argument("--saida", required=True)
    a = ap.parse_args()
    raiz = os.path.join(a.saida, "assets", NS)
    tex, mod, bst, itm, lang = (os.path.join(raiz, d) for d in ("textures/block", "models/block", "blockstates", "models/item", "lang"))
    for d in (tex, mod, bst, itm): os.makedirs(d, exist_ok=True)
    for cid, pt, en, cor, icone in FLORES:
        imgs = [pintar(cor, s) for s in range(3)]
        for s, im in enumerate(imgs): im.save(os.path.join(tex, f"{cid}_stage{s}.png"))
        bloom = imgs[2]
        g.dourar(bloom).save(os.path.join(tex, f"{cid}_gold.png")); g.estranhar(bloom).save(os.path.join(tex, f"{cid}_strange.png"))
        for s in range(2): escrever(os.path.join(mod, f"{cid}_stage{s}.json"), modelo_cruz(f"{cid}_stage{s}"))
        for suf, t in (("", f"{cid}_stage2"), ("_gold", f"{cid}_gold"), ("_strange", f"{cid}_strange")):
            escrever(os.path.join(mod, f"{cid}_stage2{suf}.json"), modelo_cruz(t))
            escrever(os.path.join(mod, f"{cid}_giant{suf}.json"), modelo_gigante(t))
        v = {"age=0": {"model": f"{NS}:block/{cid}_stage0"}, "age=1": {"model": f"{NS}:block/{cid}_stage1"}}
        for gig in ("false", "true"):
            for vis in ("normal", "dourado", "estranho"):
                base = f"{cid}_giant" if gig == "true" else f"{cid}_stage2"
                v[f"age=2,gigante={gig},visual={vis}"] = {"model": f"{NS}:block/{base}" + {"dourado": "_gold", "estranho": "_strange"}.get(vis, "")}
        escrever(os.path.join(bst, f"{cid}.json"), {"variants": v})
        escrever(os.path.join(itm, f"{cid}_seeds.json"), {"parent": "minecraft:item/generated", "textures": {"layer0": "minecraft:item/beetroot_seeds"}})
        escrever(os.path.join(itm, f"{cid}_harvest.json"), {"parent": "minecraft:item/generated", "textures": {"layer0": f"minecraft:item/{icone}"}})
    for idioma, i in (("pt_br", 1), ("en_us", 2)):
        p = os.path.join(lang, idioma + ".json")
        with open(p, encoding="utf-8") as f: d = json.load(f)
        for fl in FLORES:
            nome = fl[i]; cid = fl[0]
            d[f"block.{NS}.{cid}"] = nome
            d[f"item.{NS}.{cid}_seeds"] = ("Semente de " if i == 1 else "") + nome.lower() + ("" if i == 1 else " seeds")
            d[f"item.{NS}.{cid}_harvest"] = ("Colheita: " if i == 1 else "Harvest: ") + nome.lower()
        with open(p, "w", encoding="utf-8", newline="\n") as f: json.dump(d, f, indent=2, ensure_ascii=False); f.write("\n")
    print("ok:", ", ".join(f[0] for f in FLORES))

if __name__ == "__main__":
    main()
