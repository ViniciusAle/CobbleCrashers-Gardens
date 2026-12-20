# -*- coding: utf-8 -*-
"""Icones PROVISORIOS da agua (16x16): gota fraca (agua baixa) e gota vermelha (seca). Arte final: parte 10.
Uso: python gerar_icones_agua.py --saida <raiz de recursos do ccclient>"""
import argparse, os
from PIL import Image

GOTA = [
    "......##......",
    "......##......",
    ".....####.....",
    ".....####.....",
    "....######....",
    "...########...",
    "..##########..",
    "..##########..",
    "..##########..",
    "...########...",
    "....######....",
]

def gota(cor, borda, brilho):
    im = Image.new("RGBA", (16, 16), (0, 0, 0, 0)); p = im.load()
    for y, linha in enumerate(GOTA):
        for x, c in enumerate(linha):
            if c == "#":
                p[x + 1, y + 2] = cor
    for y in range(16):
        for x in range(16):
            if p[x, y][3] == 0:
                continue
            viz = [(x+1,y),(x-1,y),(x,y+1),(x,y-1)]
            if any(not (0 <= a < 16 and 0 <= b < 16) or p[a, b][3] == 0 for a, b in viz): p[x, y] = borda
    p[5, 8] = brilho; p[5, 9] = brilho; p[6, 7] = brilho
    return im

def main():
    ap = argparse.ArgumentParser(); ap.add_argument("--saida", required=True); a = ap.parse_args()
    pasta = os.path.join(a.saida, "assets", "ccclient", "textures", "gui", "jardim")
    os.makedirs(pasta, exist_ok=True)
    gota((120, 170, 235, 150), (90, 130, 200, 170), (230, 245, 255, 190)).save(os.path.join(pasta, "agua_baixa.png"))
    gota((230, 60, 50, 255), (140, 20, 20, 255), (255, 190, 170, 255)).save(os.path.join(pasta, "agua_seca.png"))
    print("ok")

if __name__ == "__main__":
    main()
