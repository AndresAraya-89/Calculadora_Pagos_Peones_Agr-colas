# Diagrama entidad-relación de la base de datos de Planilla de Campo (BD versión 1, ERS Apéndice C).
# Lee el SQL de generar_ers.py (una sola fuente de verdad) y dibuja con Pillow, al estilo de Calculos_Ventas.
# Uso: python diagrama_bd.py <generar_ers.py> <salida.png>
import re, io, sys, sqlite3
from PIL import Image, ImageDraw, ImageFont

ORIGEN, SALIDA = sys.argv[1], sys.argv[2]
texto = io.open(ORIGEN, encoding="utf-8").read()
sql = "\n".join(b for b in re.findall(r'CODIGO\("""(.*?)"""', texto, re.S) if "CREATE TABLE" in b)
db = sqlite3.connect(":memory:"); db.executescript(sql)
version_ers = re.search(r'"Versión: ([\d.]+)"', texto).group(1)

def fuente(n, s): return ImageFont.truetype("C:/Windows/Fonts/" + n, s)
F = {"t": fuente("arialbd.ttf", 34), "h": fuente("arialbd.ttf", 21), "hs": fuente("ariali.ttf", 16), "c": fuente("arial.ttf", 18), "cb": fuente("arialbd.ttf", 18),
     "k": fuente("arialbd.ttf", 17), "n": fuente("arial.ttf", 15), "l": fuente("ariali.ttf", 17), "nota": fuente("arial.ttf", 17), "notab": fuente("arialbd.ttf", 19), "zona": fuente("arialbd.ttf", 22)}
AZUL, VERDE, MORADO = "#1F5FC2", "#0F7A62", "#5B4A9E"
LINEA, GRIS, BORDE = "#333333", "#555555", "#3A3A3A"
FILA_ALT = {AZUL: "#EAF1FC", VERDE: "#E3F3EE", MORADO: "#EFECF8"}
HDR, ROW = 44, 33

# Restricciones resumidas (lo demás sale del SQL)
def resumen(tabla, col, decl, fks):
    d = " ".join(decl.split())
    r = []
    if "PRIMARY KEY AUTOINCREMENT" in d: r.append("AUTOINCREMENT")
    elif "CHECK (id = 1)" in d: return "CHECK (id = 1) · una fila"
    if "NOT NULL" in d and "PRIMARY KEY" not in d: r.append("NOT NULL")
    if re.search(r"\bUNIQUE\b", d): r.append("UNIQUE")
    if "COLLATE NOCASE" in d: r.append("sin mayúsc.")
    m = re.search(r"DEFAULT ('?[\w ]+'?)", d)
    if m: r.append("DEFAULT " + m.group(1))
    if col in fks:
        t, accion = fks[col]; r.append("→ " + t + ".id" + (" " + accion if accion not in ("NO ACTION", "") else ""))
    m = re.search(r"CHECK \((.*)\)", d)
    if m and "→" not in " ".join(r):
        c = m.group(1)
        if re.search(r"IN \(0, 1\)", c): r.append("0/1")
        elif " IN (" in c: r.append(re.search(r"IN \((.*?)\)", c).group(1).replace("'", ""))
        elif "length(telefono)" in c: r.append("8 dígitos")
        elif "<= 16" in c: r.append("0 < h ≤ 16")
        elif "* 2" in c: r.append("medias horas")
        elif "length(nota)" in c: r.append("máx. 200")
        elif "hasta >= desde" in c: r.append("≥ desde")
        else: r.append("CHECK")
    return " ".join(r)

TABLAS = {}
for (nombre,) in db.execute("select name from sqlite_master where type='table' and name not like 'sqlite_%'"):
    ddl = db.execute("select sql from sqlite_master where name=?", (nombre,)).fetchone()[0]
    fks = {r[3]: (r[2], r[6]) for r in db.execute(f"pragma foreign_key_list({nombre})")}
    pk = {r[1] for r in db.execute(f"pragma table_info({nombre})") if r[5]}
    cols = []
    for cid, col, tipo, notnull, dflt, espk in db.execute(f"pragma table_info({nombre})"):
        decl = re.search(r"\n\s+" + col + r" (.*?),?\n", ddl).group(1)
        cols.append(((("PK " if col in pk else "") + ("FK" if col in fks else "")).strip(), col, tipo, resumen(nombre, col, decl, fks)))
    TABLAS[nombre] = cols

# Posición, ancho, color y subtítulo de cada tabla
X1, X2, X3, X4, X5 = 70, 990, 1930, 2890, 3830
POS = {
    "usuarios": (X1, 150, 800, MORADO, "Cuentas incluidas en la app"),
    "bitacora": (X1, 700, 800, MORADO, "No se edita ni se borra"),
    "respaldos": (X1, 1010, 800, MORADO, "Copias de seguridad hechas"),
    "dispositivo": (X1, 1400, 800, MORADO, "El celular · 1 fila"),
    "seguridad": (X1, 1690, 800, MORADO, "Código de recuperación · 1 fila"),
    "tarifas": (X2, 150, 830, AZUL, "Historial; una usada no cambia"),
    "trabajadores": (X2, 810, 830, AZUL, "Peones"),
    "comprobantes": (X2, 1180, 830, VERDE, "Pagos; solo se anulan (RN-40)"),
    "jornadas": (X3, 150, 860, VERDE, "Una por trabajador y día"),
    "resultados_jornada": (X3, 690, 860, VERDE, "Lo calculado · 1:1"),
    "comprobante_jornadas": (X3, 1290, 860, VERDE, "Copia de lo pagado (RN-40)"),
    "lotes": (X4, 150, 800, AZUL, "Cada siembra de un cultivo"),
    "labores": (X4, 560, 800, VERDE, "Lote + actividad + horas"),
    "cultivos": (X5, 150, 760, AZUL, "Especie · UUID fijos"),
    "cultivo_actividades": (X5, 500, 760, AZUL, "Actividades propias"),
    "actividades": (X5, 760, 760, AZUL, "Catálogo compartido"),
    "grupos_actividad": (X5, 1150, 760, AZUL, "8 grupos en orden"),
}
assert set(POS) == set(TABLAS), set(TABLAS) ^ set(POS)
def caja(t): x, y, w, *_ = POS[t]; return x, y, w, HDR + ROW * len(TABLAS[t])
def fila_y(t, col): x, y, w, h = caja(t); i = [c[1] for c in TABLAS[t]].index(col); return y + HDR + ROW * i + ROW // 2

W, H = 4660, 2060
img = Image.new("RGB", (W, H), "white"); d = ImageDraw.Draw(img)
d.text((W // 2, 50), f"Diagrama entidad-relación · Planilla de Campo · base de datos versión 1 (ERS {version_ers})", font=F["t"], fill="#111111", anchor="mm")

# ── Relaciones (debajo de las tablas) ──
def marca(p, direc, tipo):
    """Dibuja la marca de pata de gallo en el punto p; direc = hacia dónde sale la línea de la tabla (+1 derecha, -1 izquierda, 'u' arriba, 'd' abajo)."""
    x, y = p
    if direc in (1, -1):
        s = direc; v = lambda dx, dy: (x + s * dx, y + dy)
    else:
        s = 1 if direc == "d" else -1; v = lambda dx, dy: (x + dy, y + s * dx)
    if tipo in ("uno", "cero_uno"):
        d.line([v(12, -11), v(12, 11)], fill=LINEA, width=3)
        if tipo == "uno": d.line([v(20, -11), v(20, 11)], fill=LINEA, width=3)
        else:
            cx, cy = v(26, 0); d.ellipse((cx - 7, cy - 7, cx + 7, cy + 7), outline=LINEA, width=3, fill="white")
    else:
        for dy in (-12, 0, 12): d.line([v(0, dy), v(18, 0)], fill=LINEA, width=3)
        if tipo == "muchos": d.line([v(24, -11), v(24, 11)], fill=LINEA, width=3)
        else:
            cx, cy = v(30, 0); d.ellipse((cx - 7, cy - 7, cx + 7, cy + 7), outline=LINEA, width=3, fill="white")
ETIQUETAS = []
def rel(puntos, ini, fin, etiqueta=None, pos_et=None, punteada=False):
    for a, b in zip(puntos, puntos[1:]):
        if punteada:
            import math
            n = int(math.dist(a, b) // 14)
            for k in range(0, n, 2):
                p0 = (a[0] + (b[0] - a[0]) * k / n, a[1] + (b[1] - a[1]) * k / n); p1 = (a[0] + (b[0] - a[0]) * (k + 1) / n, a[1] + (b[1] - a[1]) * (k + 1) / n)
                d.line([p0, p1], fill=LINEA, width=2)
        else: d.line([a, b], fill=LINEA, width=2)
    def dirr(p, q): return (1 if q[0] > p[0] else -1) if p[1] == q[1] else ("d" if q[1] > p[1] else "u")
    marca(puntos[0], dirr(puntos[0], puntos[1]), ini[0]); marca(puntos[-1], dirr(puntos[-1], puntos[-2]), fin[0])
    if etiqueta: ETIQUETAS.append((pos_et, etiqueta))
def der(t): x, y, w, h = caja(t); return x + w
def izq(t): return caja(t)[0]
def arriba(t): return caja(t)[1]
def abajo(t): x, y, w, h = caja(t); return y + h

# Catálogos
yl = fila_y("lotes", "cultivo_id"); yc0 = fila_y("cultivos", "id"); gx5 = izq("cultivos") - 45
rel([(der("lotes"), yl), (gx5, yl), (gx5, yc0), (izq("cultivos"), yc0)], ("muchos_cero",), ("uno",), "N : 1", (der("lotes") + 14, (yl + yc0) // 2 - 12))
x = izq("cultivos") + 200; rel([(x, arriba("cultivo_actividades")), (x, abajo("cultivos"))], ("muchos_cero",), ("uno",), "1 : N", (x + 14, abajo("cultivos") + 24))
x2 = izq("cultivos") + 200; rel([(x2, abajo("cultivo_actividades")), (x2, arriba("actividades"))], ("muchos_cero",), ("uno",), "N : 1", (x2 + 14, abajo("cultivo_actividades") + 22))
x3 = izq("cultivos") + 200; rel([(x3, abajo("actividades")), (x3, arriba("grupos_actividad"))], ("muchos",), ("uno",), "N : 1", (x3 + 14, abajo("actividades") + 26))
# Labores
xl = izq("labores") + 400; rel([(xl, arriba("labores")), (xl, abajo("lotes"))], ("muchos_cero",), ("uno",), "N : 1", (xl + 14, abajo("lotes") + 22))
y2 = fila_y("labores", "actividad_id"); ya = fila_y("actividades", "id")
rel([(der("labores"), y2), (gx5, y2), (gx5, ya), (izq("actividades"), ya)], ("muchos_cero",), ("uno",), "N : 1", (der("labores") + 14, (y2 + ya) // 2 - 12))
y3 = fila_y("labores", "jornada_id"); gx = izq("labores") - 45
rel([(izq("labores"), y3), (gx, y3), (gx, fila_y("jornadas", "id")), (der("jornadas"), fila_y("jornadas", "id"))], ("muchos",), ("uno",), "1 : N  CASCADE", (gx + 12, abajo("lotes") + 50))
# Jornadas
xr = izq("jornadas") + 300; rel([(xr, arriba("resultados_jornada")), (xr, abajo("jornadas"))], ("uno",), ("uno",), "1 : 1  CASCADE", (xr + 14, abajo("jornadas") + 26))
gc = der("comprobante_jornadas") + 22; yc = fila_y("comprobante_jornadas", "jornada_id")
rel([(der("comprobante_jornadas"), yc), (gc, yc), (gc, fila_y("jornadas", "uuid")), (der("jornadas"), fila_y("jornadas", "uuid"))], ("muchos_cero",), ("cero_uno",), "0..1 : N  SET NULL", (gc + 10, yc - 40), punteada=True)
g2 = izq("jornadas") - 50
rel([(izq("jornadas"), fila_y("jornadas", "trabajador_id")), (g2, fila_y("jornadas", "trabajador_id")), (g2, fila_y("trabajadores", "id")), (der("trabajadores"), fila_y("trabajadores", "id"))], ("muchos_cero",), ("uno",), "N : 1", (g2 + 8, fila_y("trabajadores", "id") - 32))
g3 = izq("jornadas") - 30
rel([(izq("jornadas"), fila_y("jornadas", "tarifa_id")), (der("tarifas"), fila_y("jornadas", "tarifa_id"))], ("muchos_cero",), ("uno",), "N : 1", (der("tarifas") + 12, fila_y("jornadas", "tarifa_id") - 30))
# Pagos
xc = izq("comprobantes") + 300; rel([(xc, arriba("comprobantes")), (xc, abajo("trabajadores"))], ("muchos_cero",), ("uno",), "N : 1", (xc + 14, abajo("trabajadores") + 18))
yk = fila_y("comprobante_jornadas", "comprobante_id")
rel([(izq("comprobante_jornadas"), yk), (izq("comprobante_jornadas") - 40, yk), (izq("comprobante_jornadas") - 40, fila_y("comprobantes", "id")), (der("comprobantes"), fila_y("comprobantes", "id"))], ("muchos",), ("uno",), "1 : N", (der("comprobantes") + 10, fila_y("comprobantes", "id") - 32))
# Usuarios (bus a la derecha de usuarios)
bus = der("usuarios") + 45; yu = fila_y("usuarios", "id")
d.line([(der("usuarios"), yu), (bus, yu)], fill=LINEA, width=2); marca((der("usuarios"), yu), 1, "uno")
d.line([(bus, yt0 := fila_y("usuarios", "id")), (bus, fila_y("dispositivo", "dueno_id"))], fill=LINEA, width=2)
def a_usuarios(t, col, tipo, et=None):
    yy = fila_y(t, col)
    if izq(t) > bus: d.line([(bus, yy), (izq(t), yy)], fill=LINEA, width=2); marca((izq(t), yy), -1, tipo)
    else: d.line([(der(t), yy), (bus, yy)], fill=LINEA, width=2); marca((der(t), yy), 1, tipo)
    if et: d.text((min(izq(t), bus) + (8 if izq(t) > bus else -150), yy - 26), et, font=F["l"], fill="#222222")
a_usuarios("tarifas", "creada_por", "muchos_cero")
a_usuarios("comprobantes", "pagado_por", "muchos_cero"); a_usuarios("comprobantes", "anulado_por", "muchos_cero")
a_usuarios("bitacora", "usuario_id", "muchos_cero"); a_usuarios("respaldos", "generado_por", "muchos_cero"); a_usuarios("dispositivo", "dueno_id", "cero_uno")
# a jornadas: por arriba
yt = 122; xj1 = izq("jornadas") + 560
d.line([(bus, fila_y("usuarios", "id")), (bus, yt), (xj1, yt), (xj1, arriba("jornadas"))], fill=LINEA, width=2); marca((xj1, arriba("jornadas")), "u", "muchos_cero")
d.text((xj1 + 12, yt - 4), "registrada_por, modificada_por → usuarios.id", font=F["l"], fill="#222222")
# ── Tablas ──
for t, cols in TABLAS.items():
    x, y, w, h = caja(t); color, sub = POS[t][3], POS[t][4]
    d.rectangle((x, y, x + w, y + h), fill="white", outline=BORDE, width=2)
    d.rectangle((x, y, x + w, y + HDR), fill=color)
    d.text((x + 14, y + HDR // 2), t, font=F["h"], fill="white", anchor="lm")
    d.text((x + w - 12, y + HDR // 2), sub, font=F["hs"], fill="white", anchor="rm")
    for i, (clave, col, tipo, nota) in enumerate(cols):
        yy = y + HDR + ROW * i
        if i % 2: d.rectangle((x + 2, yy, x + w - 2, yy + ROW), fill=FILA_ALT[color])
        cy = yy + ROW // 2
        if clave: d.text((x + 12, cy), clave, font=F["k"], fill=color, anchor="lm")
        d.text((x + 82, cy), col, font=F["cb"] if "PK" in clave else F["c"], fill="#111111", anchor="lm")
        xt = x + int(w * 0.47); d.text((xt, cy), tipo, font=F["c"], fill="#333333", anchor="lm")
        nota_x = xt + 100; ancho = x + w - 10 - nota_x
        while nota and d.textlength(nota, font=F["n"]) > ancho: nota = nota[:-2] + "…" if not nota.endswith("…") else nota[:-2] + "…"
        d.text((nota_x, cy), nota, font=F["n"], fill="#555555", anchor="lm")
    d.rectangle((x, y, x + w, y + h), outline=BORDE, width=2)

for pos, et in ETIQUETAS: d.text(pos, et, font=F["l"], fill="#222222")
# ── Notas y leyenda ──
nx, ny = 2890, 1420
notas = [
    "Reglas que cuida la propia base de datos",
    "• jornadas: UNIQUE (trabajador_id, fecha): una jornada por trabajador y día.",
    "• labores: la actividad debe ser general o propia del cultivo del lote.",
    "• comprobante_jornadas: una jornada no puede estar en dos pagos vigentes;",
    "   el detalle de un pago no se borra ni se cambia.",
    "• comprobantes: un pago no se borra y solo se anula una vez; una jornada",
    "   pagada no se corrige ni se elimina hasta anular el pago (RN-40).",
    "• bitacora: no se edita ni se borra.",
    "• usuarios: un solo administrador; contraseñas solo como huella PBKDF2.",
]
d.rectangle((nx, ny - 14, nx + 1700, ny + len(notas) * 30 + 6), outline="#999999", width=1, fill="#FAFAFA")
for i, t in enumerate(notas): d.text((nx + 16, ny + i * 30), t, font=F["notab"] if i == 0 else F["nota"], fill="#111111")
yl0 = 1960
for i, (c, t) in enumerate([(MORADO, "Cuentas y auditoría"), (AZUL, "Catálogos y tarifas"), (VERDE, "Jornadas y pagos")]):
    d.rectangle((70 + i * 300, yl0, 96 + i * 300, yl0 + 22), fill=c); d.text((106 + i * 300, yl0 + 11), t, font=F["l"], fill=GRIS, anchor="lm")
d.text((1000, yl0 + 11), "PK: clave primaria · FK: clave foránea · ||: uno · o|: cero o uno · pata de gallo con | : uno o muchos · con o : cero o muchos · punteada: opcional (SET NULL)", font=F["l"], fill=GRIS, anchor="lm")
d.text((70, yl0 + 52), "Todas las tablas con datos de la finca llevan uuid (nunca cambia); el id numérico es solo local. Fechas en TEXT ISO (aaaa-mm-dd), horas en TEXT con medias horas y montos en colones enteros.", font=F["l"], fill=GRIS, anchor="lm")
img.save(SALIDA, optimize=True); print("listo", SALIDA, img.size)
