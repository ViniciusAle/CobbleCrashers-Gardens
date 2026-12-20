# -*- coding: utf-8 -*-
"""Confere a saida do gerador: JSON valido, namespace ccclient, render_type cutout, texturas e modelos existentes.
Uso: python validar_plantacoes.py --saida <raiz de recursos do ccclient> [--crops wheat]
Sai com codigo 1 e lista todos os erros se algo estiver errado."""
import argparse, itertools, json, os, sys

NS = "ccclient"

def validar(saida, crops):
    raiz = os.path.join(saida, "assets", NS)
    erros = []
    def ler(caminho):
        try:
            with open(caminho, encoding="utf-8") as f: return json.load(f)
        except (OSError, ValueError) as e:
            erros.append(f"{caminho}: {e}"); return None
    def ref(r, onde):
        if not r.startswith(NS + ":") and not r.startswith("minecraft:"): erros.append(f"{onde}: referencia fora de ccclient/minecraft: {r}")
        return r.split(":", 1)[-1]
    for cid in crops:
        bs = ler(os.path.join(raiz, "blockstates", cid + ".json"))
        if bs is not None:
            variantes = bs.get("variants", {})
            if "multipart" in bs:
                for parte in bs["multipart"]:
                    rel = ref(parte["apply"]["model"], f"blockstate {cid}")
                    if not os.path.exists(os.path.join(raiz, "models", rel + ".json")): erros.append(f"blockstate {cid}: modelo ausente {rel}")
                variantes = {}
            for age, agua, gigante, visual in ([] if "multipart" in bs else itertools.product(range(3), ("ok", "baixa", "seca"), ("false", "true"), ("normal", "dourado", "estranho"))):
                if not any(all(kv in {f"age={age}", f"agua={agua}", f"gigante={gigante}", f"visual={visual}"} for kv in k.split(",")) for k in variantes):
                    erros.append(f"blockstate {cid}: estado sem modelo age={age},agua={agua},gigante={gigante},visual={visual}")
            for k, v in variantes.items():
                for m in (v if isinstance(v, list) else [v]):
                    rel = ref(m["model"], f"blockstate {cid}")
                    if rel.startswith("block/") and not os.path.exists(os.path.join(raiz, "models", rel + ".json")): erros.append(f"blockstate {cid}: modelo ausente {rel}")
        for nome in [f"{cid}_stage{a}" for a in range(3)] + [f"{cid}_giant", f"{cid}_stage2_gold", f"{cid}_giant_gold", f"{cid}_stage2_strange", f"{cid}_giant_strange"]:
            m = ler(os.path.join(raiz, "models", "block", nome + ".json"))
            if m is None: continue
            if m.get("render_type") != "minecraft:cutout": erros.append(f"modelo {nome}: falta render_type minecraft:cutout")
            for chave, t in m.get("textures", {}).items():
                rel = ref(t, f"modelo {nome}")
                if t.startswith(NS + ":") and not os.path.exists(os.path.join(raiz, "textures", rel + ".png")): erros.append(f"modelo {nome}: textura ausente {rel}")
        for nome in (cid + "_seeds", cid + "_harvest"):
            m = ler(os.path.join(raiz, "models", "item", nome + ".json"))
            if m is not None:
                for t in m.get("textures", {}).values(): ref(t, f"item {nome}")
    return erros

def main(argv=None):
    ap = argparse.ArgumentParser()
    ap.add_argument("--saida", required=True)
    ap.add_argument("--crops", default="wheat,rye,carrot,parsnip,radish,beetroot,potato,strawberry,blueberry,cranberry")
    a = ap.parse_args(argv)
    erros = validar(a.saida, [c for c in a.crops.split(",") if c])
    for e in erros: print("ERRO:", e)
    print("falhou" if erros else "ok")
    return 1 if erros else 0

if __name__ == "__main__":
    sys.exit(main())
