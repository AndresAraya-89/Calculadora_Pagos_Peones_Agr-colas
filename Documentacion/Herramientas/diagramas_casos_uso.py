# -*- coding: utf-8 -*-
"""Dibuja los diagramas de casos de uso de Planilla de Campo (estilo PlantUML) a partir de datos_casos_uso.py.
Uso: python diagramas_casos_uso.py <carpeta de salida>
Genera CU-00_General.png y un CU-xx.png por caso."""
import os
import sys
import dibujo_comun as dc
from datos_casos_uso import CASOS, SISTEMAS, SOCIO, ADMIN, TRAB, enlaces

SALIDA = sys.argv[1]
os.makedirs(SALIDA, exist_ok=True)
F = dc.fuente(26)
FT = dc.fuente(30, negrita=True)
FS = dc.fuente(22, cursiva=True)
FA = dc.fuente(28)


def nombre_actor(a):
    return {SOCIO: "Socio\n(administrador de campo)", ADMIN: "Administrador general"}.get(a, a)


def general():
    n = len(CASOS)
    paso = 118
    top = 150
    H = top + n * paso + 140
    W = 2700
    im, dr = dc.nuevo(W, H)
    bx1, bx2 = 560, 1760
    dr.rounded_rectangle([bx1, 50, bx2, H - 50], radius=10, outline=dc.NEGRO, width=3, fill=dc.BLANCO)
    dc.texto_centrado(dr, (bx1 + bx2) / 2, 66, ["Planilla de Campo - Aplicación Android (sin internet)"], FT)
    cx = (bx1 + bx2) / 2
    cajas = {}
    for i, c in enumerate(CASOS):
        cy = top + 30 + i * paso
        cajas[c["id"]] = dc.elipse(dr, cx, cy, f'{c["id"]} {c["nombre"]}', F, ancho_max=900, min_w=420)

    # actores
    y_socio = top + n * paso * 0.30
    y_admin = top + n * paso * 0.74
    p_socio = dc.actor(dr, 230, y_socio, nombre_actor(SOCIO), FA)
    p_admin = dc.actor(dr, 230, y_admin, nombre_actor(ADMIN), FA)
    # herencia: el administrador general es un socio con funciones extra
    dc.flecha(dr, [(230, y_admin - 20), (230, y_socio + 210)], dc.NEGRO, 3, tipo="triangulo", tam=24)
    der = {}
    xs = 2420
    orden = [TRAB] + SISTEMAS
    for k, a in enumerate(orden):
        y = top + 120 + k * (n * paso - 200) / (len(orden) - 1)
        der[a] = dc.actor(dr, xs, y, a, FA, estereotipo=None if a == TRAB else "sistema", fe=FS)

    lineas_izq = []
    for c in CASOS:
        caja = cajas[c["id"]]
        prin = p_admin if c["actor"] == ADMIN else p_socio
        lineas_izq.append((prin, caja))
        if SOCIO in c["otros"] and c["actor"] != SOCIO:
            lineas_izq.append((p_socio, caja))
    for (p, caja) in lineas_izq:
        q = dc.punto_en_elipse(caja, (p[0] + 34, p[1] - 4))
        dr.line([(p[0] + 34, p[1] - 4), q], fill=dc.NEGRO, width=2)
    for c in CASOS:
        caja = cajas[c["id"]]
        destinos = list(dict.fromkeys(c["sec"] + ([TRAB] if TRAB in c["otros"] else [])))
        for a in destinos:
            t = (der[a][0] - 46, der[a][1])
            s = dc.punto_en_elipse(caja, t)
            dc.flecha(dr, [s, t], (90, 90, 90), 2, punteada=True, tipo="abierta", tam=16)
    # se redibujan encima para que las líneas no tapen los textos
    for i, c in enumerate(CASOS):
        dc.elipse(dr, cx, top + 30 + i * paso, f'{c["id"]} {c["nombre"]}', F, ancho_max=900, min_w=420)
    dc.actor(dr, 230, y_socio, nombre_actor(SOCIO), FA)
    dc.actor(dr, 230, y_admin, nombre_actor(ADMIN), FA)
    for k, a in enumerate(orden):
        y = top + 120 + k * (n * paso - 200) / (len(orden) - 1)
        dc.actor(dr, xs, y, a, FA, estereotipo=None if a == TRAB else "sistema", fe=FS)
    im.save(os.path.join(SALIDA, "CU-00_General.png"))


def caso(c):
    inc = c["incluye"]
    n = len(inc)
    paso = 150
    n_sis = len(set(a for _, a in enlaces(c)))
    alto_box = max(n * paso + 170, 760, n_sis * 290 + 120)
    H = alto_box + 120
    W = 2500
    im, dr = dc.nuevo(W, H)
    bx1, bx2, by1 = 400, 1960, 50
    dr.rounded_rectangle([bx1, by1, bx2, by1 + alto_box], radius=10, outline=dc.NEGRO, width=3, fill=dc.BLANCO)
    dc.texto_centrado(dr, (bx1 + bx2) / 2, by1 + 16, [f'Planilla de Campo - {c["nombre"]}'], FT)
    y0 = by1 + 60 + (alto_box - 60 - n * paso) / 2
    ys = [y0 + paso / 2 + i * paso for i in range(n)]
    cy_main = (ys[0] + ys[-1]) / 2 if n else by1 + alto_box / 2
    main = dc.elipse(dr, 760, cy_main, c["nombre"], FA, ancho_max=420, min_w=320, fondo=(232, 240, 235))
    cajas = []
    for i, (texto, tipo) in enumerate(inc):
        caja = dc.elipse(dr, 1520, ys[i], texto, F, ancho_max=470, min_w=330)
        cajas.append(caja)
        cen = ((caja[0] + caja[2]) / 2, (caja[1] + caja[3]) / 2)
        a = dc.punto_en_elipse(main, cen)
        b = dc.punto_en_elipse(caja, ((main[0] + main[2]) / 2, (main[1] + main[3]) / 2))
        if tipo == "include":
            dc.flecha(dr, [a, b], dc.NEGRO, 2, punteada=True, tipo="abierta", tam=18)
        else:
            dc.flecha(dr, [b, a], dc.NEGRO, 2, punteada=True, tipo="abierta", tam=18)
        mx, my = a[0] + (b[0] - a[0]) * 0.55, a[1] + (b[1] - a[1]) * 0.55
        dc.etiqueta(dr, mx, my - 4, f"«{tipo}»", dc.fuente(22))

    # actores de la izquierda (principal y otros humanos)
    izq = [c["actor"]] + [o for o in c["otros"]]
    hs = alto_box / (len(izq) + 1)
    for k, a in enumerate(izq):
        y = by1 + hs * (k + 1) - 90
        p = dc.actor(dr, 200, y, nombre_actor(a), FA)
        q = dc.punto_en_elipse(main, (p[0] + 40, p[1]))
        if a == TRAB:
            dc.flecha(dr, [q, (p[0] + 44, p[1])], (90, 90, 90), 2, punteada=True, tipo="abierta", tam=16)
        else:
            dc.flecha(dr, [(p[0] + 44, p[1]), q], dc.NEGRO, 2, tipo="abierta", tam=18)

    # actores de sistema a la derecha
    sistemas = list(dict.fromkeys(a for _, a in enlaces(c)))
    hs = alto_box / (len(sistemas) + 1)
    pos = {}
    for k, a in enumerate(sistemas):
        y = by1 + hs * (k + 1) - 70
        pos[a] = dc.actor(dr, 2230, y, a, FA, estereotipo="sistema", fe=FS)
    for idx, a in enlaces(c):
        caja = main if idx == -1 else cajas[idx]
        t = (pos[a][0] - 46, pos[a][1])
        s = dc.punto_en_elipse(caja, t) if idx != -1 else (main[2], (main[1] + main[3]) / 2)
        if idx == -1:
            # desde el caso principal: por encima de los incluidos
            s = ((main[0] + main[2]) / 2, main[1])
            dc.flecha(dr, [s, (s[0], by1 + 80), (bx2 - 20, by1 + 80), t], (90, 90, 90), 2, punteada=True, tipo="abierta", tam=16)
        else:
            dc.flecha(dr, [s, t], (90, 90, 90), 2, punteada=True, tipo="abierta", tam=16)
    im.save(os.path.join(SALIDA, f'{c["id"]}.png'))


if __name__ == "__main__":
    general()
    for c in CASOS:
        caso(c)
    print("Diagramas de casos de uso generados en", SALIDA)
