# -*- coding: utf-8 -*-
"""Crashers Garden - plantações v2 (3D, pintura com mais tons).
10 plantações x 3 estágios. Cada plantação usa UM atlas 32x32 (texturas/block/<id>.png) e 3 modelos
(models/block/<id>_stage0..2.json) feitos de cubos 3D (raízes, frutas, caules) e planos inclinados (folhas).
Uso: python gerar_plantacoes.py --saida <raiz de recursos do ccclient> [--crops wheat,rye]
"""
import json, math, random, os, colorsys, zlib
from PIL import Image

NS = "ccclient"
# Caminhos definidos por configurar(); nada e apagado: o gerador so sobrescreve os arquivos que ele mesmo gera.
OUT = TEX = MOD = BST = ITM = None

def configurar(saida):
    """`saida` e a raiz de recursos do ccclient (a pasta que contem `assets/`)."""
    global OUT, TEX, MOD, BST, ITM
    OUT = os.path.join(saida, "assets", NS)
    TEX = os.path.join(OUT, "textures", "block")
    MOD = os.path.join(OUT, "models", "block")
    BST = os.path.join(OUT, "blockstates")
    ITM = os.path.join(OUT, "models", "item")
    for d in (TEX, MOD, BST, ITM):
        os.makedirs(d, exist_ok=True)

SZ = 32  # tamanho do atlas; 1 unidade de uv = 2 px  (1 px de textura = 1 unidade de modelo)

# ------------------------------------------------------------------ cores
def hx(s):
    s = s.lstrip('#'); return (int(s[0:2],16), int(s[2:4],16), int(s[4:6],16), 255)

def ramp(base, n=5, vs=(0.58, 0.78, 1.0, 1.14, 1.28), hue_dark=0.70, hue_light=0.13, k=0.10):
    """n tons escuro->claro a partir de uma cor média; sombra puxa para azul/roxo, luz para amarelo (como a pintura do MC novo)."""
    r, g, b = [c/255 for c in hx(base)[:3]]
    h, s, v = colorsys.rgb_to_hsv(r, g, b)
    out = []
    for i in range(n):
        t = (i - (n-1)/2) / ((n-1)/2)
        tgt = hue_dark if t < 0 else hue_light
        d = (tgt - h + 0.5) % 1 - 0.5
        hh = (h + d * k * abs(t)) % 1
        ss = min(1, s * (1.08 if t < 0 else 1 - 0.22*t))
        vv = min(1, v * vs[i])
        rr, gg, bb = colorsys.hsv_to_rgb(hh, ss, vv)
        out.append((int(rr*255), int(gg*255), int(bb*255), 255))
    return out

def rnd(x, y, seed=0):
    n = (int(x) * 73856093) ^ (int(y) * 19349663) ^ (seed * 83492791 + 1013)
    n = (n ^ (n >> 13)) * 1274126177 & 0xffffffff
    return ((n ^ (n >> 16)) & 0xffff) / 65535.0

class Atlas:
    def __init__(self, seed):
        self.im = Image.new("RGBA", (SZ, SZ), (0,0,0,0)); self.p = self.im.load(); self.seed = seed; self.clip = (0,0,SZ,SZ)
    def put(self, x, y, c):
        x, y = int(x), int(y); x0,y0,x1,y1 = self.clip
        if x0 <= x < x1 and y0 <= y < y1: self.p[x,y] = c
    def n(self, x, y): return rnd(x, y, self.seed)
    def vn(self, x, y, sc=3.0):
        """ruído de valor suave: manchas de ~sc pixels (agrupamentos, como nas texturas vanilla)"""
        fx, fy = x/sc, y/sc; ix, iy = math.floor(fx), math.floor(fy); tx, ty = fx-ix, fy-iy
        tx, ty = tx*tx*(3-2*tx), ty*ty*(3-2*ty)
        a, b = rnd(ix, iy, self.seed+3), rnd(ix+1, iy, self.seed+3)
        c, d = rnd(ix, iy+1, self.seed+3), rnd(ix+1, iy+1, self.seed+3)
        return (a*(1-tx)+b*tx)*(1-ty) + (c*(1-tx)+d*tx)*ty

BAYER = ((0, 2), (3, 1))
def bay(x, y): return (BAYER[int(y) % 2][int(x) % 2] + 0.5) / 4 - 0.5

def pick(rp, idx):
    """idx na escala 0..4 (centro 2); funciona com paletas de 5 ou 6 tons."""
    n = len(rp); j = (idx - 2) * (n-1) / 4 + (n-1) / 2
    return rp[max(0, min(n-1, int(round(j))))]

def pal(hexes):
    return [hx(h) for h in hexes]

def leaf(A, x, y, L, W, ang, rp, serr=0.0, rib=True, ribend=0.9, ribc=None, veins=True, pointed=0.75, light=(-0.55,-0.83), bias=0.0):
    """folha com nervura central e veias, base em (x,y), apontando para `ang` (graus, 0 = direita, -90 = cima)."""
    a = math.radians(ang); ca, sa = math.cos(a), math.sin(a)
    R = int(L + W) + 2
    lit = (-sa)*light[0] + ca*light[1]
    for py in range(int(y)-R, int(y)+R+1):
        for px in range(int(x)-R, int(x)+R+1):
            dx, dy = px+0.5-x, py+0.5-y
            al = (dx*ca + dy*sa) / L
            ac = (-dx*sa + dy*ca) / (W/2)
            if al < 0 or al > 1: continue
            hw = math.sin(math.pi * al**pointed) ** 0.85
            if serr: hw *= 1 + serr*(A.n(px,py)-0.5)*2
            if abs(ac) > hw: continue
            idx = 2.0 + bias + ac*lit*0.85 + (al-0.5)*0.9 + (A.vn(px, py, 2.4)-0.5)*1.5
            if abs(ac) > 0.84*hw and ac*lit < 0: idx -= 0.9
            col = None
            if veins and al > 0.2:
                vv = (al*L*0.5 - abs(ac)*W/2*0.5) % 2.5
                if vv < 0.6 and L > 8 and ac*lit > -0.1: idx += 0.7
            if rib and abs(ac)*W/2 < 0.62 and 0.02 < al < ribend:
                col = (ribc if ribc else rp)[-2]
            A.put(px, py, col if col else pick(rp, idx))

def frond(A, x, y, L, W, ang, rp, lf=0.7, step=2, droop=0.5):
    """folha pinada (cenoura/chirívia): eixo + folíolos em pares."""
    a = math.radians(ang); ca, sa = math.cos(a), math.sin(a)
    for k in range(int(L)):
        px, py = x + ca*k, y + sa*k
        A.put(px, py, pick(rp, 1.5 + A.n(px,py)))
        if k >= 2 and k % step == 0:
            t = k / L
            size = (W/2) * (0.32 + 0.7*math.sin(math.pi*min(1, t*0.95 + 0.05))) * lf
            for side in (-1, 1):
                leaf(A, px, py, max(2.4, size*1.35), max(1.5, size*0.62), ang + side*(58 - 22*t), rp, serr=0.12, rib=True, veins=False, pointed=0.8)
    leaf(A, x + ca*(L-3), y + sa*(L-3), 3.4, 2.4, ang, rp, rib=False, veins=False)

def tile(A, rect, rp, ridges=0, speck=0.0, gloss=False, seeds=None, lattice=0, rings=False, seedp=0.0):
    """textura de cubo no estilo vanilla: gradiente diagonal (luz cima-esquerda) + manchas suaves + aresta clara em cima / escura embaixo."""
    x0, y0, w, h = rect
    for j in range(h):
        for i in range(w):
            u, v = (i+.5)/w, (j+.5)/h
            g = (0.5-v)*1.0 + (0.5-u)*0.7
            idx = 2 + g*1.5 + (A.vn(x0+i, y0+j, 3.0)-0.5)*1.9
            if j == 0: idx += 0.8
            if j == h-1: idx -= 0.6
            if i == w-1: idx -= 0.5
            if ridges and (j % ridges == ridges-1) and (i % 4 != 3): idx -= 1.0
            if speck and A.n(x0+i*3, y0+j*7) < speck: idx = 0
            A.p[x0+i, y0+j] = pick(rp, idx)
    if lattice:
        for j in range(1, h-1, 2):
            for i in range(w):
                if (i + (j//2)*2) % lattice == 1:
                    A.p[x0+i, y0+j] = seeds
                    if j+1 < h: A.p[x0+i, y0+j+1] = rp[0]
    if gloss and w >= 4 and h >= 4:
        A.p[x0+1, y0+1] = rp[-1]; A.p[x0+2, y0+1] = rp[-2]; A.p[x0+1, y0+2] = rp[-2]

# ------------------------------------------------------------------ geometria
def uv(rect):
    x, y, w, h = rect
    return [x/2, y/2, (x+w)/2, (y+h)/2]

def R(x, y, w, h): return (x, y, w, h)

class Model:
    def __init__(self, cid, stage, name=None):
        self.cid, self.stage, self.els, self.full, self.fname = cid, stage, [], False, name
    def cube(self, x, y, z, w, h, d, faces, rot=None, name="Cubo"):
        """faces: dict lado->(rect px) ou 'all'->rect. rect = (x,y,w,h) em px do atlas (usa só o canto da textura)."""
        f = {}
        for side in ("north","south","east","west","up","down"):
            r = faces.get(side) or faces.get('side' if side in ("north","south","east","west") else 'top') or faces.get('all')
            if side == "down": r = faces.get('down') or faces.get('top') or faces.get('all')
            if r is None: continue
            rx, ry, rw, rh = r
            if side in ("north","south"):   sw, sh = w, h
            elif side in ("east","west"):   sw, sh = d, h
            else:                           sw, sh = w, d
            f[side] = {"uv": uv((rx, ry, rw, rh) if self.full else (rx, ry, min(rw, max(1, round(sw))), min(rh, max(1, round(sh))))), "texture": "#0"}
        e = {"name": name, "from": [x,y,z], "to": [x+w,y+h,z+d], "shade": False, "faces": f}
        if rot: e["rotation"] = rot
        self.els.append(e)
    def vplane(self, x, z, w, y0, h, rect, d='N', tilt=0, name="Folha"):
        """plano vertical (folha) apoiado em (x,z); inclinado `tilt` graus para a direção d (N,S,E,W)."""
        if d in "NS":
            e = {"name": name, "from": [x-w/2, y0, z], "to": [x+w/2, y0+h, z], "shade": False,
                 "faces": {"north": {"uv": uv(rect), "texture": "#0"}, "south": {"uv": uv(rect), "texture": "#0"}}}
            if tilt: e["rotation"] = {"angle": (-tilt if d == 'N' else tilt), "axis": "x", "origin": [x, y0, z]}
        else:
            e = {"name": name, "from": [x, y0, z-w/2], "to": [x, y0+h, z+w/2], "shade": False,
                 "faces": {"east": {"uv": uv(rect), "texture": "#0"}, "west": {"uv": uv(rect), "texture": "#0"}}}
            if tilt: e["rotation"] = {"angle": (tilt if d == 'W' else -tilt), "axis": "z", "origin": [x, y0, z]}
        self.els.append(e)
    def yplane(self, x, z, w, y0, h, rect, yaw=45, name="FolhaDiag"):
        """plano vertical girado no eixo Y (22.5/45)."""
        e = {"name": name, "from": [x-w/2, y0, z], "to": [x+w/2, y0+h, z], "shade": False,
             "faces": {"north": {"uv": uv(rect), "texture": "#0"}, "south": {"uv": uv(rect), "texture": "#0"}},
             "rotation": {"angle": yaw, "axis": "y", "origin": [x, y0, z]}}
        self.els.append(e)
    def hplane(self, x, z, w, dd, y, rect, yaw=0, name="Tapete"):
        """plano horizontal (tapete de folhas / cálice)."""
        e = {"name": name, "from": [x-w/2, y, z-dd/2], "to": [x+w/2, y, z+dd/2], "shade": False,
             "faces": {"up": {"uv": uv(rect), "texture": "#0"}, "down": {"uv": uv(rect), "texture": "#0"}}}
        if yaw: e["rotation"] = {"angle": yaw, "axis": "y", "origin": [x, y, z]}
        self.els.append(e)
    def save(self):
        m = {"credit": "Crashers Garden - gerado por gerar_plantacoes.py", "render_type": "minecraft:cutout", "ambientocclusion": False,
             "texture_size": [SZ, SZ],
             "textures": {"0": f"{NS}:block/{self.cid}", "particle": f"{NS}:block/{self.cid}"},
             "elements": self.els}
        fn = self.fname or f"{self.cid}_stage{self.stage}"
        with open(os.path.join(MOD, fn + ".json"), "w", encoding="utf-8") as f:
            json.dump(m, f, indent=1)

DIRS = "NESW"
GY = -1   # topo da terra arada

def fan(M, rng, x, z, sprites, n, y0=GY+1.5, tilts=(22.5, 45), yaws=1):
    """leque de folhas em volta de (x,z): n planos inclinados para N/E/S/W + `yaws` planos diagonais."""
    for i in range(n):
        d = DIRS[(i + rng.randint(0,3)) % 4] if i >= 4 else DIRS[i % 4]
        rect, w, h = sprites[i % len(sprites)]
        off = rng.uniform(-0.4, 0.4)
        M.vplane(x + (off if d in "NS" else 0), z + (off if d in "EW" else 0), w, y0 + rng.uniform(-0.3, 0.3), h, rect, d, rng.choice(tilts))
    for i in range(yaws):
        rect, w, h = sprites[0]
        M.yplane(x, z, w, y0, h, rect, rng.choice([-45, 45, 22.5, -22.5]))

def blockstate(cid):
    """`age` escolhe o estagio; no estagio maduro (2) `gigante` e `visual` escolhem a variante. Agua nao muda o modelo.
    Chaves completas no estagio 2 (uma so casa cada estado)."""
    v = {"age=0": {"model": f"{NS}:block/{cid}_stage0"}, "age=1": {"model": f"{NS}:block/{cid}_stage1"}}
    for gig in ("false", "true"):
        for vis in ("normal", "dourado", "estranho"):
            base = f"{cid}_giant" if gig == "true" else f"{cid}_stage2"
            nome = base + {"dourado": "_gold", "estranho": "_strange"}.get(vis, "")
            v[f"age=2,gigante={gig},visual={vis}"] = {"model": f"{NS}:block/{nome}"}
    with open(os.path.join(BST, f"{cid}.json"), "w", encoding="utf-8") as f: json.dump({"variants": v}, f, indent=2)

def dourar(im):
    """Mesma imagem com a luminancia mapeada numa rampa dourada (sombras e detalhes continuam)."""
    out = im.copy(); px = out.load()
    for y in range(out.height):
        for x in range(out.width):
            r, g, b, a = px[x, y]
            if a == 0: continue
            l = (0.299*r + 0.587*g + 0.114*b) / 255.0
            l = min(1.0, l ** 0.8 * 1.15)
            lo, hi = (92, 58, 4), (255, 226, 92)
            px[x, y] = tuple(int(lo[i] + (hi[i]-lo[i]) * l) for i in range(3)) + (a,)
    return out

COR_ESTRANHA = (150, 70, 200)   # a cor global do Estranho (a mesma para todas as plantas); parametro --cor-estranha

def estranhar(im, cor=None):
    """Mesma imagem com a luminancia mapeada numa rampa da cor global (escuro, a cor, claro)."""
    cor = cor or COR_ESTRANHA
    out = im.copy(); px = out.load()
    lo = tuple(int(c * 0.25) for c in cor); hi = tuple(min(255, int(c + (255 - c) * 0.65)) for c in cor)
    for y in range(out.height):
        for x in range(out.width):
            r, g, b, a = px[x, y]
            if a == 0: continue
            l = min(1.0, ((0.299*r + 0.587*g + 0.114*b) / 255.0) ** 0.85 * 1.1)
            if l < 0.5: c = tuple(int(lo[i] + (cor[i]-lo[i]) * (l / 0.5)) for i in range(3))
            else: c = tuple(int(cor[i] + (hi[i]-cor[i]) * ((l - 0.5) / 0.5)) for i in range(3))
            px[x, y] = c + (a,)
    return out

def variantes_douradas(cid, atlas_im):
    """Dourado e Estranho: a mesma textura recolorida e os modelos maduros (normal e gigante) apontando para ela."""
    for sufixo, tingir in (("gold", dourar), ("strange", estranhar)):
        tingir(atlas_im).save(os.path.join(TEX, f"{cid}_{sufixo}.png"))
        for nome in (f"{cid}_stage2", f"{cid}_giant"):
            with open(os.path.join(MOD, nome + ".json"), encoding="utf-8") as f: txt = f.read()
            with open(os.path.join(MOD, f"{nome}_{sufixo}.json"), "w", encoding="utf-8") as f: f.write(txt.replace(f"{NS}:block/{cid}\"", f"{NS}:block/{cid}_{sufixo}\""))

# Texturas provisorias dos itens (vanilla) ate o dono fornecer a arte; so o trigo por enquanto.
ITEM_TEX = {
    "wheat": ("minecraft:item/wheat_seeds", "minecraft:item/wheat"),
    "rye": ("minecraft:item/wheat_seeds", "minecraft:item/wheat"),
    "carrot": ("minecraft:item/wheat_seeds", "minecraft:item/carrot"),
    "parsnip": ("minecraft:item/wheat_seeds", "minecraft:item/golden_carrot"),
    "radish": ("minecraft:item/beetroot_seeds", "minecraft:item/beetroot"),
    "beetroot": ("minecraft:item/beetroot_seeds", "minecraft:item/beetroot"),
    "potato": ("minecraft:item/wheat_seeds", "minecraft:item/potato"),
    "strawberry": ("minecraft:item/melon_seeds", "minecraft:item/sweet_berries"),
    "blueberry": ("minecraft:item/pumpkin_seeds", "minecraft:item/sweet_berries"),
    "cranberry": ("minecraft:item/melon_seeds", "minecraft:item/glow_berries"),
}

def item_models(cid):
    sem, col = ITEM_TEX[cid]
    for nome, tex in ((cid + "_seeds", sem), (cid + "_harvest", col)):
        with open(os.path.join(ITM, nome + ".json"), "w", encoding="utf-8") as f:
            json.dump({"parent": "minecraft:item/generated", "textures": {"layer0": tex}}, f, indent=2)

# ================================================================== RAÍZES
# cada configuração: sprites A (folha grande), B (média), C (pequena) + tiles do cubo (lado, topo/coroa)
SPR = {"A": R(0,0,9,14), "B": R(9,0,8,9), "C": R(17,0,6,6)}
TL = {"side": R(0,16,8,8), "top": R(8,16,8,8), "crown": R(16,16,8,8), "crownside": R(24,16,8,8), "tip": R(0,24,8,8)}

def paint_root(cid, A):
    r = ROOTS[cid]
    for k, (rect, L, W, ox) in {"A": (SPR["A"], 13, 8.5, 4.5), "B": (SPR["B"], 8, 6, 13), "C": (SPR["C"], 5, 4.2, 20)}.items():
        A.clip = (rect[0], rect[1], rect[0]+rect[2], rect[1]+rect[3])
        by = rect[1] + rect[3] - 0.3
        r['leaf'](A, ox, by, L, W, r)
    A.clip = (0,0,SZ,SZ)
    tile(A, TL["side"], r['root'], ridges=r.get('ridges', 0), speck=r.get('speck', 0), gloss=r.get('gloss', False))
    tile(A, TL["top"], r['root'])
    tile(A, TL["crown"], r['crown'])
    tile(A, TL["crownside"], r['crown'], ridges=0)
    tile(A, TL["tip"], r['root'])
    if r.get('flower'):
        A.clip = (24, 0, 32, 8)
        for k in range(5):
            ang = -90 + k*72
            leaf(A, 28 + math.cos(math.radians(ang))*0.3, 4 + math.sin(math.radians(ang))*0.3, 3.4, 2.8, ang, r['flower'], rib=False, veins=False, pointed=0.9)
        for dx in (-1, 0):
            for dy in (-1, 0): A.put(28+dx, 4+dy, hx('#f2c53a') if (dx+dy) % 2 else hx('#e0a820'))
        A.clip = (0,0,SZ,SZ)

def lf_carrot(A, x, y, L, W, r):  frond(A, x, y, L, W*1.1, -90, r['leaf_rp'], lf=0.8, step=3)
def lf_parsnip(A, x, y, L, W, r): frond(A, x, y, L, W*1.3, -90, r['leaf_rp'], lf=1.0, step=3)
def lf_radish(A, x, y, L, W, r):
    leaf(A, x, y, L*0.95, W*0.95, -90, r['leaf_rp'], serr=0.28, ribc=r['rib_rp'], ribend=0.45, pointed=0.6)
    if L > 9:
        leaf(A, x, y-3, L*0.45, W*0.5, -145, r['leaf_rp'], serr=0.25, rib=False, pointed=0.7)
        leaf(A, x, y-4, L*0.4, W*0.45, -35, r['leaf_rp'], serr=0.25, rib=False, pointed=0.7)
    for j in range(2 if L > 7 else 1): A.put(x, y - 0.5 - j, r['rib_rp'][3])
def lf_beet(A, x, y, L, W, r):
    leaf(A, x, y-2.2, L*0.85, W*0.85, -90, r['leaf_rp'], serr=0.1, ribc=r['rib_rp'], ribend=0.5, pointed=0.55)
    for j in range(3 if L > 7 else 2): A.put(x, y - j + 0.3, r['rib_rp'][3 if j else 2]);
def lf_potato(A, x, y, L, W, r):
    rp = r['leaf_rp']
    for k, kk in enumerate((3, 6, 9)):
        if kk > L - 3: continue
        for side in (-1, 1):
            leaf(A, x, y-kk, L*0.34, W*0.42, -90 + side*62, rp, serr=0.14, pointed=0.8)
    for j in range(int(L*0.6)): A.put(x, y - j, pick(rp, 1.3 + A.n(x,j)))
    leaf(A, x, y - L*0.42, L*0.6, W*0.62, -90, rp, serr=0.14, pointed=0.75)

GREEN = pal(['#204626','#266325','#2b702a','#4a8f28','#55ab2d','#7cc84a'])
GREEN2 = pal(['#2a5a22','#357a2c','#4c9a3a','#62b246','#80cc5a','#a6e07a'])
ROOTS = {
 'carrot':   dict(leaf=lf_carrot, leaf_rp=GREEN, root=pal(['#7e3d0e','#ab6112','#c46f14','#e38a1d','#f8bc72']), crown=pal(['#5e2a08','#8a470e','#a85a12','#c46f14','#e38a1d']), ridges=3),
 'parsnip':  dict(leaf=lf_parsnip, leaf_rp=GREEN2, root=pal(['#8a7545','#b39e68','#d8c48f','#efe0b5','#fbf3d8']), crown=pal(['#6a5530','#8a7545','#a89260','#c8b484','#e2d2a4']), ridges=4),
 'radish':   dict(leaf=lf_radish, leaf_rp=GREEN, rib_rp=pal(['#7a1f33','#a52a45','#c0304c','#d84860','#f08096']), root=pal(['#6a1428','#9a2240','#c23052','#e0506c','#f8a0b4']), crown=pal(['#4a0e1c','#701a30','#9a2240','#c23052','#e0506c']), gloss=True),
 'beetroot': dict(leaf=lf_beet, leaf_rp=GREEN, rib_rp=pal(['#5a1030','#7e1a3a','#9b2248','#bf2e5c','#d85a82']), root=pal(['#4a0e2a','#701a3a','#982250','#bc3068','#d85a8a']), crown=pal(['#3a0a1a','#5a1428','#7a1a30','#9b221a','#bf2529']), gloss=True),
 'potato':   dict(leaf=lf_potato, leaf_rp=GREEN, root=pal(['#6a532c','#856b3a','#aa8d4a','#c8a24b','#e0c070']), crown=pal(['#4a3a1c','#6a532c','#856b3a','#907540','#aa8d4a']), speck=0.06, flower=pal(['#9a8fb8','#c9c0e0','#efe8f6','#ffffff','#ffffff'])),
}
for _c in ROOTS.values():
    _r = _c['root']; _c['crown'] = [_r[0], _r[1], _r[2], _r[2], _r[3]]
SPOTS = [(4.5, 4.5), (11.5, 5.5), (6.5, 11.5), (12, 12)]

def root_model(cid, stage, rng):
    M = Model(cid, stage)
    A_, B_, C_ = SPR["A"], SPR["B"], SPR["C"]
    sA = (A_, A_[2], A_[3]); sB = (B_, B_[2], B_[3]); sC = (C_, C_[2], C_[3])
    n = [3, 4, 4][stage]
    for (x, z) in SPOTS[:n]:
        x += rng.uniform(-0.6, 0.6); z += rng.uniform(-0.6, 0.6)
        if cid in ('radish', 'beetroot', 'potato', 'parsnip', 'carrot'):
            if stage == 2:
                sz = {'carrot': (4, 3.5, 4), 'parsnip': (3.5, 4, 3.5), 'radish': (4, 3.5, 4), 'beetroot': (5, 4, 5), 'potato': (5, 3.5, 4.5)}[cid]
                w, hh, d = sz
                rot = {"angle": rng.choice([22.5, -22.5, 45]), "axis": "y", "origin": [x, GY, z]}
                M.full = True
                M.cube(x-w/2, GY, z-d/2, w, hh, d, {"side": TL["side"], "top": TL["top"]}, rot)
                M.cube(x-w/2+0.5, GY+hh, z-d/2+0.5, w-1, 1, d-1, {"side": TL["crownside"], "top": TL["crown"]}, rot, "Coroa")
                M.full = False
                if cid == 'potato':   # tubérculo vizinho menor
                    M.cube(x+2.5, GY, z-1, 2.5, 2, 2.5, {"side": TL["side"], "top": TL["top"]}, {"angle": -22.5, "axis": "y", "origin": [x+3.5, GY, z]}, "Batata2")
            elif stage == 1:
                M.cube(x-1.5, GY, z-1.5, 3, 1.2, 3, {"side": TL["crownside"], "top": TL["crown"]}, {"angle": 22.5, "axis": "y", "origin": [x, GY, z]}, "Coroa")
        top0 = GY + {0: 0.6, 1: 1.6, 2: 3.3}[stage] if stage else GY + 0.4
        if stage == 0:
            fan(M, rng, x, z, [sC], 3, y0=GY+0.4, tilts=(22.5, 45), yaws=0)
        elif stage == 1:
            fan(M, rng, x, z, [sB, sC], 3, y0=GY+1.2, tilts=(22.5, 45), yaws=1)
        else:
            fan(M, rng, x, z, [sA, sB], 4, y0=GY+3.2, tilts=(22.5, 22.5, 45), yaws=1)
    if cid == 'potato' and stage == 2:   # flores brancas
        for (x, z) in ((3.5, 8.5), (9, 3.2), (13, 9)):
            M.vplane(x, z, 4, 8.5, 4, R(24,0,8,8), rng.choice("NESW"), rng.choice([0, 22.5]), "Flor")
    M.save()

# ================================================================== GRÃOS
def stalk(A, x, ybase, h, rp, lean=0):
    """caule de 1 px: escuro na base -> claro no alto, com pequena curva."""
    for k in range(h):
        t = k / max(1, h-1)
        xx = x + (lean if k > h*0.55 else 0)
        A.put(xx, ybase - k, pick(rp, 0.7 + 2.5*t + (A.vn(xx, k, 2.0)-0.5)*0.8))

def paint_grain(cid, A):
    rye = cid == 'rye'
    if not rye:
        g = pal(['#1b4a22','#266325','#2f7a2c','#4a9a2c','#66b838','#8cd050'])
        young = pal(['#2f7a2c','#4a9a2c','#66b838','#8cd050','#b4e068'])
        ripe = pal(['#8a6a1c','#b08a28','#d4a93a','#ecc552','#fbe27c'])
        ripe_s = pal(['#5b5a12','#76731f','#948a2c','#b4a43c','#d4be58'])
    else:
        g = pal(['#16403a','#1e5a50','#2a7a6a','#3a9a84','#58b89c','#80d4b8'])
        young = pal(['#2a7a6a','#3a9a84','#58b89c','#80d4b8','#acecd2'])
        ripe = pal(['#5a6a2e','#7a8a3a','#9aa84a','#bcc060','#d8d47e'])
        ripe_s = pal(['#2e5a3c','#43704a','#5e8a54','#7ea462','#a0bc78'])
    # 0: broto (0,0,8,8): tufo de lâminas
    A.clip = (0,0,8,8)
    for bx, ang, L in ((1.0, -110, 6), (2.6, -96, 7), (4.0, -88, 7.5), (5.4, -80, 6.5), (6.8, -68, 5.5), (3.4, -102, 5)):
        leaf(A, bx, 7.8, L, 2.0, ang, g, rib=False, veins=False, pointed=0.95, bias=0.2)
    # 1: crescendo (8,0,8,22): 2 caules verdes altos com lâminas e espiga nova
    A.clip = (8,0,16,22)
    for sx, h, lean in ((10.0, 19, 1), (14.0, 20, -1)):
        stalk(A, sx, 21.6, h, g, lean)
        leaf(A, sx, 21.2, 7, 2.4, -135, g, rib=False, veins=False, pointed=0.9)
        leaf(A, sx, 17.0, 6.5, 2.4, -45, young, rib=False, veins=False, pointed=0.9)
        leaf(A, sx, 12.6, 6, 2.4, -138, g, rib=False, veins=False, pointed=0.9)
        leaf(A, sx, 9.0, 5, 2.2, -42, young, rib=False, veins=False, pointed=0.9)
        top = 21.6 - h
        for k in range(4): A.put(sx + lean, top + 1 + k, pick(young, 1.8 + k*0.5))
        A.put(sx + lean + (1 if lean >= 0 else -1), top + 2, young[3]); A.put(sx + lean - (1 if lean >= 0 else -1), top + 3, young[2])
    # 2: maduro (16,0,8,31): 2 caules dourados bem altos, espiga em zigue-zague
    A.clip = (16,0,24,31)
    for sx, etop, lean in ((18.0, 1, 1), (22.0, 3, -1)):
        stalk(A, sx, 30.6, 30 - etop, ripe_s, lean)
        leaf(A, sx, 30.4, 8, 2.2, -138, ripe_s, rib=False, veins=False, pointed=0.9)
        leaf(A, sx, 25.4, 6.5, 2.2, -42, ripe_s, rib=False, veins=False, pointed=0.9)
        leaf(A, sx, 20.0, 6, 2.2, -140, ripe_s, rib=False, veins=False, pointed=0.9)
        leaf(A, sx, 15.0, 5, 2.0, -40, ripe_s, rib=False, veins=False, pointed=0.9)
        ear(A, sx, etop + 8, ripe, rye, h=7)
    A.clip = (0,0,SZ,SZ)

def ear(A, x, ytop_base, ripe, rye, h=8):
    """espiga estilo vanilla: grãos em zigue-zague (esq/dir alternados), 2 tons; centeio com aristas longas."""
    top = ytop_base - (h-1)*1.0
    for k in range(h):
        y = ytop_base - k
        A.put(x, y, ripe[2])
        side = -1 if k % 2 == 0 else 1
        A.put(x + side, y, ripe[3] if side < 0 else ripe[2])
        if k % 3 == 0: A.put(x - side, y, ripe[1])
    A.put(x, top-1, ripe[3]); A.put(x, top-2, ripe[4])
    if rye:
        for s_ in (-1, 0, 1):
            for j in range(1, 6):
                A.put(x + s_*0.45*j, top - 1 - j*0.9, ripe[4] if j % 2 else ripe[3])
    else:
        for s_ in (-1, 1): A.put(x + s_, top-1, ripe[3])

def grain_model(cid, stage, rng):
    M = Model(cid, stage)
    s0, s1, s2, e = R(0,0,8,8), R(8,0,8,22), R(16,0,8,31), R(24,0,6,10)
    spr = {0: (s0, 8, 8), 1: (s1, 8, 22), 2: (s2, 8, 31)}[stage]
    n = [6, 7, 9][stage]
    tall = 1.0 if cid == 'wheat' else 1.0
    pts = []
    tries = 0
    while len(pts) < n and tries < 400:
        tries += 1
        x, z = rng.uniform(2.3, 13.7), rng.uniform(2.3, 13.7)
        if all((x-a)**2 + (z-b)**2 > 3.2 for a, b in pts): pts.append((x, z))
    for i, (x, z) in enumerate(pts):
        kind = i % 3
        rect, w, h = spr
        if kind == 2:   M.yplane(x, z, w, GY+0.6, h, rect, rng.choice([45, -45]))
        else:
            d = rng.choice("NS") if kind == 0 else rng.choice("EW")
            M.vplane(x, z, w, GY+0.6, h, rect, d, rng.choice([0, 22.5, 22.5] if stage == 0 else [0]))
    M.save()

# ================================================================== ARBUSTOS
def paint_strawberry(A):
    lp = GREEN; lp2 = GREEN2
    petal = pal(['#b8b4a4','#d8d4c4','#efece0','#fbf9f0','#ffffff'])
    def tri(cx, cy, s, rp):
        leaf(A, cx, cy, 5*s, 4.4*s, -90, rp, serr=0.3, pointed=0.65)
        leaf(A, cx, cy, 4.7*s, 4.0*s, -160, rp, serr=0.3, pointed=0.65)
        leaf(A, cx, cy, 4.7*s, 4.0*s, -20, rp, serr=0.3, pointed=0.65)
    A.clip = (0,0,11,10); tri(5.5, 9.6, 1.0, lp)
    A.clip = (11,0,18,7); tri(14.5, 6.6, 0.7, lp2)
    A.clip = (18,0,24,6)   # flor
    for k in range(5):
        a = -90 + k*72
        leaf(A, 21 + math.cos(math.radians(a))*0.4, 3 + math.sin(math.radians(a))*0.4, 2.8, 2.4, a, petal, rib=False, veins=False, pointed=0.9)
    for dx in (0, 1):
        for dy in (0, 1): A.put(20+dx, 2+dy, hx('#f1c232') if (dx+dy) else hx('#d9a01c'))
    A.clip = (24,0,32,8)   # cálice
    for k in range(6):
        a = k*60
        leaf(A, 28 + math.cos(math.radians(a))*0.3, 4 + math.sin(math.radians(a))*0.3, 3.6, 2.0, a, lp, rib=False, veins=False, pointed=0.9)
    A.clip = (0,0,SZ,SZ)
    red = pal(['#6a0c1e','#a8182c','#d42a3c','#ee4858','#ff8a92'])
    tile(A, R(0,16,4,4), red, seeds=hx('#f4d86e'), lattice=4)
    tile(A, R(8,16,4,4), red)
    tile(A, R(16,16,8,8), pal(['#8a9a5a','#a8bb74','#c4d890','#d8e8a8','#ecf6c4']), gloss=False)
    tile(A, R(0,24,8,8), red, seeds=hx('#f4d86e'), lattice=4, gloss=True)     # gigante: lado
    tile(A, R(8,24,8,8), red)                 # gigante: topo/base

def strawberry_model(stage, rng):
    cid = 'strawberry'; M = Model(cid, stage)
    big, small, flower, cap = R(0,0,11,10), R(11,0,7,7), R(18,0,6,6), R(24,0,8,8)
    ring = [(8,8),(5,6),(11,6),(5,10),(11,10),(8,4.5),(8,11.5),(3.8,8),(12.2,8)]
    nleaf = [4, 7, 9][stage]
    for i in range(nleaf):
        cx, cz = ring[i]
        cx += rng.uniform(-0.6, 0.6); cz += rng.uniform(-0.6, 0.6)
        dx, dz = cx-8, cz-8
        d = ('E' if dx > 0 else 'W') if abs(dx) > abs(dz) else ('S' if dz > 0 else 'N')
        if i == 0: d = rng.choice("NESW")
        if stage == 0: M.vplane(cx, cz, 7, GY+0.6, 7, small, d, rng.choice([22.5, 45]))
        else:          M.vplane(cx, cz, 11, GY+2.5+rng.uniform(0, 1.5), 10, big, d, rng.choice([45, 45, 22.5]))
    if stage >= 1: M.yplane(8, 8, 11, GY+1.5, 10, big, 45)
    if stage == 1:
        for (x, z) in ((3.5, 4.5), (12.5, 5), (4, 12.5), (11.5, 12)):
            M.vplane(x, z, 6, GY+3, 6, flower, rng.choice("NESW"), 0, "Flor")
        M.cube(2.5, GY, 8, 1.5, 1.5, 1.5, {"all": R(16,16,8,8)}, None, "FrutoVerde")
        M.cube(13, GY, 3, 1.5, 1.5, 1.5, {"all": R(16,16,8,8)}, None, "FrutoVerde")
    if stage == 2:
        spots = [(2.5, 3.5), (13.2, 4.5), (3, 12.5), (12.8, 12.8), (8, 2.2), (8.5, 13.8)]
        for (x, z) in spots:
            x += rng.uniform(-0.5, 0.5); z += rng.uniform(-0.5, 0.5)
            rot = {"angle": rng.choice([22.5, -22.5, 45]), "axis": "y", "origin": [x, GY, z]}
            M.full = True
            M.cube(x-2, GY, z-2, 4, 3, 4, {"side": R(0,24,8,8), "top": R(8,24,8,8)}, rot, "Morango")
            M.cube(x-1, GY-0.01, z-1, 2, 0.7, 2, {"all": R(0,24,8,8)}, rot, "PontaMorango")
            M.full = False
            M.hplane(x, z, 5, 5, GY+3.05, cap, rng.choice([0, 45, 22.5]), "Calice")
    M.save()

def paint_blueberry(A):
    lp = pal(['#1c3f2a','#22573a','#2f7448','#418f58','#5aab6c','#7cc88a']); lp2 = pal(['#22573a','#2f7448','#418f58','#5aab6c','#7cc88a','#a4e0ae'])
    A.clip = (0,0,7,8)
    leaf(A, 3.5, 7.7, 7.5, 5.0, -90, lp, serr=0.05, pointed=0.7)
    A.clip = (7,0,13,7)
    leaf(A, 10, 6.7, 6.5, 4.4, -90, lp2, serr=0.05, pointed=0.7)
    A.clip = (13,0,18,6)   # flor sino
    bell = pal(['#b898a4','#d8bcc6','#efdde4','#fbeff3','#ffffff'])
    for j in range(4):
        w = 3 - (j > 2)
        for i in range(w + (1 if j else 0) if False else 3 - (1 if j == 0 else 0)):
            A.put(14 + i + (1 if j == 0 else 0), 1 + j, pick(bell, 2.4 + (A.n(14+i, j)-0.5) - j*0.2))
    A.put(15, 5, hx('#d9b0b8'))
    A.clip = (0,0,SZ,SZ)
    tile(A, R(0,16,8,8), pal(['#3e2a16','#5a3c20','#744e2a','#8c6034','#a8794a']), ridges=0, speck=0.06)       # tronco
    blue = pal(['#1f2a78','#2f3fa8','#4658c8','#6d80e6','#a6b6ff'])
    tile(A, R(8,16,8,8), blue, gloss=True)
    t = R(16,16,8,8); tile(A, t, blue)
    cx, cy = 16 + 3, 16 + 3                                            # coroa na ponta da baga (topo)
    for dx, dy in ((0,0),(-1,0),(1,0),(0,-1),(0,1)): A.p[cx+dx, cy+dy] = blue[0] if (dx or dy) else (30, 26, 70, 255)
    tile(A, R(24,16,8,8), pal(['#6a8a4a','#86a85e','#a4c478','#c0dc94','#d8f0b0']))                              # verde (imaturo)

def blueberry_model(stage, rng):
    cid = 'blueberry'; M = Model(cid, stage)
    leafA, leafB, bell = R(0,0,7,8), R(7,0,6,7), R(13,0,5,6)
    trunks = [(6, 6.5), (10.5, 6), (8, 10.5)]
    th = [3, 7, 9][stage]
    for (x, z) in trunks:
        M.cube(x-0.75, GY, z-0.75, 1.5, th, 1.5, {"side": R(0,16,2,8), "top": R(2,16,2,2)}, None, "Tronco")
    nleaf = [6, 20, 30][stage]
    def outward(x, z):
        dx, dz = x-8, z-8
        return ('E' if dx > 0 else 'W') if abs(dx) > abs(dz) else ('S' if dz > 0 else 'N')
    pts = []
    for i in range(nleaf):
        th_ = rng.uniform(0, 2*math.pi); r = rng.uniform(0.5, 5.2)
        x, z = 8 + r*math.cos(th_), 8 + r*math.sin(th_)
        y = GY + 1.5 + (6.0 - r)*0.9*(stage/2.0 + 0.35) + rng.uniform(0, 2.2) + (1 if stage == 0 else 0)
        rect = leafA if i % 2 else leafB
        w, h = rect[2], rect[3]
        if i % 6 == 0: M.yplane(x, z, w, y, h, rect, rng.choice([45, -45]))
        else: M.vplane(x, z, w, y, h, rect, outward(x, z), rng.choice([22.5, 45, 45]))
    if stage == 1:
        for i in range(8):
            a = rng.uniform(0, 6.28); r = rng.uniform(2, 4.5)
            M.vplane(8 + r*math.cos(a), 8 + r*math.sin(a), 4, GY + rng.uniform(3, 6), 5, bell, rng.choice("NESW"), 0, "Flor")
    if stage == 2:
        for i in range(16):
            a = rng.uniform(0, 6.28); r = rng.uniform(2.6, 5.4)
            x, z = 8 + r*math.cos(a), 8 + r*math.sin(a)
            y = GY + rng.uniform(2.5, 8.5)
            rot = {"angle": rng.choice([22.5, -22.5, 45]), "axis": "y", "origin": [x, y, z]}
            M.cube(x-1, y, z-1, 2, 2, 2, {"side": R(8,16,8,8), "top": R(16,16,8,8)}, rot, "Mirtilo")
    M.save()

def paint_cranberry(A):
    lp = pal(['#12301e','#1a4a2e','#245e3a','#2f7a48','#439a5e','#62b87c']); lp2 = pal(['#1a4a2e','#245e3a','#2f7a48','#439a5e','#62b87c','#86d49a'])
    A.clip = (0,0,10,10)   # tapete visto de cima: caule fino com folhinhas
    for k in range(9): A.put(0.5 + k, 8.5 - k*0.55 + math.sin(k*0.9)*0.7, pick(lp, 1.2))
    for k in range(1, 10, 1):
        x = 0.5 + k; y = 8.5 - k*0.55 + math.sin(k*0.9)*0.7
        for side in (-1, 1):
            leaf(A, x, y, 2.6, 1.7, -20 + side*72, lp if k % 2 else lp2, rib=False, veins=False, pointed=0.8)
    for k in range(7): A.put(9 - k*0.9, 1.0 + k*0.8, pick(lp, 1.3))
    for k in range(1, 7):
        x = 9 - k*0.9; y = 1.0 + k*0.8
        for side in (-1, 1):
            leaf(A, x, y, 2.4, 1.6, 160 - side*68, lp2 if k % 2 else lp, rib=False, veins=False, pointed=0.8)
    A.clip = (10,0,18,7)   # folhinhas verticais
    leaf(A, 12, 6.7, 6, 2.6, -105, lp, rib=True, veins=False, pointed=0.8)
    leaf(A, 14, 6.7, 6.5, 2.8, -80, lp2, rib=True, veins=False, pointed=0.8)
    leaf(A, 16, 6.7, 5, 2.4, -65, lp, rib=True, veins=False, pointed=0.8)
    A.clip = (18,0,24,6)   # flor rosa com pétalas viradas
    pet = pal(['#8a3050','#b84c74','#e87aa0','#f4a2c0','#ffd0e0'])
    for k in range(4):
        a = -90 + k*90 + 15
        leaf(A, 21 + math.cos(math.radians(a))*0.3, 3 + math.sin(math.radians(a))*0.3, 2.9, 1.5, a, pet, rib=False, veins=False, pointed=0.9)
    A.put(21, 3, hx('#8a3050'))
    A.clip = (0,0,SZ,SZ)
    red = pal(['#5a0814','#8e0b22','#c4122e','#e8384f','#ff7d8e'])
    tile(A, R(0,16,8,8), red, gloss=True)
    tile(A, R(8,16,8,8), red)
    cx, cy = 8+3, 16+3
    for dx, dy in ((0,0),(-1,0),(1,0),(0,-1),(0,1)): A.p[cx+dx, cy+dy] = red[0]
    tile(A, R(16,16,8,8), pal(['#8a8a5a','#aaaa74','#c8c890','#e0e0a8','#f2f2c4']))

def cranberry_model(stage, rng):
    cid = 'cranberry'; M = Model(cid, stage)
    mat, up, flower = R(0,0,10,10), R(10,0,8,7), R(18,0,6,6)
    nm = [4, 8, 10][stage]
    for i in range(nm):
        x, z = rng.uniform(2, 14), rng.uniform(2, 14)
        M.hplane(x, z, 10, 10, GY + 0.35 + (i % 4)*0.55, mat, rng.choice([0, 22.5, 45, -22.5, -45, 67.5][:5]), "Tapete")
    if stage >= 1:
        for i in range(5 if stage == 1 else 7):
            M.vplane(rng.uniform(2.5, 13.5), rng.uniform(2.5, 13.5), 8, GY + 0.8, 7, up, rng.choice("NESW"), rng.choice([22.5, 45]))
    if stage == 1:
        for i in range(6):
            M.vplane(rng.uniform(2.5, 13.5), rng.uniform(2.5, 13.5), 4, GY + 2.4, 4, flower, rng.choice("NESW"), 0, "Flor")
    if stage == 2:
        pts = []
        while len(pts) < 10:
            x, z = rng.uniform(2.5, 13.5), rng.uniform(2.5, 13.5)
            if all((x-a)**2 + (z-b)**2 > 4 for a, b in pts): pts.append((x, z))
        for (x, z) in pts:
            y = GY + 0.6 + rng.uniform(0, 1.2)
            rot = {"angle": rng.choice([22.5, -22.5, 45]), "axis": "y", "origin": [x, y, z]}
            M.cube(x-1, y, z-1, 2, 2, 2, {"side": R(0,16,8,8), "top": R(8,16,8,8)}, rot, "Oxicoco")
    M.save()



def ball(M, cx, y, cz, sz, side, top, crown=None, rot=0):
    """fruta redonda de blocos: corpo + tampa e base menores, tudo girado junto (0/22.5/45)."""
    M.full = True
    h = sz*0.82
    r = lambda: ({"angle": rot, "axis": "y", "origin": [cx, y + h/2, cz]} if rot else None)
    M.cube(cx-sz/2, y, cz-sz/2, sz, h, sz, {"side": side, "top": top}, r(), "Baga")
    c = sz*0.66
    M.cube(cx-c/2, y+h-0.01, cz-c/2, c, sz*0.13, c, {"side": side, "top": crown or top}, r(), "TampaTopo")
    M.cube(cx-c/2, y-sz*0.13+0.01, cz-c/2, c, sz*0.13, c, {"side": side, "top": top}, r(), "TampaBase")
    M.full = False

def straw_small(M, cx, y, cz, k, rot, cap):
    """o morango pequeno do estágio 2 (corpo 4x3x4 + ponta 2x0.7x2 + cálice 5x5), ampliado k vezes."""
    M.full = True
    r = {"angle": rot, "axis": "y", "origin": [cx, y, cz]} if rot else None
    M.cube(cx-2*k, y, cz-2*k, 4*k, 3*k, 4*k, {"side": R(0,24,8,8), "top": R(8,24,8,8)}, r, "Morango")
    M.cube(cx-1*k, y-0.7*k, cz-1*k, 2*k, 0.7*k+0.01, 2*k, {"all": R(0,24,8,8)}, r, "PontaMorango")
    M.full = False
    M.hplane(cx, cz, 5*k, 5*k, y+3.05*k, R(24,0,8,8), rot, "Calice")

def giant_strawberry():
    cid = 'strawberry'; rng = random.Random(101)
    M = Model(cid, 2, "strawberry_giant")
    leafbig = R(0,0,11,10)
    for i in range(7):                                   # folhas grandes em volta (como no mirtilo gigante)
        a = rng.uniform(0, 6.28); r = rng.uniform(8, 12)
        x, z = 8 + r*math.cos(a), 8 + r*math.sin(a)
        dx, dz = x-8, z-8
        d = ('E' if dx > 0 else 'W') if abs(dx) > abs(dz) else ('S' if dz > 0 else 'N')
        M.vplane(x, z, 22, GY+0.5, 20, leafbig, d, rng.choice([22.5, 45]))
    spots = [(8, 8, 6), (-1, 5, 2), (17, 6, 2.5), (2, 18, 2), (15, 18, 3), (-3, 14, 2.5)]
    ks = [3.6, 3.0, 3.0, 2.6, 2.4, 2.4]
    for (x, z, y), k in zip(spots, ks):
        straw_small(M, x, GY + y, z, k, rng.choice([0, 22.5, 45, -22.5]), None)
    M.save()

def giant_cluster(cid, name, n_balls, sizes, side, top, crown, leafrects, spots, trunk=False, mats=False):
    rng = random.Random(zlib.crc32(cid.encode()) + 5)
    M = Model(cid, 2, name)
    # folhas grandes ao fundo/entre
    for i in range(7):
        rect = leafrects[i % len(leafrects)]
        a = rng.uniform(0, 6.28); r = rng.uniform(7, 11)
        x, z = 8 + r*math.cos(a), 8 + r*math.sin(a)
        dx, dz = x-8, z-8
        d = ('E' if dx > 0 else 'W') if abs(dx) > abs(dz) else ('S' if dz > 0 else 'N')
        M.vplane(x, z, rect[2]*2, GY+1, rect[3]*2, rect, d, rng.choice([22.5, 45]))
    if trunk:
        for (x, z, hh) in ((6, 7, 8), (11, 10, 13), (2, 12, 6)):
            M.cube(x-1.5, GY, z-1.5, 3, hh, 3, {"side": R(0,16,2,8), "top": R(2,16,2,2)}, None, "Tronco")
    if mats:
        for i in range(5):
            M.hplane(8 + rng.uniform(-4, 4), 8 + rng.uniform(-4, 4), 20, 20, GY + 0.4 + i*0.6, R(0,0,10,10), rng.choice([0, 22.5, 45, -22.5, -45]), "Tapete")
    for i in range(n_balls):
        sx, sz_, sy = spots[i]
        ball(M, sx, GY + sy, sz_, sizes[i], side, top, crown, rng.choice([0, 22.5]))
    M.save()

def make_giant(cid, k=2.0):
    """versão gigante: o modelo maduro (stage2) ampliado k vezes a partir do centro do bloco (8, GY, 8)."""
    with open(os.path.join(MOD, f"{cid}_stage2.json"), encoding="utf-8") as f: m = json.load(f)
    top = max(q[1] for e in m["elements"] for q in (e["from"], e["to"]))
    ky = min(k, 31.5 / (top - GY))     # limite do Java Block: y <= 32
    def sc(p): return [8 + (p[0]-8)*k, GY + (p[1]-GY)*ky, 8 + (p[2]-8)*k]
    for e in m["elements"]:
        e["from"], e["to"] = sc(e["from"]), sc(e["to"])
        if "rotation" in e: e["rotation"]["origin"] = sc(e["rotation"]["origin"])
        for q in e["from"] + e["to"]: assert -16 <= q <= 32, (cid, q)
    m["credit"] = "Crashers Garden - versao gigante (2x) do estagio 2"
    m["render_type"] = "minecraft:cutout"
    with open(os.path.join(MOD, f"{cid}_giant.json"), "w", encoding="utf-8") as f: json.dump(m, f, indent=1)


def _corners(e):
    (x0,y0,z0), (x1,y1,z1) = e["from"], e["to"]
    pts = [(x,y,z) for x in (x0,x1) for y in (y0,y1) for z in (z0,z1)]
    r = e.get("rotation")
    if r:
        a = math.radians(r["angle"]); c, sn = math.cos(a), math.sin(a); ox, oy, oz = r["origin"]; out = []
        for (x,y,z) in pts:
            x,y,z = x-ox, y-oy, z-oz
            if r["axis"] == "y":   x, z = x*c + z*sn, -x*sn + z*c
            elif r["axis"] == "x": y, z = y*c - z*sn, y*sn + z*c
            else:                  x, y = x*c - y*sn, x*sn + y*c
            out.append((x+ox, y+oy, z+oz))
        pts = out
    return pts

def fit_block(name, hmax=16.0, wmax=16.0):
    """encolhe o modelo (escala uniforme) para caber em 1 bloco: x,z em [0,16] e y em [GY, hmax]; centro em (8,8)."""
    path = os.path.join(MOD, name + ".json")
    with open(path, encoding="utf-8") as f: m = json.load(f)
    pts = [p for e in m["elements"] for p in _corners(e)]
    xs, ys, zs = [p[0] for p in pts], [p[1] for p in pts], [p[2] for p in pts]
    cx, cz = (min(xs)+max(xs))/2, (min(zs)+max(zs))/2
    k = min(wmax/(max(xs)-min(xs)), wmax/(max(zs)-min(zs)), (hmax-GY)/(max(ys)-GY))
    def sc(p): return [8 + (p[0]-cx)*k, GY + (p[1]-GY)*k, 8 + (p[2]-cz)*k]
    for e in m["elements"]:
        e["from"], e["to"] = sc(e["from"]), sc(e["to"])
        if "rotation" in e: e["rotation"]["origin"] = sc(e["rotation"]["origin"])
    m["credit"] = "Crashers Garden - versao gigante (cabe em 1 bloco)"
    m["render_type"] = "minecraft:cutout"
    with open(path, "w", encoding="utf-8") as f: json.dump(m, f, indent=1)
    return k

def limitar(name):
    """O gigante deve ser MAIOR que o normal e pode passar do bloco (o Minecraft aceita elementos de -16 a 32).
    So encolhe, de forma uniforme a partir de (8, GY, 8), se algum canto sair desse intervalo. Devolve o fator usado (1.0 = nao mexeu)."""
    path = os.path.join(MOD, name + ".json")
    with open(path, encoding="utf-8") as f: m = json.load(f)
    pts = [q for e in m["elements"] for q in (e["from"], e["to"])] + [q for e in m["elements"] for q in _corners(e)]
    k = 1.0
    for (x, y, z) in pts:
        for v, c in ((x, 8), (y, GY), (z, 8)):
            if v > 31.5: k = min(k, (31.5 - c) / (v - c))
            if v < -15.5: k = min(k, (-15.5 - c) / (v - c))
    if k < 1.0:
        def sc(p): return [8 + (p[0]-8)*k, GY + (p[1]-GY)*k, 8 + (p[2]-8)*k]
        for e in m["elements"]:
            e["from"], e["to"] = sc(e["from"]), sc(e["to"])
            if "rotation" in e: e["rotation"]["origin"] = sc(e["rotation"]["origin"])
        with open(path, "w", encoding="utf-8") as f: json.dump(m, f, indent=1)
    return k

# ================================================================== principal
def main(argv=None):
    import argparse
    ap = argparse.ArgumentParser(description="Gera modelos, texturas e blockstates das plantacoes.")
    ap.add_argument("--saida", required=True, help="raiz de recursos do ccclient (contem assets/)")
    ap.add_argument("--crops", default="wheat,rye,carrot,parsnip,radish,beetroot,potato,strawberry,blueberry,cranberry", help="lista separada por virgula (padrao: os 10)")
    ap.add_argument("--cor-estranha", default="9646C8", help="cor global do visual Estranho, em hexadecimal RRGGBB")
    args = ap.parse_args(argv)
    global COR_ESTRANHA
    COR_ESTRANHA = tuple(int(args.cor_estranha[i:i+2], 16) for i in (0, 2, 4))
    configurar(args.saida)
    order = ['wheat','rye','carrot','parsnip','radish','beetroot','potato','strawberry','blueberry','cranberry']
    pedidos = [c.strip() for c in args.crops.split(",") if c.strip()]
    desconhecidos = [c for c in pedidos if c not in order]
    if desconhecidos: ap.error(f"crops desconhecidos: {desconhecidos}")
    order = [c for c in order if c in pedidos]
    for cid in order:
        seed = zlib.crc32(cid.encode()) % 997
        A = Atlas(seed)
        rng = random.Random(seed)
        if cid in ('wheat', 'rye'):
            paint_grain(cid, A)
            for s in range(3): grain_model(cid, s, random.Random(seed + s*31))
        elif cid in ROOTS:
            paint_root(cid, A)
            for s in range(3): root_model(cid, s, random.Random(seed + s*31))
        else:
            {'strawberry': paint_strawberry, 'blueberry': paint_blueberry, 'cranberry': paint_cranberry}[cid](A)
            mk = {'strawberry': strawberry_model, 'blueberry': blueberry_model, 'cranberry': cranberry_model}[cid]
            for s in range(3): mk(s, random.Random(seed + s*31))
        if cid == 'strawberry': giant_strawberry()
        elif cid == 'blueberry': giant_cluster('blueberry', 'blueberry_giant', 5, [11, 9, 9, 8, 7], R(8,16,8,8), R(8,16,8,8), R(16,16,8,8), [R(0,0,7,8), R(7,0,6,7)], [(8,8,8),(-2,5,1),(18,6,2),(2,19,0),(15,19,3),(-3,17,6)], trunk=True)
        elif cid == 'cranberry': giant_cluster('cranberry', 'cranberry_giant', 7, [9, 8, 8, 7, 7, 6, 6], R(0,16,8,8), R(8,16,8,8), R(8,16,8,8), [R(10,0,8,7)], [(8,8,1),(-1,3,0.5),(17,5,0.5),(1,15,0.5),(14,16,1),(8,20,0.5),(8,-3,0.5)], mats=True)
        else: make_giant(cid)
        limitar(cid + '_giant')
        A.im.save(os.path.join(TEX, f"{cid}.png"))
        variantes_douradas(cid, A.im)
        blockstate(cid)
        if cid in ITEM_TEX: item_models(cid)
    print("ok:", ", ".join(order))

if __name__ == "__main__":
    main()
