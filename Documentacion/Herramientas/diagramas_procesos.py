# -*- coding: utf-8 -*-
"""Dibuja los diagramas de procesos P1..P11 de Planilla de Campo (diagramas de actividad UML con carriles o
flujogramas, en estilo PlantUML) a partir de datos_procesos.py.
Uso: python diagramas_procesos.py <carpeta de salida>"""
import os
import sys
import dibujo_comun as dc
from datos_procesos import PROCESOS

F = dc.fuente(24)
FT = dc.fuente(32, negrita=True)
FC = dc.fuente(30)
FE = dc.fuente(22)
FILA = 118
CARRIL = 720
TEXTO_MAX = 360


def medir(dr, nodo):
    _, _, _, texto, tipo, _ = nodo
    if tipo == "inicio":
        return 40, 40, None
    if tipo == "fin":
        return 46, 46, None
    if tipo == "union":
        return 40, 40, None
    lineas = dc.envolver(dr, texto, F, TEXTO_MAX)
    w = max(dc.ancho_texto(dr, ln, F) for ln in lineas) + (70 if tipo == "decision" else 40)
    h = dc.alto_linea(F) * len(lineas) + (22 if tipo == "decision" else 26)
    return w, h, lineas


def dibujar(p, salida):
    im, dr = dc.nuevo(10, 10)
    carriles = p["carriles"]
    nodos = {n[0]: n for n in p["nodos"]}
    tam = {k: medir(dr, n) for k, n in nodos.items()}
    filas = max(n[2] for n in p["nodos"]) + 1
    m = 40
    if carriles:
        ancho = len(carriles) * CARRIL
        centro = lambda c: m + CARRIL * (c + 0.5)
    else:
        ext = max(abs(n[5]) + tam[n[0]][0] / 2 for n in p["nodos"])
        ancho = int(2 * ext + 260)
        centro = lambda c: m + ancho / 2
    top = 150 if carriles else 110
    W, H = int(ancho + 2 * m), int(top + filas * FILA + 60)
    im, dr = dc.nuevo(W, H)
    dc.texto_centrado(dr, W / 2, 18, [f'{p["id"]} - {p["nombre"]}'], FT)
    if carriles:
        for c, nombre in enumerate(carriles):
            x = m + CARRIL * c
            dr.line([(x, 70), (x, H - 20)], fill=dc.NEGRO, width=2)
            dc.texto_centrado(dr, x + CARRIL / 2, 84, [nombre], FC)
        dr.line([(m + CARRIL * len(carriles), 70), (m + CARRIL * len(carriles), H - 20)], fill=dc.NEGRO, width=2)

    caja = {}
    for k, (i, c, f, t, tipo, dx) in nodos.items():
        cx = centro(c) + dx
        cy = top + f * FILA + FILA / 2
        w, h, _ = tam[k]
        caja[k] = (cx - w / 2, cy - h / 2, cx + w / 2, cy + h / 2)

    def lado(k, cual):
        x1, y1, x2, y2 = caja[k]
        return {"aba": ((x1 + x2) / 2, y2), "arr": ((x1 + x2) / 2, y1), "izq": (x1, (y1 + y2) / 2), "der": (x2, (y1 + y2) / 2)}[cual]

    # aristas
    for a in p["aristas"]:
        de, a_, etq = a[0], a[1], (a[2] if len(a) > 2 else None)
        modo = a[3] if len(a) > 3 else "auto"
        A, B = caja[de], caja[a_]
        ta, tb = nodos[de][4], nodos[a_][4]
        ax, bx = (A[0] + A[2]) / 2, (B[0] + B[2]) / 2
        if modo in ("retorno_der", "retorno_izq"):
            der = modo == "retorno_der"
            ya, yb = min(A[1], B[1]), max(A[3], B[3])
            entre = [c for c in caja.values() if c[3] >= ya and c[1] <= yb]
            xs = (max(c[2] for c in entre) + 50) if der else (min(c[0] for c in entre) - 50)
            pa = lado(de, "der" if der else "izq")
            pb = lado(a_, "der" if der else "izq")
            pts = [pa, (xs, pa[1]), (xs, pb[1]), pb]
            pe = (xs + (28 if der else -28), (pa[1] + pb[1]) / 2)
        elif abs((A[1] + A[3]) / 2 - (B[1] + B[3]) / 2) < 2:
            pa = lado(de, "der" if bx > ax else "izq")
            pb = lado(a_, "izq" if bx > ax else "der")
            pts = [pa, pb]
            pe = ((pa[0] + pb[0]) / 2, pa[1] - 20)
        elif ta == "decision" and A[0] + 30 < bx < A[2] - 30 and abs(ax - bx) >= 2:
            pts = [(bx, A[3]), (bx, B[1])]
            pe = (bx + 26, A[3] + 20)
        elif abs(ax - bx) < 2:
            pts = [lado(de, "aba"), lado(a_, "arr")]
            pe = (ax + 30, A[3] + 22)
        elif ta == "decision":
            s = lado(de, "der" if bx > ax else "izq")
            pts = [s, (bx, s[1]), lado(a_, "arr")]
            pe = (s[0] + (bx - s[0]) * 0.5, s[1] - 20)
        elif tb == "union":
            s = lado(de, "aba")
            e = lado(a_, "der" if ax > bx else "izq")
            pts = [s, (ax, e[1]), e]
            pe = None
        else:
            s = lado(de, "aba")
            e = lado(a_, "arr")
            yh = e[1] - 30
            pts = [s, (s[0], yh), (e[0], yh), e]
            pe = None
        dc.flecha(dr, pts, dc.NEGRO, 2, tipo="abierta", tam=16)
        if etq and pe:
            dc.etiqueta(dr, pe[0], pe[1], etq, FE, pad=3)

    # nodos encima
    for k, (i, c, f, t, tipo, dx) in nodos.items():
        x1, y1, x2, y2 = caja[k]
        cx, cy = (x1 + x2) / 2, (y1 + y2) / 2
        if tipo == "inicio":
            dr.ellipse([x1, y1, x2, y2], fill=(30, 30, 30))
        elif tipo == "fin":
            dr.ellipse([x1, y1, x2, y2], fill=dc.BLANCO, outline=(30, 30, 30), width=3)
            dr.ellipse([x1 + 9, y1 + 9, x2 - 9, y2 - 9], fill=(30, 30, 30))
        elif tipo == "union":
            dr.polygon([(cx, y1), (x2, cy), (cx, y2), (x1, cy)], fill=dc.GRIS_CLARO, outline=dc.NEGRO, width=2)
        elif tipo == "decision":
            e = 22
            dr.polygon([(x1, cy), (x1 + e, y1), (x2 - e, y1), (x2, cy), (x2 - e, y2), (x1 + e, y2)], fill=dc.GRIS_CLARO, outline=dc.NEGRO, width=2)
            dc.texto_bloque_centrado(dr, cx, cy, tam[k][2], F)
        else:
            dr.rounded_rectangle([x1, y1, x2, y2], radius=14, fill=dc.GRIS_CLARO, outline=dc.NEGRO, width=2)
            dc.texto_bloque_centrado(dr, cx, cy, tam[k][2], F)
    im.save(salida)


if __name__ == "__main__":
    carpeta = sys.argv[1]
    os.makedirs(carpeta, exist_ok=True)
    for p in PROCESOS:
        dibujar(p, os.path.join(carpeta, f'{p["id"]}.png'))
    print("Diagramas de procesos generados en", carpeta)
