# -*- coding: utf-8 -*-
"""Diagramas C4 (niveles 1 a 4) de Planilla de Campo en estilo draw.io, con Pillow.
Uso: python diagramas_c4.py <carpeta de salida>
Genera C4_Nivel1_Contexto.png, C4_Nivel2_Contenedores.png, C4_Nivel3_Componentes.png y C4_Nivel4_Clases.png."""
import os
import sys
import dibujo_comun as dc

SALIDA = sys.argv[1]
os.makedirs(SALIDA, exist_ok=True)
FT = dc.fuente(28, negrita=True, mono=True)
FL = dc.fuente(25, mono=True)
FG = dc.fuente(24, mono=True)
FE = dc.fuente(23, mono=True)
GRIS_T = (95, 105, 120)

AZUL = ((227, 240, 253), (141, 183, 232))
VERDE = ((232, 245, 236), (143, 209, 158))
MORADO = ((243, 232, 248), (201, 163, 219))
AMARILLO = ((255, 248, 225), (232, 176, 75))
TURQUESA = ((227, 245, 241), (124, 200, 181))
LILA = ((240, 234, 248), (180, 160, 220))
GRIS_G = ((240, 242, 245), (170, 176, 186))

C_AZUL = (47, 111, 214)
C_VERDE = (34, 150, 80)
C_MORADO = (128, 80, 200)
C_TURQ = (20, 140, 125)
C_GRIS = (120, 120, 120)
C_NARANJA = (230, 140, 30)


def grupo(dr, caja, colores, titulo, punteada=False):
    fondo, borde = colores
    dc.caja_redondeada(dr, caja, fondo=fondo, borde=borde, radio=18, grosor=3, punteada=punteada)
    dr.text((caja[0] + 16, caja[1] + 10), titulo, font=FG, fill=GRIS_T)


def elem(dr, cx, cy, icono, titulo, lineas=(), s=1.0, **kw):
    """Ícono centrado en (cx, cy) con el título y las líneas debajo. Devuelve los puntos de anclaje."""
    icono(dr, cx, cy, s, **kw)
    y = cy + 70 * s + 16
    y = dc.texto_centrado(dr, cx, y, [titulo], FT)
    dc.texto_centrado(dr, cx, y + 2, list(lineas), FL, GRIS_T)
    alto = 70 * s + 16 + dc.alto_linea(FT) + dc.alto_linea(FL) * len(lineas)
    return {"arr": (cx, cy - 64 * s), "aba": (cx, cy + alto + 6), "izq": (cx - 120, cy), "der": (cx + 120, cy), "c": (cx, cy)}


def flecha(dr, p0, p3, color, texto=None, punteada=False, c1=None, c2=None, pos=0.5):
    if c1 is None:
        c1 = (p0[0], (p0[1] + p3[1]) / 2)
        c2 = (p3[0], (p0[1] + p3[1]) / 2)
    pts = dc.curva(dr, p0, p3, color, 3, punteada, "llena", 20, c1=c1, c2=c2)
    if texto:
        q = pts[int(len(pts) * pos)]
        dc.etiqueta(dr, q[0], q[1], texto, FE, color=(40, 40, 40), pad=6)


def pie(dr, W, y, nivel):
    dc.texto_centrado(dr, W / 2, y, ["Planilla de Campo · App Android para el registro y el pago de jornadas agrícolas"], FL)
    dc.texto_centrado(dr, W / 2, y + 34, [nivel], FL, GRIS_T)


def kt(dr, cx, cy, s=1.0, color=(15, 122, 98)):
    dc.icono_archivo(dr, cx, cy, s, color, ".kt", dc.fuente(int(22 * s), negrita=True, mono=True))


def pdf(dr, cx, cy, s=1.0):
    dc.icono_pdf(dr, cx, cy, s, dc.fuente(int(20 * s), negrita=True, mono=True))


# ───────────────────────── Nivel 1: Contexto ─────────────────────────
def nivel1():
    W, H = 4000, 2900
    im, dr = dc.nuevo(W, H)
    grupo(dr, [700, 50, 3300, 640], AZUL, "Personas")
    grupo(dr, [80, 1000, 900, 1820], AMARILLO, "Trabajo futuro", punteada=True)
    grupo(dr, [80, 2020, 3920, 2620], MORADO, "Servicios externos y almacenamiento")
    socio = elem(dr, 1150, 250, dc.icono_persona, "Socio", ["(administrador de campo)", "Registra, paga e informa"])
    admin = elem(dr, 2000, 250, dc.icono_persona, "Administrador general", ["Andrés · configura celulares", "y administra cuentas"])
    trab = elem(dr, 2850, 250, dc.icono_persona, "Trabajador", ["Peón agrícola", "No usa la app"])
    app = elem(dr, 2000, 1200, dc.icono_celular, "Planilla de Campo", ["App Android sin internet", "Kotlin · Compose · SQLite", "Cuentas locales · PDF nativo"])
    web = elem(dr, 490, 1170, dc.icono_nube, "Base de datos web", ["(futuro)", "Sincroniza con internet"], color=(200, 160, 80))
    ios = elem(dr, 490, 1560, dc.icono_celular, "Versión iPhone", ["(futuro) Swift + KMP"], s=0.7, color=(232, 176, 75))
    db = elem(dr, 450, 2240, dc.icono_cilindro, "planilla_campo.db", ["(Local · SQLite)", "Jornadas, pagos, bitácora"])
    comp = elem(dr, 1200, 2240, dc.icono_compartir, "Menú de compartir", ["(Android · ACTION_SEND)", "Texto, PNG, PDF y copias"])
    wa = elem(dr, 1980, 2240, dc.icono_whatsapp, "WhatsApp", ["(Mensajería)", "Resúmenes, comprobantes", "e informes"])
    drive = elem(dr, 2780, 2240, dc.icono_drive, "Google Drive", ["(Carpeta privada)", "Copia semanal de la base"])
    cv = elem(dr, 3520, 2240, dc.icono_celular, "Cálculos de Ventas", ["(App hermana)", "Mismos UUID de cultivos"], s=0.75, color=(31, 95, 194))

    flecha(dr, (1150, 420), (1900, 1120), C_AZUL, "Registra jornadas,\npaga e informa", pos=0.55)
    flecha(dr, (2000, 420), (2000, 1120), C_AZUL, "Configura el celular\ny las cuentas", pos=0.5)
    flecha(dr, (1880, 1380), (480, 2170), C_TURQ, "Guarda todo\nal momento", pos=0.45)
    flecha(dr, (1940, 1400), (1220, 2170), C_MORADO, "Comparte con\nel menú nativo", pos=0.5)
    flecha(dr, (1320, 2250), (1880, 2250), C_MORADO, None, c1=(1500, 2190), c2=(1700, 2190))
    flecha(dr, (1300, 2320), (2700, 2270), C_MORADO, "Copia de la base", c1=(1700, 2560), c2=(2400, 2500), pos=0.5)
    flecha(dr, (2060, 2190), (2930, 330), C_VERDE, "Recibe su comprobante\ny su resumen", c1=(2700, 2000), c2=(3300, 900), pos=0.55)
    flecha(dr, (1260, 240), (2740, 240), C_AZUL, "Le paga en efectivo\n(en persona)", punteada=True, c1=(1700, 110), c2=(2400, 110), pos=0.75)
    flecha(dr, (2130, 1300), (3480, 2160), C_GRIS, "Comparte los UUID\nde cultivos", punteada=True, c1=(3000, 1300), c2=(3480, 1700), pos=0.5)
    flecha(dr, (1870, 1200), (620, 1170), C_NARANJA, "Sincronizará\n(futuro)", punteada=True, c1=(1400, 1080), c2=(900, 1080), pos=0.5)
    flecha(dr, (1870, 1260), (600, 1540), C_NARANJA, "Reutilizará core\n(KMP)", punteada=True, c1=(1400, 1400), c2=(900, 1540), pos=0.5)
    pie(dr, W, 2720, "Nivel 1 · Diagrama de Contexto")
    im.save(os.path.join(SALIDA, "C4_Nivel1_Contexto.png"))


# ───────────────────────── Nivel 2: Contenedores ─────────────────────────
def nivel2():
    W, H = 4300, 3100
    im, dr = dc.nuevo(W, H)
    socio = elem(dr, 1300, 140, dc.icono_persona, "Socio", ["Toca la pantalla"])
    grupo(dr, [80, 380, 2700, 2020], VERDE, "Planilla de Campo · celular Android (sin permiso de internet)")
    grupo(dr, [2860, 380, 4220, 2020], GRIS_G, "Servicios de Android (sin librerías)")
    grupo(dr, [80, 2200, 4220, 2820], MORADO, "Aplicaciones externas")
    ui = elem(dr, 700, 650, dc.icono_pantalla, "App Android", ["Jetpack Compose · Material 3", "1 Activity + ViewModel", "Pila de pantallas"])
    core = elem(dr, 1900, 650, kt, "módulo core", ["Kotlin puro (JVM) · BigDecimal", "Cálculo, reparto, informes", "y contraseñas (PBKDF2)"])
    db = elem(dr, 700, 1480, dc.icono_cilindro, "planilla_campo.db", ["SQLite · SQLiteOpenHelper", "17 tablas · disparadores", "Migraciones sin borrar datos"])
    cache = elem(dr, 1900, 1480, pdf, "Caché de la app", ["PDF, PNG y copia .db", "temporales · FileProvider"])
    pdfr = elem(dr, 3540, 600, pdf, "PdfDocument / PdfRenderer", ["Dibuja y muestra los PDF"])
    comp = elem(dr, 3540, 1100, dc.icono_compartir, "Menú de compartir", ["ACTION_SEND"])
    sel = elem(dr, 3540, 1560, dc.icono_engranaje, "Selector de archivos", ["ACTION_OPEN_DOCUMENT", "Auto Backup (extra)"])
    wa = elem(dr, 1300, 2430, dc.icono_whatsapp, "WhatsApp", ["Trabajador y socios"])
    drive = elem(dr, 3000, 2430, dc.icono_drive, "Google Drive", ["Copias de seguridad"])

    flecha(dr, (1300, 300), (760, 570), C_AZUL, "usa", pos=0.5)
    flecha(dr, (840, 640), (1780, 640), C_MORADO, "calcula, reparte,\narma informes", c1=(1200, 560), c2=(1500, 560), pos=0.5)
    flecha(dr, (700, 860), (700, 1400), C_TURQ, "lee / escribe\n(transacciones)", pos=0.5)
    flecha(dr, (820, 760), (1860, 1400), C_MORADO, "escribe PDF, PNG\ny copia (VACUUM INTO)", pos=0.55)
    flecha(dr, (860, 600), (3400, 590), C_MORADO, "dibuja / muestra PDF", c1=(1500, 420), c2=(2900, 440), pos=0.6)
    flecha(dr, (2020, 1480), (3420, 1110), C_MORADO, "FileProvider", c1=(2600, 1480), c2=(3000, 1110), pos=0.5)
    flecha(dr, (3420, 1560), (850, 760), C_GRIS, "abre la copia\npara restaurar", punteada=True, c1=(2700, 1900), c2=(1100, 1100), pos=0.35)
    flecha(dr, (3480, 1200), (1360, 2350), C_VERDE, "texto, PNG, PDF", c1=(3200, 1900), c2=(1600, 2000), pos=0.6)
    flecha(dr, (3560, 1200), (3040, 2350), C_VERDE, "copia .db", c1=(3600, 1900), c2=(3100, 2000), pos=0.5)
    pie(dr, W, 2920, "Nivel 2 · Diagrama de Contenedores")
    im.save(os.path.join(SALIDA, "C4_Nivel2_Contenedores.png"))


# ───────────────────────── Nivel 3: Componentes ─────────────────────────
def nivel3():
    W, H = 4700, 3420
    im, dr = dc.nuevo(W, H)
    elem(dr, 2350, 120, dc.icono_persona, "Socio", [])
    grupo(dr, [60, 330, 4640, 1250], AZUL, "App Android · Interfaz (Jetpack Compose)")
    grupo(dr, [60, 1380, 1460, 2200], LILA, "Estado")
    grupo(dr, [1560, 1380, 3060, 2200], TURQUESA, "Datos (SQLite)")
    grupo(dr, [3160, 1380, 4640, 2200], GRIS_G, "Salidas (Android nativo)")
    grupo(dr, [60, 2330, 4640, 3120], TURQUESA, "core · Lógica de negocio (Kotlin puro, sin Android)")
    main = elem(dr, 2350, 470, dc.icono_pantalla, "MainActivity", ["BackHandler · pila de pantallas"], s=0.8)
    xs = [330, 900, 1480, 2060, 2640, 3220, 3800, 4370]
    pant = [("PantallasAcceso", ["Sesión · Configuración", "Contraseñas"]), ("PantallasJornada", ["Inicio · Nueva jornada", "Labores por lote"]),
            ("PantallasJornadas", ["Historial · Comprobante", "Pagos · Estado de cuenta"]), ("PantallasInformes", ["Filtros · Vista previa", "PDF y texto breve"]),
            ("PantallasCatalogos", ["Trabajadores · Cultivos", "Lotes · Actividades"]), ("PantallasTarifas", ["Precios · Historial", "Ejemplos en vivo"]),
            ("PantallasAdmin", ["Cuentas · Bitácora", "Copias · Sociedad"]), ("Componentes UI", ["Tema verde y blanco", "Botones de 48 dp"])]
    for x, (t, l) in zip(xs, pant):
        ic = dc.icono_capas if t == "Componentes UI" else dc.icono_pantalla
        elem(dr, x, 960, ic, t, l, s=0.75)
        flecha(dr, (2350, 650), (x, 880), C_MORADO, None, c1=(2350, 760), c2=(x, 760))
    vm = elem(dr, 760, 1600, dc.icono_capas, "PlanillaViewModel", ["Sesión · estado de la jornada", "acciones de cada pantalla"], s=0.85)
    dbh = elem(dr, 1950, 1580, dc.icono_cilindro, "PlanillaDb", ["SQLiteOpenHelper", "migraciones vN → vN+1"], s=0.8)
    esq = elem(dr, 2700, 1580, kt, "Esquema.kt", ["SQL · disparadores", "datos iniciales (UUID)"], s=0.85)
    rep = elem(dr, 2320, 1960, kt, "Repositorios", ["Jornadas · Pagos · Catálogos · Cuentas"], s=0.6)
    pdfc = elem(dr, 3540, 1580, pdf, "PdfInformes", ["PdfDocument · 3 plantillas"], s=0.85)
    img = elem(dr, 4270, 1580, dc.icono_pantalla, "ImagenComprobante", ["Bitmap → PNG 1080 px"], s=0.75)
    comp = elem(dr, 3540, 1960, dc.icono_compartir, "Compartir", ["FileProvider · ACTION_SEND"], s=0.6)
    cop = elem(dr, 4270, 1960, dc.icono_candado, "CopiaSeguridad", ["VACUUM INTO · restaurar"], s=0.6)
    cores = [("Calculo.kt", ["CalculadoraPago", "Redondeo"]), ("Reparto.kt", ["Reparto al colón", "por horas"]), ("Descripcion.kt", ["Descripción del día", "por lote"]),
             ("Periodos.kt", ["Hoy · Semana · Mes", "Rango · semanas"]), ("Informes.kt", ["InformeGeneral", "EstadoDeCuenta · Comprobante"]),
             ("Formato.kt", ["₡12 000 · dd/mm/aaaa", "horas 9.5"]), ("Contrasenas.kt", ["PBKDF2 con sal", "temporales seguras"])]
    xs2 = [380, 1010, 1640, 2270, 2900, 3530, 4160]
    for x, (t, l) in zip(xs2, cores):
        elem(dr, x, 2560, kt, t, l, s=0.85)
    flecha(dr, (1480, 1120), (840, 1530), C_MORADO, "acciones y estado", pos=0.5)
    flecha(dr, (900, 1720), (1860, 1590), C_TURQ, "lee / escribe", c1=(1300, 1800), c2=(1600, 1600), pos=0.5)
    flecha(dr, (2040, 1560), (2600, 1560), C_TURQ, "crea y migra con", c1=(2250, 1480), c2=(2450, 1480), pos=0.5)
    flecha(dr, (760, 1800), (1000, 2480), C_MORADO, "calcula con core", c1=(760, 2200), c2=(1000, 2200), pos=0.5)
    flecha(dr, (3060, 1120), (3500, 1510), C_MORADO, "genera", pos=0.5)
    flecha(dr, (3600, 1660), (3560, 1890), C_GRIS, None)
    flecha(dr, (4270, 1680), (3620, 1900), C_GRIS, None, c1=(4100, 1820), c2=(3800, 1900))
    flecha(dr, (3540, 1660), (2900, 2480), C_MORADO, "llena con los modelos", c1=(3300, 2200), c2=(2950, 2250), pos=0.5)
    pie(dr, W, 3220, "Nivel 3 · Diagrama de Componentes (App Android)")
    im.save(os.path.join(SALIDA, "C4_Nivel3_Componentes.png"))


# ───────────────────────── Nivel 4: Clases del módulo core ─────────────────────────
def nivel4():
    W, H = 4300, 2500
    im, dr = dc.nuevo(W, H)
    f = dc.fuente(23, mono=True)
    ft = dc.fuente(25, negrita=True, mono=True)
    E = (255, 243, 214)
    A = (236, 230, 248)
    columnas = {
        120: [("data class Tarifa", ["numero: Int", "horasBase: BigDecimal", "precioHora: Long", "reconocimientoDura: Long", "extraNormal: Long",
                                    "extraDura: Long", "reconocimientoDuraConExtras: Boolean", "reconocimientoMenosJornada: Boolean",
                                    "redondeoActivo: Boolean", "unidadRedondeo: Long", "modo: ModoRedondeo"], [], None),
              ("enum ModoRedondeo", ["MAS_CERCANO", "SIEMPRE_ARRIBA", "SIEMPRE_ABAJO"], None, E),
              ("enum TipoJornada", ["NORMAL", "DURA"], None, E),
              ("data class FilaJornada", ["fecha: LocalDate", "trabajador: String", "tipo: TipoJornada", "horas: BigDecimal", "descripcion: String",
                                         "total: Long", "pagada: Boolean"], [], None)],
        1120: [("object CalculadoraPago", [], ["calcular(tarifa: Tarifa, tipo: TipoJornada,", "         horas: BigDecimal): ResultadoPago",
                                             "validarHoras(horas: BigDecimal): List<Error>"], None),
               ("object Redondeo", [], ["redondear(subtotal: BigDecimal, unidad: Long,", "          modo: ModoRedondeo): Long"], None),
               ("data class ResultadoPago", ["horasBase: BigDecimal", "horasExtra: BigDecimal", "montoBase: BigDecimal", "montoExtra: BigDecimal",
                                            "reconocimiento: Long", "subtotal: BigDecimal", "total: Long"], [], None),
               ("abstract class InformePdf", ["sociedad: String", "periodo: Periodo", "filas: List<FilaJornada>", "dispositivo: String"],
                ["abstract secciones(): List<Seccion>"], A)],
        2280: [("data class LaborEntrada", ["loteUuid: String", "lote: String", "actividad: String", "horas: BigDecimal"], [], None),
               ("object Reparto", [], ["repartir(total: Long,", "         labores: List<LaborEntrada>): List<Long>"], None),
               ("object DescripcionDia", [], ["armar(labores: List<LaborEntrada>): String"], None),
               ("object Formato", [], ["colones(monto: Long): String   // ₡12 000", "horas(h: BigDecimal): String   // 9.5 h",
                                      "fecha(f: LocalDate): String    // 12/12/2026"], None)],
        3380: [("object Contrasenas", [], ["huella(clave, sal): String  // PBKDF2", "verificar(clave, sal, huella): Boolean",
                                         "temporal(): String  // 10, sin 0 O 1 l I", "valida(clave): Boolean"], None),
               ("data class Periodo", ["desde: LocalDate", "hasta: LocalDate"], ["companion hoy() / semana() / mes()", "companion rango(desde, hasta)",
                                                                              "semanas(): List<Periodo>"], None),
               ("class Seccion", ["titulo: String", "columnas: List<String>", "filas: List<List<String>>"], [], None)],
    }
    cl = {}
    for x, lista in columnas.items():
        y = 150
        for (n, at, me, cab) in lista:
            cl[n] = dc.clase_uml(dr, x, y, n, at, me, f, ft, cabeza=cab or (220, 236, 226))
            y = cl[n][3] + 110
    # el informe y sus hijas van abajo, centrados
    hijas = [("class InformeGeneral", ["incluirDetalle: Boolean"], ["resumen() · porTrabajador()", "porSemana() · porCultivoYLote()", "porActividad() · pagos()"]),
             ("class EstadoDeCuenta", ["trabajador: String"], ["semanas() · pagosRecibidos()"]),
             ("class ComprobantePago", ["numero: Int?", "trabajador: String", "pagadoPor: String?"], ["total(): Long  // suma de redondeados", "texto(): String"])]
    yh = max(c[3] for c in cl.values()) + 200
    for k, (n, at, me) in enumerate(hijas):
        cl[n] = dc.clase_uml(dr, 600 + k * 1150, yh, n, at, me, f, ft)
    H = int(max(c[3] for c in cl.values()) + 260)
    im2, dr2 = dc.nuevo(W, H)
    grupo(dr2, [40, 40, W - 40, H - 140], TURQUESA, "core · paquete com.finca.pagopeones.core (Kotlin puro, sin Android)")
    im, dr = im2, dr2

    def lado(n, l, k=0.5):
        x1, y1, x2, y2 = cl[n]
        return {"der": (x2, y1 + (y2 - y1) * k), "izq": (x1, y1 + (y2 - y1) * k), "aba": (x1 + (x2 - x1) * k, y2), "arr": (x1 + (x2 - x1) * k, y1)}[l]

    G = (60, 60, 60)

    def dep(pts, texto=None):
        dc.flecha(dr, pts, G, 2, punteada=True, tipo="abierta", tam=18)
        if texto:
            a, b = max(zip(pts, pts[1:]), key=lambda s: abs(s[0][0] - s[1][0]) + abs(s[0][1] - s[1][1]))
            dc.etiqueta(dr, (a[0] + b[0]) / 2, (a[1] + b[1]) / 2, texto, dc.fuente(21, mono=True), pad=4)

    t, c = cl["data class Tarifa"], cl["object CalculadoraPago"]
    yy = (c[1] + c[3]) / 2
    dep([(c[0], yy), (t[2], yy)], "usa")
    dep([lado("object CalculadoraPago", "aba", 0.3), (lado("object CalculadoraPago", "aba", 0.3)[0], cl["object Redondeo"][1])], "usa")
    xr = cl["object CalculadoraPago"][0] + 0.3 * (cl["object CalculadoraPago"][2] - cl["object CalculadoraPago"][0])
    dep([(xr, cl["object Redondeo"][3]), (xr, cl["data class ResultadoPago"][1])], "total")
    xt = cl["data class Tarifa"][0] + 120
    dep([(xt, cl["data class Tarifa"][3]), (xt, cl["enum ModoRedondeo"][1])], "modo")
    xf = cl["data class FilaJornada"][0] + 120
    dep([(xf, cl["data class FilaJornada"][1]), (xf, cl["enum TipoJornada"][3])], "tipo")
    xl = cl["data class LaborEntrada"][0] + 150
    dep([(xl, cl["object Reparto"][1]), (xl, cl["data class LaborEntrada"][3])], "usa")
    d_, l_ = cl["object DescripcionDia"], cl["data class LaborEntrada"]
    xs = max(d_[2], cl["object Reparto"][2], l_[2]) + 60
    dep([(d_[2], (d_[1] + d_[3]) / 2), (xs, (d_[1] + d_[3]) / 2), (xs, (l_[1] + l_[3]) / 2), (l_[2], (l_[1] + l_[3]) / 2)], "usa")
    ip = cl["abstract class InformePdf"]
    yi = ip[1] + 60
    dep([(ip[0], yi), (cl["data class FilaJornada"][2], yi)], "filas")
    pe = cl["data class Periodo"]
    xp = pe[0] - 70
    yc = max(ip[1] + 40, cl["object Formato"][3] + 30)
    dep([(ip[2], yc), (xp, yc), (xp, (pe[1] + pe[3]) / 2), (pe[0], (pe[1] + pe[3]) / 2)], "cubre")
    se = cl["class Seccion"]
    ys = (se[1] + se[3]) / 2
    dep([(ip[2], ip[3] - 40), (xp + 30, ip[3] - 40), (xp + 30, ys), (se[0], ys)], "arma")
    fo = cl["object Formato"]
    dep([((ip[0] + ip[2]) / 2 + 150, ip[1]), ((ip[0] + ip[2]) / 2 + 150, (fo[1] + fo[3]) / 2), (fo[0], (fo[1] + fo[3]) / 2)], "formatea")
    # herencia
    xi = (ip[0] + ip[2]) / 2
    yj = (ip[3] + yh) / 2
    dc.linea(dr, [(xi, ip[3] + 30), (xi, yj)], G, 2)
    for n, _, _ in hijas:
        b = cl[n]
        xh = (b[0] + b[2]) / 2
        dc.linea(dr, [(xh, b[1]), (xh, yj), (xi, yj)], G, 2)
    dc.punta(dr, (xi, ip[3] + 60), (xi, ip[3]), "triangulo", G, 24)
    # cajas encima
    for x, lista in columnas.items():
        for (n, at, me, cab) in lista:
            dc.clase_uml(dr, cl[n][0], cl[n][1], n, at, me, f, ft, cabeza=cab or (220, 236, 226))
    for n, at, me in hijas:
        dc.clase_uml(dr, cl[n][0], cl[n][1], n, at, me, f, ft)
    pie(dr, W, H - 110, "Nivel 4 · Diagrama de Clases (módulo core)")
    im.save(os.path.join(SALIDA, "C4_Nivel4_Clases.png"))


if __name__ == "__main__":
    nivel1()
    nivel2()
    nivel3()
    nivel4()
    print("Diagramas C4 generados en", SALIDA)
