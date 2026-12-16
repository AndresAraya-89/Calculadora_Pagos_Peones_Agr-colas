# -*- coding: utf-8 -*-
"""Primitivas de dibujo (Pillow) para los diagramas de Planilla de Campo, en estilo PlantUML / draw.io.
Las usan diagramas_c4.py, diagramas_casos_uso.py, diagrama_dominio.py y diagramas_procesos.py.
No se ejecuta el jar de PlantUML: todo se dibuja con estas funciones."""
import math
from PIL import Image, ImageDraw, ImageFont

FUENTES = "C:/Windows/Fonts/"
NEGRO = (30, 30, 30)
GRIS = (110, 110, 110)
GRIS_CLARO = (243, 243, 243)
BLANCO = (255, 255, 255)
VERDE = (23, 99, 58)          # #17633A, color del logo
VERDE_CLARO = (143, 209, 158)  # #8FD19E

_cache = {}


def fuente(tam, negrita=False, cursiva=False, mono=False):
    if mono:
        nombre = "consolab.ttf" if negrita else "consola.ttf"
    else:
        nombre = {(False, False): "arial.ttf", (True, False): "arialbd.ttf", (False, True): "ariali.ttf", (True, True): "arialbi.ttf"}[(negrita, cursiva)]
    clave = (nombre, tam)
    if clave not in _cache:
        _cache[clave] = ImageFont.truetype(FUENTES + nombre, tam)
    return _cache[clave]


def ancho_texto(dr, texto, f):
    return dr.textlength(texto, font=f)


def envolver(dr, texto, f, ancho_max):
    """Parte el texto en líneas que caben en ancho_max (respeta los \n)."""
    lineas = []
    for parrafo in texto.split("\n"):
        actual = ""
        for palabra in parrafo.split(" "):
            prueba = (actual + " " + palabra).strip()
            if ancho_texto(dr, prueba, f) <= ancho_max or not actual:
                actual = prueba
            else:
                lineas.append(actual)
                actual = palabra
        lineas.append(actual)
    return lineas


def alto_linea(f):
    a, d = f.getmetrics()
    return a + d + 2


def texto_centrado(dr, cx, y, lineas, f, color=NEGRO):
    """Escribe líneas centradas en cx desde y; devuelve la y final."""
    h = alto_linea(f)
    for ln in lineas:
        w = ancho_texto(dr, ln, f)
        dr.text((cx - w / 2, y), ln, font=f, fill=color)
        y += h
    return y


def texto_bloque_centrado(dr, cx, cy, lineas, f, color=NEGRO):
    """Centra un bloque de líneas vertical y horizontalmente en (cx, cy)."""
    h = alto_linea(f) * len(lineas)
    return texto_centrado(dr, cx, cy - h / 2, lineas, f, color)


# ───────────── líneas y flechas ─────────────
def _segmentos_punteados(p, q, guion=14, hueco=9):
    x1, y1 = p
    x2, y2 = q
    largo = math.hypot(x2 - x1, y2 - y1)
    if largo == 0:
        return []
    ux, uy = (x2 - x1) / largo, (y2 - y1) / largo
    segs, t = [], 0.0
    while t < largo:
        t2 = min(t + guion, largo)
        segs.append(((x1 + ux * t, y1 + uy * t), (x1 + ux * t2, y1 + uy * t2)))
        t = t2 + hueco
    return segs


def linea(dr, puntos, color=NEGRO, ancho=2, punteada=False, guion=14, hueco=9):
    for p, q in zip(puntos, puntos[1:]):
        if punteada:
            for a, b in _segmentos_punteados(p, q, guion, hueco):
                dr.line([a, b], fill=color, width=ancho)
        else:
            dr.line([p, q], fill=color, width=ancho)


def punta(dr, p_desde, p_hasta, tipo="abierta", color=NEGRO, tam=18, ancho=2, relleno=BLANCO):
    """Dibuja la punta en p_hasta, orientada desde p_desde.
    tipo: abierta (>), llena (▶), triangulo (△ herencia), rombo_lleno (◆ composición), rombo (◇ agregación)."""
    x1, y1 = p_desde
    x2, y2 = p_hasta
    ang = math.atan2(y2 - y1, x2 - x1)

    def rot(dx, dy):
        return (x2 + dx * math.cos(ang) - dy * math.sin(ang), y2 + dx * math.sin(ang) + dy * math.cos(ang))

    if tipo == "abierta":
        dr.line([rot(-tam, -tam * 0.5), (x2, y2), rot(-tam, tam * 0.5)], fill=color, width=ancho, joint="curve")
    elif tipo == "llena":
        dr.polygon([(x2, y2), rot(-tam, -tam * 0.45), rot(-tam, tam * 0.45)], fill=color)
    elif tipo == "triangulo":
        dr.polygon([(x2, y2), rot(-tam * 1.2, -tam * 0.65), rot(-tam * 1.2, tam * 0.65)], fill=relleno, outline=color, width=ancho)
    elif tipo in ("rombo_lleno", "rombo"):
        pts = [(x2, y2), rot(-tam * 0.9, -tam * 0.5), rot(-tam * 1.8, 0), rot(-tam * 0.9, tam * 0.5)]
        dr.polygon(pts, fill=color if tipo == "rombo_lleno" else relleno, outline=color, width=ancho)


def flecha(dr, puntos, color=NEGRO, ancho=2, punteada=False, tipo="abierta", tam=18, inicio=None):
    linea(dr, puntos, color, ancho, punteada)
    if tipo:
        punta(dr, puntos[-2], puntos[-1], tipo, color, tam, ancho)
    if inicio:
        punta(dr, puntos[1], puntos[0], inicio, color, tam, ancho)


def bezier(p0, p1, p2, p3, n=60):
    pts = []
    for i in range(n + 1):
        t = i / n
        a = (1 - t) ** 3
        b = 3 * (1 - t) ** 2 * t
        c = 3 * (1 - t) * t ** 2
        d = t ** 3
        pts.append((a * p0[0] + b * p1[0] + c * p2[0] + d * p3[0], a * p0[1] + b * p1[1] + c * p2[1] + d * p3[1]))
    return pts


def curva(dr, p0, p3, color, ancho=3, punteada=False, tipo="llena", tam=20, curv=0.35, c1=None, c2=None):
    """Flecha curva (estilo C4 / draw.io) entre p0 y p3."""
    if c1 is None or c2 is None:
        dx, dy = p3[0] - p0[0], p3[1] - p0[1]
        c1 = (p0[0] + dx * 0.1 - dy * curv * 0.5, p0[1] + dy * 0.5 + dx * curv * 0.2)
        c2 = (p3[0] - dx * 0.4, p3[1] - dy * 0.1)
    pts = bezier(p0, c1, c2, p3)
    linea(dr, pts, color, ancho, punteada, guion=16, hueco=11)
    if tipo:
        punta(dr, pts[-4], pts[-1], tipo, color, tam, ancho)
    return pts


def etiqueta(dr, cx, cy, texto, f, color=NEGRO, fondo=BLANCO, pad=6):
    """Texto centrado en (cx, cy) con fondo para que se lea encima de las líneas."""
    lineas = texto.split("\n")
    h = alto_linea(f) * len(lineas)
    w = max(ancho_texto(dr, ln, f) for ln in lineas)
    if fondo:
        dr.rectangle([cx - w / 2 - pad, cy - h / 2 - pad / 2, cx + w / 2 + pad, cy + h / 2 + pad / 2], fill=fondo)
    texto_centrado(dr, cx, cy - h / 2, lineas, f, color)


# ───────────── figuras UML ─────────────
def actor(dr, cx, y, nombre, f, estereotipo=None, fe=None, color=NEGRO, escala=1.0):
    """Monigote de actor UML; y es la parte de arriba de la cabeza. Devuelve (cx, y_centro_cuerpo)."""
    s = escala
    if estereotipo:
        etq = f"«{estereotipo}»"
        fe = fe or f
        dr.text((cx - ancho_texto(dr, etq, fe) / 2, y - alto_linea(fe) - 6), etq, font=fe, fill=color)
    r = 16 * s
    dr.ellipse([cx - r, y, cx + r, y + 2 * r], outline=color, width=3, fill=(250, 250, 250))
    cuello = y + 2 * r
    cadera = cuello + 44 * s
    dr.line([(cx, cuello), (cx, cadera)], fill=color, width=3)
    dr.line([(cx - 30 * s, cuello + 16 * s), (cx + 30 * s, cuello + 16 * s)], fill=color, width=3)
    dr.line([(cx, cadera), (cx - 24 * s, cadera + 38 * s)], fill=color, width=3)
    dr.line([(cx, cadera), (cx + 24 * s, cadera + 38 * s)], fill=color, width=3)
    lineas = nombre.split("\n")
    yt = cadera + 44 * s
    w = max(ancho_texto(dr, ln, f) for ln in lineas)
    dr.rectangle([cx - w / 2 - 4, yt - 2, cx + w / 2 + 4, yt + alto_linea(f) * len(lineas) + 2], fill=BLANCO)
    texto_centrado(dr, cx, yt, lineas, f, color)
    return (cx, cuello + 20 * s)


def elipse(dr, cx, cy, texto, f, ancho_max=380, fondo=GRIS_CLARO, borde=NEGRO, grosor=2, min_w=200):
    lineas = envolver(dr, texto, f, ancho_max)
    w = max(max(ancho_texto(dr, ln, f) for ln in lineas) + 70, min_w)
    h = alto_linea(f) * len(lineas) + 34
    caja = [cx - w / 2, cy - h / 2, cx + w / 2, cy + h / 2]
    dr.ellipse(caja, fill=fondo, outline=borde, width=grosor)
    texto_bloque_centrado(dr, cx, cy, lineas, f)
    return caja


def punto_en_elipse(caja, hacia):
    """Punto del borde de la elipse en dirección al punto 'hacia'."""
    cx, cy = (caja[0] + caja[2]) / 2, (caja[1] + caja[3]) / 2
    a, b = (caja[2] - caja[0]) / 2, (caja[3] - caja[1]) / 2
    ang = math.atan2(hacia[1] - cy, hacia[0] - cx)
    t = math.atan2(a * math.sin(ang), b * math.cos(ang))
    return (cx + a * math.cos(t), cy + b * math.sin(t))


def caja_redondeada(dr, caja, fondo=GRIS_CLARO, borde=NEGRO, radio=16, grosor=2, punteada=False):
    if punteada:
        x1, y1, x2, y2 = caja
        dr.rounded_rectangle(caja, radius=radio, fill=fondo)
        linea(dr, [(x1 + radio, y1), (x2 - radio, y1)], borde, grosor, True)
        linea(dr, [(x1 + radio, y2), (x2 - radio, y2)], borde, grosor, True)
        linea(dr, [(x1, y1 + radio), (x1, y2 - radio)], borde, grosor, True)
        linea(dr, [(x2, y1 + radio), (x2, y2 - radio)], borde, grosor, True)
        for (ax, ay, s) in [(x1, y1, 180), (x2 - 2 * radio, y1, 270), (x2 - 2 * radio, y2 - 2 * radio, 0), (x1, y2 - 2 * radio, 90)]:
            dr.arc([ax, ay, ax + 2 * radio, ay + 2 * radio], s, s + 90, fill=borde, width=grosor)
    else:
        dr.rounded_rectangle(caja, radius=radio, fill=fondo, outline=borde, width=grosor)


def clase_uml(dr, x, y, titulo, atributos, metodos, f, ft, ancho=None, fondo=BLANCO, cabeza=(235, 235, 235)):
    """Caja de clase UML: título en negrita, atributos y métodos. Devuelve [x1, y1, x2, y2]."""
    pad = 10
    hl = alto_linea(f)
    w = ancho or int(max([ancho_texto(dr, titulo, ft)] + [ancho_texto(dr, a, f) for a in atributos + (metodos or [])]) + 2 * pad + 6)
    h_t = alto_linea(ft) + 14
    h_a = hl * max(len(atributos), 1) + 12
    h_m = hl * max(len(metodos), 1) + 12 if metodos is not None else 0
    caja = [x, y, x + w, y + h_t + h_a + h_m]
    dr.rectangle(caja, fill=fondo, outline=NEGRO, width=2)
    dr.rectangle([x, y, x + w, y + h_t], fill=cabeza, outline=NEGRO, width=2)
    texto_centrado(dr, x + w / 2, y + 7, [titulo], ft)
    yy = y + h_t + 6
    for a in atributos:
        dr.text((x + pad, yy), a, font=f, fill=NEGRO)
        yy += hl
    if metodos is not None:
        ym = y + h_t + h_a
        dr.line([(x, ym), (x + w, ym)], fill=NEGRO, width=2)
        yy = ym + 6
        for m in metodos:
            dr.text((x + pad, yy), m, font=f, fill=NEGRO)
            yy += hl
    return caja


# ───────────── íconos estilo C4 / draw.io ─────────────
def icono_persona(dr, cx, cy, s=1.0, color=(40, 48, 60)):
    dr.ellipse([cx - 22 * s, cy - 46 * s, cx + 22 * s, cy - 2 * s], outline=color, width=int(6 * s))
    dr.arc([cx - 50 * s, cy + 6 * s, cx + 50 * s, cy + 100 * s], 180, 360, fill=color, width=int(6 * s))
    dr.line([(cx - 50 * s, cy + 52 * s), (cx + 50 * s, cy + 52 * s)], fill=color, width=int(6 * s))


def icono_celular(dr, cx, cy, s=1.0, color=VERDE, letra=None, f=None):
    dr.rounded_rectangle([cx - 34 * s, cy - 56 * s, cx + 34 * s, cy + 56 * s], radius=10 * s, fill=color)
    dr.rounded_rectangle([cx - 26 * s, cy - 44 * s, cx + 26 * s, cy + 36 * s], radius=4 * s, fill=BLANCO)
    dr.ellipse([cx - 5 * s, cy + 41 * s, cx + 5 * s, cy + 51 * s], fill=BLANCO)
    # sol sobre los lomillos (logo simplificado)
    dr.ellipse([cx - 12 * s, cy - 34 * s, cx + 12 * s, cy - 10 * s], fill=(242, 183, 5))
    for k in range(3):
        yy = cy - 2 * s + k * 11 * s
        dr.arc([cx - 24 * s, yy, cx + 24 * s, yy + 22 * s], 180, 360, fill=color, width=int(4 * s))


def icono_cilindro(dr, cx, cy, s=1.0, color=(31, 95, 194), claro=(92, 156, 240)):
    w, h, e = 50 * s, 66 * s, 14 * s
    dr.rectangle([cx - w, cy - h / 2, cx + w, cy + h / 2], fill=color)
    dr.ellipse([cx - w, cy + h / 2 - e, cx + w, cy + h / 2 + e], fill=color)
    for k in (-0.17, 0.17):
        dr.arc([cx - w, cy + k * h * 2 - e, cx + w, cy + k * h * 2 + e], 0, 180, fill=BLANCO, width=int(3 * s))
    dr.ellipse([cx - w, cy - h / 2 - e, cx + w, cy - h / 2 + e], fill=claro, outline=color, width=int(2 * s))


def icono_compartir(dr, cx, cy, s=1.0, color=(84, 98, 122)):
    a, b, c = (cx - 32 * s, cy), (cx + 30 * s, cy - 32 * s), (cx + 30 * s, cy + 32 * s)
    dr.line([a, b], fill=color, width=int(9 * s))
    dr.line([a, c], fill=color, width=int(9 * s))
    for p in (a, b, c):
        dr.ellipse([p[0] - 18 * s, p[1] - 18 * s, p[0] + 18 * s, p[1] + 18 * s], fill=color)


def icono_whatsapp(dr, cx, cy, s=1.0):
    g = (37, 211, 102)
    dr.ellipse([cx - 50 * s, cy - 50 * s, cx + 50 * s, cy + 50 * s], fill=g)
    dr.ellipse([cx - 32 * s, cy - 28 * s, cx + 32 * s, cy + 26 * s], fill=BLANCO)
    dr.polygon([(cx - 26 * s, cy + 10 * s), (cx - 34 * s, cy + 34 * s), (cx - 8 * s, cy + 22 * s)], fill=BLANCO)
    for k in (-14, 0, 14):
        dr.ellipse([cx + k * s - 5 * s, cy - 6 * s, cx + k * s + 5 * s, cy + 4 * s], fill=g)


def icono_drive(dr, cx, cy, s=1.0):
    # triángulo de tres colores
    amarillo, verde, azul = (255, 186, 0), (15, 157, 88), (66, 133, 244)
    t = 54 * s
    dr.polygon([(cx - 10 * s, cy - t), (cx + 14 * s, cy - t), (cx + 54 * s, cy + 22 * s), (cx + 30 * s, cy + 22 * s)], fill=amarillo)
    dr.polygon([(cx - 10 * s, cy - t), (cx + 14 * s, cy - t), (cx - 30 * s, cy + 30 * s), (cx - 54 * s, cy - 10 * s)], fill=verde)
    dr.polygon([(cx - 40 * s, cy + 22 * s), (cx + 54 * s, cy + 22 * s), (cx + 40 * s, cy + 46 * s), (cx - 54 * s, cy + 46 * s)], fill=azul)


def icono_archivo(dr, cx, cy, s=1.0, color=(15, 122, 98), texto=".kt", f=None):
    w, h, d = 36 * s, 46 * s, 16 * s
    dr.polygon([(cx - w, cy - h), (cx + w - d, cy - h), (cx + w, cy - h + d), (cx + w, cy + h), (cx - w, cy + h)], fill=color)
    dr.polygon([(cx + w - d, cy - h), (cx + w, cy - h + d), (cx + w - d, cy - h + d)], fill=(200, 230, 220))
    if f:
        tw = ancho_texto(dr, texto, f)
        dr.text((cx - tw / 2, cy - 2 * s), texto, font=f, fill=BLANCO)


def icono_pantalla(dr, cx, cy, s=1.0, color=(31, 95, 194)):
    dr.rounded_rectangle([cx - 46 * s, cy - 36 * s, cx + 46 * s, cy + 36 * s], radius=6 * s, fill=color)
    dr.rectangle([cx - 38 * s, cy - 22 * s, cx + 38 * s, cy + 28 * s], fill=(228, 232, 252))
    dr.rectangle([cx - 32 * s, cy - 14 * s, cx - 6 * s, cy + 20 * s], fill=(171, 150, 235))
    for k in range(3):
        dr.rectangle([cx + 2 * s, cy - 12 * s + k * 12 * s, cx + 32 * s, cy - 6 * s + k * 12 * s], fill=(150, 130, 220))


def icono_capas(dr, cx, cy, s=1.0, color=(123, 79, 214)):
    for k in (-1, 0, 1):
        dr.rounded_rectangle([cx - 36 * s, cy + k * 26 * s - 10 * s, cx + 36 * s, cy + k * 26 * s + 10 * s], radius=10 * s, fill=color)


def icono_pdf(dr, cx, cy, s=1.0, f=None):
    icono_archivo(dr, cx, cy, s, (192, 57, 43), "PDF", f)


def icono_check(dr, cx, cy, s=1.0):
    dr.ellipse([cx - 42 * s, cy - 42 * s, cx + 42 * s, cy + 42 * s], fill=(40, 167, 69))
    dr.line([(cx - 20 * s, cy), (cx - 5 * s, cy + 16 * s), (cx + 22 * s, cy - 14 * s)], fill=BLANCO, width=int(10 * s), joint="curve")


def icono_nube(dr, cx, cy, s=1.0, color=(120, 130, 150)):
    for (dx, dy, r) in [(-30, 8, 26), (0, -8, 34), (30, 6, 26)]:
        dr.ellipse([cx + (dx - r) * s, cy + (dy - r) * s, cx + (dx + r) * s, cy + (dy + r) * s], fill=color)
    dr.rectangle([cx - 30 * s, cy + 6 * s, cx + 30 * s, cy + 32 * s], fill=color)


def icono_candado(dr, cx, cy, s=1.0, color=(91, 74, 158)):
    dr.arc([cx - 24 * s, cy - 50 * s, cx + 24 * s, cy + 2 * s], 180, 360, fill=color, width=int(9 * s))
    dr.line([(cx - 24 * s, cy - 24 * s), (cx - 24 * s, cy - 6 * s)], fill=color, width=int(9 * s))
    dr.line([(cx + 24 * s, cy - 24 * s), (cx + 24 * s, cy - 6 * s)], fill=color, width=int(9 * s))
    dr.rounded_rectangle([cx - 38 * s, cy - 8 * s, cx + 38 * s, cy + 44 * s], radius=8 * s, fill=color)
    dr.ellipse([cx - 7 * s, cy + 8 * s, cx + 7 * s, cy + 22 * s], fill=BLANCO)


def icono_engranaje(dr, cx, cy, s=1.0, color=(84, 98, 122)):
    for k in range(8):
        a = k * math.pi / 4
        x, y = cx + math.cos(a) * 38 * s, cy + math.sin(a) * 38 * s
        dr.ellipse([x - 11 * s, y - 11 * s, x + 11 * s, y + 11 * s], fill=color)
    dr.ellipse([cx - 36 * s, cy - 36 * s, cx + 36 * s, cy + 36 * s], fill=color)
    dr.ellipse([cx - 14 * s, cy - 14 * s, cx + 14 * s, cy + 14 * s], fill=BLANCO)


def nuevo(w, h):
    im = Image.new("RGB", (w, h), BLANCO)
    return im, ImageDraw.Draw(im)
