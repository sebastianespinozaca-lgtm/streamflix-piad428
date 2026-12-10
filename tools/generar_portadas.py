# -*- coding: utf-8 -*-
"""Genera las portadas del catalogo StreamFlix (300 imagenes 2:3).

Arte sintetico: cada pelicula recibe una escena (mar, ciudad, espacio,
bosque, montana, desierto, ruinas, cancha o abstracto) segun su genero,
con paleta, composicion y grano derivados de una semilla fija.
"""
import colorsys
import math
import os
import random
import re
import sys

import numpy as np
from PIL import Image, ImageDraw, ImageFilter

W, H = 768, 1152          # se dibuja al doble y se reduce a 384x576
SALIDA = 384, 576

ESCENAS = {
    "Romance": "mar",
    "Drama": "mar",
    "Musical": "abstracto",
    "Comedia": "abstracto",
    "Animación": "abstracto",
    "Ciencia ficción": "espacio",
    "Distopía": "ruinas",
    "Superhéroes": "ciudad",
    "Acción": "ciudad",
    "Policial": "ciudad",
    "Suspenso": "ciudad",
    "Crimen": "ciudad",
    "Terror": "bosque",
    "Misterio": "bosque",
    "Fantasía": "bosque",
    "Familiar": "montana",
    "Aventura": "montana",
    "Documental": "montana",
    "Biográfico": "montana",
    "Western": "desierto",
    "Bélico": "desierto",
    "Histórico": "ruinas",
    "Road movie": "desierto",
    "Deportes": "cancha",
}

# Paletas: (cielo arriba, cielo abajo, luz, silueta)
PALETAS = {
    "mar": [
        ("#2a1b4e", "#f08a5d", "#ffd9a0", "#1a1026"),
        ("#123b52", "#f2b880", "#ffe6c2", "#08141c"),
        ("#3a1d3f", "#e2606b", "#ffc48a", "#170a16"),
        ("#0f2a3d", "#7fb6c9", "#e8f5ff", "#061019"),
    ],
    "ciudad": [
        ("#05070f", "#1b2a4a", "#8fb8ff", "#03040a"),
        ("#0a0612", "#3a1240", "#ff9ad5", "#050308"),
        ("#04080c", "#0e3a3a", "#7ff0d8", "#020505"),
        ("#0c0505", "#3d1414", "#ff9d6b", "#060202"),
    ],
    "espacio": [
        ("#03040e", "#0a1030", "#9fd8ff", "#02030a"),
        ("#0a0318", "#241046", "#d3a4ff", "#04020a"),
        ("#020a12", "#083044", "#7ce8ff", "#010508"),
    ],
    "bosque": [
        ("#03110d", "#0d3a2e", "#a8ffd8", "#010705"),
        ("#0a0510", "#2a0f33", "#e0a8ff", "#050208"),
        ("#0d0704", "#3a1a0a", "#ffb877", "#060301"),
    ],
    "montana": [
        ("#0b1730", "#5a7fa8", "#ffd9a8", "#060c18"),
        ("#1a1030", "#c98a9a", "#ffe3c9", "#0b0716"),
        ("#081a24", "#4f8f8a", "#d8fff2", "#040d11"),
    ],
    "desierto": [
        ("#1c0d08", "#c2622a", "#ffd08a", "#120703"),
        ("#241206", "#d99a4a", "#fff0c4", "#150a04"),
        ("#120c14", "#8a4a3a", "#ffb08a", "#0a0507"),
    ],
    "ruinas": [
        ("#150705", "#7a2f14", "#ffb066", "#0d0403"),
        ("#0d0a10", "#4a2440", "#ff9aa8", "#060408"),
    ],
    "cancha": [
        ("#020a06", "#0b3a26", "#d6ffe6", "#010503"),
        ("#040810", "#123a5a", "#bfe8ff", "#020407"),
    ],
    "abstracto": [
        ("#0b0416", "#3d0a4a", "#ff7ad9", "#060209"),
        ("#020a12", "#0a2a4a", "#6fe8ff", "#010408"),
        ("#0d0502", "#4a1a0a", "#ffb060", "#060201"),
        ("#050d08", "#12331a", "#a8ff9a", "#020604"),
    ],
}


def hx(c):
    c = c.lstrip("#")
    return tuple(int(c[i:i + 2], 16) for i in (0, 2, 4))


def ahex(rgb):
    return "#%02x%02x%02x" % tuple(max(0, min(255, int(v))) for v in rgb)


def gira(c, grados, sat=1.0, val=1.0):
    r, g, b = [v / 255.0 for v in hx(c)]
    h, s, v = colorsys.rgb_to_hsv(r, g, b)
    h = (h + grados / 360.0) % 1.0
    s = max(0.0, min(1.0, s * sat))
    v = max(0.0, min(1.0, v * val))
    return tuple(int(round(x * 255)) for x in colorsys.hsv_to_rgb(h, s, v))


def mezcla(a, b, t):
    t = max(0.0, min(1.0, t))
    return tuple(int(round(a[i] * (1 - t) + b[i] * t)) for i in range(3))


def cielo(arriba, abajo, giro):
    top = np.array(gira(arriba, giro), dtype=np.float32)
    bot = np.array(gira(abajo, giro * 0.6), dtype=np.float32)
    t = np.linspace(0, 1, H, dtype=np.float32)[:, None, None]
    t = t ** 1.15
    return np.repeat(top[None, None, :] * (1 - t) + bot[None, None, :] * t, W, axis=1)


def brillo(arr, cx, cy, radio, color, fuerza=1.0):
    yy, xx = np.mgrid[0:H, 0:W]
    d = np.sqrt((xx - cx) ** 2 + (yy - cy) ** 2) / radio
    g = np.exp(-(d ** 2) * 2.2) * fuerza
    col = np.array(color, dtype=np.float32)
    return arr + g[..., None] * col[None, None, :] * 0.9


def disco(capa, cx, cy, r, color):
    capa.ellipse([cx - r, cy - r, cx + r, cy + r], fill=color)


def figura(capa, x, base, alto, color):
    """Silueta humana simple, para dar escala a la escena."""
    r = alto * 0.085
    capa.ellipse([x - r, base - alto, x + r, base - alto + 2 * r], fill=color)
    capa.polygon([(x - r * 1.7, base - alto * 0.76), (x + r * 1.7, base - alto * 0.76),
                  (x + r * 1.0, base - alto * 0.3), (x - r * 1.0, base - alto * 0.3)], fill=color)
    capa.polygon([(x - r * 1.0, base - alto * 0.32), (x - r * 0.15, base - alto * 0.32),
                  (x - r * 0.25, base), (x - r * 0.8, base)], fill=color)
    capa.polygon([(x + r * 0.15, base - alto * 0.32), (x + r * 1.0, base - alto * 0.32),
                  (x + r * 0.8, base), (x + r * 0.25, base)], fill=color)


def cresta(capa, base, amp, color, rng, fase=0.0):
    xs = np.arange(0, W + 8, 8, dtype=np.float32)
    y = (base
         + amp * 0.55 * np.sin(xs / 190.0 + fase + rng.random() * 6)
         + amp * 0.28 * np.sin(xs / 61.0 + fase * 1.7)
         + amp * 0.12 * np.sin(xs / 23.0 + fase * 2.3))
    pts = [(0, H + 10)] + [(float(x), float(v)) for x, v in zip(xs, y)] + [(W, H + 10)]
    capa.polygon(pts, fill=color)


def estrellas(capa, rng, n=150, ymax=0.75):
    for _ in range(n):
        x = rng.randrange(W)
        y = rng.randrange(int(H * ymax))
        r = rng.choice([1, 1, 1, 2])
        b = rng.randint(120, 255)
        capa.ellipse([x, y, x + r, y + r], fill=(b, b, min(255, b + 20)))


def escena_mar(arr, capa, rng, pal, giro):
    arriba, abajo, luz, sil = pal
    top = np.array(gira(arriba, giro), np.float32)
    bot = np.array(gira(abajo, giro * 0.7), np.float32)
    t = np.linspace(0, 1, H, dtype=np.float32)[:, None, None]
    arr = np.repeat(top[None, None] * (1 - t) + bot[None, None] * t, W, axis=1)
    sol_x = rng.uniform(0.25, 0.75) * W
    sol_y = rng.uniform(0.42, 0.55) * H
    sol = mezcla(hx(luz), (255, 255, 255), 0.62)
    arr = brillo(arr, sol_x, sol_y, W * 0.42, hx(luz), 0.4)
    arr = brillo(arr, sol_x, sol_y, W * 0.1, sol, 0.55)
    disco(capa, sol_x, sol_y, W * rng.uniform(0.035, 0.055), sol)
    # mar
    horiz = int(H * rng.uniform(0.58, 0.64))
    agua = mezcla(hx(sil), hx(abajo), 0.3)
    capa.rectangle([0, horiz, W, H], fill=tuple(int(v) for v in agua))
    # reflejo
    for _ in range(54):
        y = rng.randint(horiz + 4, H)
        ancho = rng.uniform(0.02, 0.24) * W * (0.4 + (y - horiz) / H)
        x = sol_x - ancho / 2 + rng.uniform(-0.05, 0.05) * W
        col = mezcla(agua, hx(luz), rng.uniform(0.45, 0.85))
        capa.rectangle([x, y, x + ancho, y + rng.choice([2, 2, 3, 4])],
                       fill=tuple(int(v) for v in col) + (255,))
    # olas
    for _ in range(26):
        y = rng.randint(horiz + 10, H)
        x = rng.randrange(W)
        w = rng.randint(30, 150)
        col = mezcla(agua, hx(luz), 0.25)
        capa.line([x, y, x + w, y], fill=tuple(int(v) for v in col) + (110,), width=2)
    # costa lejana
    if rng.random() < 0.4:
        x0 = rng.uniform(0, 0.5) * W
        ancho = rng.uniform(0.15, 0.4) * W
        alto_c = rng.uniform(0.006, 0.014) * H
        capa.rectangle([x0, horiz - alto_c, x0 + ancho, horiz],
                       fill=tuple(int(v) for v in mezcla(agua, hx(sil), 0.45)))
    # bote o figura en primer plano
    if rng.random() < 0.45:
        x = rng.uniform(0.15, 0.8) * W
        py = rng.uniform(0.86, 0.95) * H
        px = max(30.0, min(W - 30.0, x))
        capa.polygon([(px - 18, py), (px + 18, py), (px + 10, py + 7), (px - 10, py + 7)],
                     fill=tuple(int(v) for v in mezcla(hx(sil), (0, 0, 0), 0.4)))
    return arr


def escena_ciudad(arr, capa, rng, pal, giro):
    arriba, abajo, luz, sil = pal
    arr = cielo(arriba, abajo, giro)
    lx = rng.uniform(0.15, 0.85) * W
    arr = brillo(arr, lx, H * 0.28, W * 0.5, hx(abajo), 0.35)
    disco(capa, lx, H * rng.uniform(0.14, 0.24), W * rng.uniform(0.03, 0.05), hx(luz))
    arr = brillo(arr, lx, H * 0.2, W * 0.08, hx(luz), 0.6)
    # horizonte
    hy = int(H * rng.uniform(0.74, 0.82))
    arr = brillo(arr, W * 0.5, hy, W * 0.9, hx(abajo), 0.25)
    # edificios en 3 capas
    for capa_i, (osc, hmul, alpha) in enumerate([(0.55, 0.55, 255), (0.78, 0.75, 255), (0.98, 1.0, 255)]):
        x = -20
        while x < W + 20:
            ancho = rng.randint(28, 90)
            alto = int(H * hmul * rng.uniform(0.10, 0.30))
            y0 = hy - alto
            col = tuple(int(v) for v in mezcla(hx(sil), hx(abajo), 0.18 * capa_i + 0.05))
            capa.rectangle([x, y0, x + ancho, hy + 4], fill=col + (alpha,))
            # ventanas
            if capa_i == 2 and rng.random() < 0.9:
                for wy in range(y0 + 8, hy - 6, 12):
                    for wx in range(x + 6, x + ancho - 6, 10):
                        if rng.random() < 0.24:
                            wc = hx(luz) if rng.random() < 0.75 else (255, 210, 140)
                            capa.rectangle([wx, wy, wx + 4, wy + 5], fill=wc + (rng.randint(120, 235),))
            x += ancho + rng.randint(2, 14)
    # calle mojada
    calle = mezcla(hx(sil), hx(abajo), 0.22)
    capa.rectangle([0, hy + 2, W, H], fill=tuple(int(v) for v in calle))
    capa.rectangle([0, hy - 1, W, hy + 2], fill=tuple(int(v) for v in hx(luz)) + (50,))
    for _ in range(34):
        x = rng.randrange(W)
        y = rng.randint(hy + 4, int(hy + (H - hy) * 0.6))
        alto_r = rng.randint(8, 30)
        col = mezcla(calle, hx(luz), rng.uniform(0.12, 0.34))
        capa.rectangle([x, y, x + rng.choice([2, 3]), y + alto_r],
                       fill=tuple(int(v) for v in col) + (255,))
    # neblina baja
    for i in range(4):
        y = hy - 10 + i * 7
        capa.rectangle([0, y, W, y + 6], fill=tuple(int(v) for v in hx(abajo)) + (26,))
    # azotea en primer plano
    if rng.random() < 0.55:
        alto_t = H * rng.uniform(0.07, 0.12)
        capa.rectangle([0, H - alto_t, W, H], fill=tuple(int(v) for v in mezcla(hx(sil), (0, 0, 0), 0.35)))
        capa.rectangle([0, H - alto_t - 4, W, H - alto_t], fill=(0, 0, 0))
        for _ in range(3):
            x = rng.uniform(0.1, 0.9) * W
            capa.rectangle([x, H - alto_t - 26, x + 3, H - alto_t], fill=(0, 0, 0))
    return arr


def escena_espacio(arr, capa, rng, pal, giro):
    arriba, abajo, luz, sil = pal
    arr = cielo(arriba, abajo, giro)
    estrellas(capa, rng, n=260, ymax=0.95)
    # nebulosa
    for _ in range(4):
        cx, cy = rng.uniform(0, W), rng.uniform(0, H * 0.8)
        r = rng.uniform(0.15, 0.4) * W
        capa.ellipse([cx - r, cy - r * 0.5, cx + r, cy + r * 0.5],
                     fill=tuple(int(v) for v in hx(abajo)) + (26,))
    # planeta
    pr = W * rng.uniform(0.22, 0.34)
    px = rng.uniform(0.18, 0.88) * W
    py = rng.uniform(0.46, 0.7) * H
    arr = brillo(arr, px, py, pr * 1.7, hx(luz), 0.22)
    capa.ellipse([px - pr, py - pr, px + pr, py + pr],
                 fill=tuple(int(v) for v in mezcla(hx(sil), hx(abajo), 0.4)))
    capa.ellipse([px - pr * 0.98, py - pr * 0.98, px + pr * 0.7, py + pr * 0.55],
                 fill=tuple(int(v) for v in mezcla(hx(abajo), hx(luz), 0.18)) + (90,))
    # luna pequena
    if rng.random() < 0.6:
        mx, my = rng.uniform(0.1, 0.9) * W, rng.uniform(0.12, 0.32) * H
        capa.ellipse([mx - 12, my - 12, mx + 12, my + 12],
                     fill=tuple(int(v) for v in mezcla(hx(luz), (255, 255, 255), 0.3)))
    # anillo
    if rng.random() < 0.5:
        rx, ry = pr * 1.7, pr * 0.35
        capa.arc([px - rx, py - ry, px + rx, py + ry], 185, 355,
                 fill=tuple(int(v) for v in hx(luz)) + (120,), width=max(2, int(W * 0.006)))
    # cometa
    if rng.random() < 0.6:
        x0, y0 = rng.uniform(0.05, 0.5) * W, rng.uniform(0.05, 0.3) * H
        capa.line([x0, y0, x0 + W * 0.1, y0 - H * 0.04], fill=(255, 255, 255, 170), width=2)
    return arr


def pino(capa, x, base, alto, color, rng):
    ancho = alto * rng.uniform(0.22, 0.3)
    capa.rectangle([x - ancho * 0.05, base - alto * 0.18, x + ancho * 0.05, base], fill=color)
    for i in range(4):
        y = base - alto * (0.12 + i * 0.2)
        w = ancho * (1 - i * 0.19)
        capa.polygon([(x - w, y), (x + w, y), (x, y - alto * 0.34)], fill=color)


def escena_bosque(arr, capa, rng, pal, giro):
    arriba, abajo, luz, sil = pal
    arr = cielo(arriba, abajo, giro)
    lx, ly = W * rng.uniform(0.3, 0.7), H * rng.uniform(0.25, 0.4)
    arr = brillo(arr, lx, ly, W * 0.55, hx(luz), 0.3)
    # capas de arboles
    for i, (base, alto, haze) in enumerate([(0.72, 0.5, 0.55), (0.85, 0.65, 0.3), (1.02, 0.85, 0.08)]):
        col = tuple(int(v) for v in mezcla(hx(sil), hx(abajo), haze))
        x = -30
        while x < W + 30:
            pino(capa, x, H * base, H * alto * rng.uniform(0.75, 1.05), col, rng)
            x += rng.randint(26, 62)
        # niebla entre capas
        y = int(H * base - H * alto * 0.12)
        for k in range(4):
            capa.rectangle([0, y + k * 7, W, y + k * 7 + 8],
                           fill=tuple(int(v) for v in hx(luz)) + (14 - k * 3,))
    return arr


def escena_montana(arr, capa, rng, pal, giro):
    arriba, abajo, luz, sil = pal
    arr = cielo(arriba, abajo, giro)
    sx, sy = W * rng.uniform(0.2, 0.8), H * rng.uniform(0.28, 0.4)
    sol = mezcla(hx(luz), (255, 255, 255), 0.6)
    arr = brillo(arr, sx, sy, W * 0.46, hx(luz), 0.35)
    arr = brillo(arr, sx, sy, W * 0.09, sol, 0.5)
    disco(capa, sx, sy, W * rng.uniform(0.025, 0.04), sol)
    # nieve lejana clara
    cresta(capa, H * 0.55, H * 0.10, tuple(int(v) for v in mezcla(hx(abajo), hx(luz), 0.35)), rng, 0.4)
    cresta(capa, H * 0.66, H * 0.12, tuple(int(v) for v in mezcla(hx(sil), hx(abajo), 0.42)), rng, 1.9)
    cresta(capa, H * 0.78, H * 0.14, tuple(int(v) for v in mezcla(hx(sil), hx(abajo), 0.2)), rng, 3.1)
    cresta(capa, H * 0.9, H * 0.12, tuple(int(v) for v in mezcla(hx(sil), hx(abajo), 0.06)), rng, 4.7)
    # aves
    for _ in range(rng.randint(0, 4)):
        x, y = rng.uniform(0.1, 0.9) * W, rng.uniform(0.12, 0.35) * H
        d = W * 0.012
        capa.line([x - d, y, x, y - d * 0.5], fill=(20, 20, 24, 160), width=2)
        capa.line([x, y - d * 0.5, x + d, y], fill=(20, 20, 24, 160), width=2)
    # caminante
    if rng.random() < 0.4:
        figura(capa, rng.uniform(0.2, 0.8) * W, H * rng.uniform(0.88, 0.94), H * 0.06,
               tuple(int(v) for v in mezcla(hx(sil), (0, 0, 0), 0.4)))
    return arr


def escena_desierto(arr, capa, rng, pal, giro):
    arriba, abajo, luz, sil = pal
    arr = cielo(arriba, abajo, giro)
    sx, sy = W * rng.uniform(0.2, 0.8), H * rng.uniform(0.22, 0.34)
    sol = mezcla(hx(luz), (255, 255, 255), 0.55)
    arr = brillo(arr, sx, sy, W * 0.4, hx(luz), 0.45)
    arr = brillo(arr, sx, sy, W * 0.09, sol, 0.5)
    disco(capa, sx, sy, W * rng.uniform(0.04, 0.06), sol)
    # dunas
    for i, (base, haze, amp) in enumerate([(0.62, 0.55, 0.06), (0.74, 0.35, 0.08), (0.86, 0.16, 0.09), (0.98, 0.05, 0.10)]):
        col = mezcla(hx(sil), hx(abajo), haze)
        xs = np.arange(0, W + 8, 8, dtype=np.float32)
        y = H * base + H * amp * np.sin(xs / (240 - i * 40) + rng.random() * 6)
        pts = [(0, H + 10)] + [(float(a), float(b)) for a, b in zip(xs, y)] + [(W, H + 10)]
        capa.polygon(pts, fill=tuple(int(v) for v in col))
    # rocas
    if rng.random() < 0.6:
        x = rng.uniform(0.1, 0.9) * W
        y = rng.uniform(0.68, 0.8) * H
        capa.rectangle([x, y - 20, x + 10, y], fill=tuple(int(v) for v in mezcla(hx(sil), hx(abajo), 0.1)))
    # figura solitaria
    if rng.random() < 0.45:
        figura(capa, rng.uniform(0.2, 0.8) * W, H * rng.uniform(0.84, 0.9), H * 0.07,
               tuple(int(v) for v in mezcla(hx(sil), (0, 0, 0), 0.3)))
    return arr


def escena_ruinas(arr, capa, rng, pal, giro):
    arriba, abajo, luz, sil = pal
    arr = cielo(arriba, abajo, giro)
    arr = brillo(arr, W * 0.5, H * 0.55, W * 1.1, hx(abajo), 0.35)
    # edificios rotos
    for capa_i in (0, 1):
        x = -10
        base = H * (0.78 if capa_i == 0 else 0.92)
        col = mezcla(hx(sil), hx(abajo), 0.3 if capa_i == 0 else 0.08)
        while x < W + 10:
            ancho = rng.randint(30, 96)
            alto = int(H * (0.1 if capa_i == 0 else 0.18) * rng.uniform(0.35, 1.0))
            y0 = base - alto
            pts = [(x, base), (x, y0)]
            nx = x
            while nx < x + ancho:
                nx += rng.randint(8, 20)
                pts.append((min(nx, x + ancho), y0 + rng.randint(0, max(2, alto // 3))))
            pts += [(x + ancho, base)]
            capa.polygon(pts, fill=tuple(int(v) for v in col))
            x += ancho + rng.randint(4, 18)
    # humo
    for _ in range(5):
        cx = rng.uniform(0, W)
        cy = rng.uniform(0.35, 0.6) * H
        r = rng.uniform(0.05, 0.16) * W
        capa.ellipse([cx - r, cy - r * 0.6, cx + r, cy + r * 0.6],
                     fill=tuple(int(v) for v in hx(abajo)) + (26,))
    # chispas
    for _ in range(60):
        x, y = rng.randrange(W), rng.randint(int(H * 0.3), H)
        capa.ellipse([x, y, x + 2, y + 2], fill=(255, 180, 110, rng.randint(60, 170)))
    return arr


def escena_cancha(arr, capa, rng, pal, giro):
    arriba, abajo, luz, sil = pal
    arr = cielo(arriba, abajo, giro)
    estrellas(capa, rng, n=70, ymax=0.4)
    # torres de luz
    for x in (W * 0.14, W * 0.86):
        capa.rectangle([x - 4, H * 0.16, x + 4, H * 0.5], fill=(210, 230, 240, 190))
        arr = brillo(arr, x, H * 0.14, W * 0.3, (220, 245, 255), 0.75)
        disco(capa, x, H * 0.14, W * 0.014, (240, 250, 255))
        capa.polygon([(x, H * 0.18), (x - W * 0.22, H), (x + W * 0.22, H)],
                     fill=(225, 245, 255, 12))
    # campo
    horizonte = H * 0.44
    capa.polygon([(W * 0.18, horizonte), (W * 0.82, horizonte), (W * 1.1, H), (-W * 0.1, H)],
                 fill=tuple(int(v) for v in mezcla(hx(abajo), hx(luz), 0.1)))
    for i in range(9):
        t0, t1 = i / 9.0, (i + 1) / 9.0
        y0 = horizonte + (H - horizonte) * (t0 ** 1.7)
        y1 = horizonte + (H - horizonte) * (t1 ** 1.7)
        if i % 2 == 0:
            capa.polygon([(W * 0.18 - (W * 0.28) * t0, y0), (W * 0.82 + (W * 0.28) * t0, y0),
                          (W * 0.82 + (W * 0.28) * t1, y1), (W * 0.18 - (W * 0.28) * t1, y1)],
                         fill=(255, 255, 255, 10))
    # lineas
    capa.line([W * 0.5, horizonte, W * 0.5, H], fill=(255, 255, 255, 90), width=3)
    capa.ellipse([W * 0.34, H * 0.72, W * 0.66, H * 0.88], outline=(255, 255, 255, 90), width=3)
    capa.line([W * 0.16, horizonte, W * 0.84, horizonte], fill=(255, 255, 255, 60), width=2)
    return arr


def escena_abstracto(arr, capa, rng, pal, giro):
    arriba, abajo, luz, sil = pal
    arr = cielo(arriba, abajo, giro)
    for _ in range(5):
        cx, cy = rng.uniform(0, W), rng.uniform(0, H)
        r = rng.uniform(0.12, 0.45) * W
        col = hx(luz) if rng.random() < 0.6 else hx(abajo)
        capa.ellipse([cx - r, cy - r, cx + r, cy + r], fill=tuple(int(v) for v in col) + (26,))
    # barras de luz
    for _ in range(6):
        x = rng.uniform(-0.2, 1.0) * W
        w = rng.uniform(0.01, 0.05) * W
        capa.polygon([(x, 0), (x + w, 0), (x + w + W * 0.25, H), (x + W * 0.25, H)],
                     fill=tuple(int(v) for v in hx(luz)) + (26,))
    # arcos
    for _ in range(3):
        r = rng.uniform(0.2, 0.6) * W
        cx, cy = rng.uniform(0, W), rng.uniform(0.2, 1.0) * H
        capa.ellipse([cx - r, cy - r, cx + r, cy + r], outline=tuple(int(v) for v in hx(luz)) + (110,),
                     width=max(2, int(W * 0.005)))
    return arr


ESCENA_FN = {
    "mar": escena_mar,
    "ciudad": escena_ciudad,
    "espacio": escena_espacio,
    "bosque": escena_bosque,
    "montana": escena_montana,
    "desierto": escena_desierto,
    "ruinas": escena_ruinas,
    "cancha": escena_cancha,
    "abstracto": escena_abstracto,
}


def portada(pelicula):
    pid, titulo, genero = pelicula
    semilla = (pid * 7919 + sum(ord(c) * (i + 3) for i, c in enumerate(titulo))) & 0xFFFFFFFF
    rng = random.Random(semilla)
    npr = np.random.default_rng(semilla)
    tipo = ESCENAS.get(genero, "ciudad")
    pal = rng.choice(PALETAS[tipo])
    giro = rng.uniform(-18, 18)
    capa = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    d = ImageDraw.Draw(capa)

    arr = ESCENA_FN[tipo](np.zeros((H, W, 3), np.float32), d, rng, pal, giro)

    # niebla atmosferica
    yy = np.linspace(0, 1, H, dtype=np.float32)[:, None, None]
    bruma = np.array(hx(pal[2]), np.float32)
    k = np.clip((yy - 0.55) / 0.45, 0, 1) ** 2 * 0.10
    arr = arr * (1 - k) + bruma[None, None] * k

    # composicion de la capa dibujada
    cap = np.asarray(capa, dtype=np.float32)
    alfa = (cap[..., 3:4] / 255.0)
    arr = arr * (1 - alfa) + cap[..., :3] * alfa

    # gradacion de color y vineta
    lum = arr.mean(axis=2, keepdims=True) / 255.0
    calido = np.array([1.03, 1.0, 0.96], np.float32)
    frio = np.array([0.96, 0.99, 1.05], np.float32)
    arr = arr * (calido * lum + frio * (1 - lum))

    yy, xx = np.mgrid[0:H, 0:W]
    dx = (xx - W / 2) / (W * 0.62)
    dy = (yy - H / 2) / (H * 0.62)
    vin = np.clip(1 - 0.42 * (dx ** 2 + dy ** 2), 0.55, 1.0)[..., None]
    arr = arr * vin

    # grano
    arr = arr + npr.normal(0, 3.4, (H, W, 1))
    arr = np.clip(arr, 0, 255)

    # oscurecer base para el titulo
    base = np.linspace(0, 1, H, dtype=np.float32)[:, None, None]
    k2 = np.clip((base - 0.68) / 0.32, 0, 1) ** 1.5 * 0.55
    arr = arr * (1 - k2)

    img = Image.fromarray(arr.astype(np.uint8), "RGB")
    img = img.filter(ImageFilter.GaussianBlur(0.4))
    return img.resize(SALIDA, Image.LANCZOS)


def leer_catalogo():
    ruta = os.path.join(os.path.dirname(__file__), "datos.js")
    t = open(ruta, encoding="utf-8").read()
    patron = re.compile(r'\{id:(\d+),titulo:"((?:[^"\\]|\\.)*)",genero:"((?:[^"\\]|\\.)*)"')
    salida = []
    for m in patron.finditer(t):
        titulo = m.group(2).replace('\\"', '"').replace("\\\\", "\\")
        salida.append((int(m.group(1)), titulo, m.group(3)))
    return salida


def main():
    base = os.path.dirname(__file__)
    carpeta = os.path.join(base, "img")
    os.makedirs(carpeta, exist_ok=True)
    catalogo = leer_catalogo()
    if len(sys.argv) > 1 and sys.argv[1] == "--muestra":
        elegidos = catalogo[:12]
    else:
        elegidos = catalogo
    for i, pel in enumerate(elegidos, 1):
        img = portada(pel)
        destino = os.path.join(carpeta, "p%d.jpg" % pel[0])
        img.save(destino, "JPEG", quality=84, optimize=True, progressive=True)
        if i % 25 == 0 or i == len(elegidos):
            print("%d/%d" % (i, len(elegidos)))


if __name__ == "__main__":
    main()
