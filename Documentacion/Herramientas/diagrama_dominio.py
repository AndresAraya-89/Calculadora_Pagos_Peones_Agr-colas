# -*- coding: utf-8 -*-
"""Modelo de dominio de Planilla de Campo (ERS 1.15): catálogo de clases y relaciones, y su diagrama.
Uso: python diagrama_dominio.py "<carpeta>/Modelo_Dominio.png"
generar_modelo_dominio.py importa CLASES y RELACIONES para el documento."""
import sys
import dibujo_comun as dc

# nombre: (tipo C/E/A, atributos, métodos, origen RF, columna, fila)
CLASES = {
    "Dispositivo": ("C", ["- uuid: texto", "- nombre: texto", "- sociedad: texto", "- dueno: Cuenta"],
                    ["+ cambiarNombre(nombre)", "+ cambiarSociedad(nombre)"], "RF-52, RF-67, RF-68", 0, 0),
    "CopiaSeguridad": ("C", ["- archivo: texto", "- hechaEn: fecha y hora", "- jornadas: entero", "- pagos: entero", "- tamano: entero"],
                       ["+ generar(): archivo", "+ compartir()", "+ restaurar(archivo)"], "RF-85, RF-86, RF-87", 1, 0),
    "Trabajador": ("C", ["- uuid: texto", "- nombre: texto", "- apellidos: texto", "- telefono: texto (opcional)", "- fechaRegistro: fecha", "- activo: binario"],
                   ["+ nombreCompleto(): texto", "+ loQueSeLeDebe(periodo): entero", "+ activar() / desactivar()"], "RF-22 a RF-27, RF-64", 2, 0),
    "Tarifa": ("C", ["- uuid: texto", "- numero: entero", "- vigenteDesde: fecha y hora", "- horasBase: decimal", "- precioHora: entero",
                     "- reconocimientoDura: entero", "- extraNormal: entero", "- extraDura: entero", "- reconocimientoDuraConExtras: binario",
                     "- reconocimientoMenosJornada: binario", "- redondeoActivo: binario", "- unidadRedondeo: entero", "- modo: ModoRedondeo",
                     "- creadaPor: Cuenta"],
               ["+ calcular(tipo, horas): ResultadoPago", "+ redondear(subtotal): entero"], "RF-09 a RF-11, RF-35 a RF-41", 3, 0),
    "ModoRedondeo": ("E", ["MAS_CERCANO", "SIEMPRE_ARRIBA", "SIEMPRE_ABAJO"], None, "RF-37, RN-07", 4, 0),
    "GrupoActividad": ("C", ["- uuid: texto", "- nombre: texto", "- orden: entero"], [], "RF-78, RN-38", 5, 0),

    "Cuenta": ("C", ["- uuid: texto", "- nombre: texto", "- usuario: texto", "- tipo: TipoCuenta", "- huella: texto (PBKDF2)", "- sal: texto",
                     "- temporal: binario", "- activa: binario", "- intentosFallidos: entero", "- bloqueadaHasta: fecha y hora"],
               ["+ iniciarSesion(contrasena): binario", "+ confirmar(contrasena): binario", "+ cambiarContrasena(actual, nueva)",
                "+ restablecer(): texto temporal", "+ activar() / desactivar()"], "RF-50, RF-51, RF-68 a RF-77", 0, 1),
    "TipoCuenta": ("E", ["ADMINISTRADOR_GENERAL", "PERSONAL"], None, "RF-70, RN-33", 1, 1),
    "Jornada": ("C", ["- uuid: texto", "- numero: entero", "- fecha: fecha", "- tipo: TipoJornada", "- horas: decimal", "- descripcion: texto",
                      "- nota: texto", "- registradaEn / Por: fecha, Cuenta", "- modificadaEn / Por: fecha, Cuenta"],
                ["+ agregarLabor(lote, actividad, horas)", "+ quitarLabor(labor)", "+ validar(): lista de errores", "+ calcular(): ResultadoPago",
                 "+ repartir()", "+ descripcionDelDia(): texto", "+ estadoPago(): EstadoPago"], "RF-03 a RF-21, RF-56 a RF-58", 2, 1),
    "Labor": ("C", ["- horas: decimal", "- monto: entero"], ["+ cambiarHoras(horas)"], "RF-06, RF-07, RF-13, RF-57", 3, 1),
    "Lote": ("C", ["- uuid: texto", "- nombre: texto", "- fechaSiembra: fecha (opcional)", "- descripcion: texto", "- activo: binario"],
             ["+ edad(): texto", "+ activar() / desactivar()"], "RF-59, RN-22", 4, 1),
    "Actividad": ("C", ["- uuid: texto", "- nombre: texto", "- descripcion: texto", "- general: binario", "- activo: binario"],
                  ["+ valeEn(cultivo): binario", "+ activar() / desactivar()"], "RF-31, RF-32, RF-78, RN-25", 5, 1),

    "RegistroBitacora": ("C", ["- fechaHora: fecha y hora", "- cuenta: Cuenta", "- accion: texto", "- detalle: texto"], ["+ registrar(cuenta, accion)"],
                         "RF-34, RF-76, RN-34", 0, 2),
    "Pago": ("C", ["- uuid: texto", "- numero: entero", "- desde / hasta: fecha", "- total: entero", "- sociedad: texto", "- pagadoEn: fecha y hora",
                   "- pagadoPor: Cuenta (nombre, usuario)", "- anuladoEn / Por: fecha, Cuenta", "- motivoAnulacion: texto"],
             ["+ ejecutar(cuenta, contrasena)", "+ anular(cuenta, motivo)", "+ vigente(): binario"], "RF-61, RF-63, RF-66, RF-82", 1, 2),
    "ResultadoPago": ("C", ["- horasBase: decimal", "- horasExtra: decimal", "- montoBase: decimal", "- montoExtra: decimal", "- reconocimiento: entero",
                            "- subtotal: decimal", "- total: entero"], [], "RF-09 a RF-12", 2, 2),
    "TipoJornada": ("E", ["NORMAL", "DURA"], None, "RF-05, RN-08", 3, 2),
    "EstadoPago": ("E", ["PENDIENTE", "PAGADA"], None, "RF-65, RN-29", 3, 3),
    "Cultivo": ("C", ["- uuid: texto", "- nombre: texto", "- descripcion: texto", "- activo: binario"],
                ["+ lotes(): lista de Lote", "+ actividadesDisponibles(): lista", "+ activar() / desactivar()"], "RF-28 a RF-30, RF-32", 4, 2),

    "DetallePago": ("C", ["- fecha: fecha", "- tipo: TipoJornada", "- horas: decimal", "- descripcion: texto", "- monto: entero"], [],
                    "RF-63, RN-40", 1, 3),
    "Periodo": ("C", ["- desde: fecha", "- hasta: fecha"], ["+ hoy() / semana() / mes() / todo()", "+ rango(desde, hasta)", "+ semanas(): lista"],
                "RF-17, RF-60, RN-26", 2, 3),
    "InformePdf": ("A", ["- periodo: Periodo", "- sociedad: texto", "- dispositivo: texto", "- generadoPor: Cuenta"],
                   ["+ llenar(datos)", "+ dibujar(): PDF", "+ compartir()"], "RF-79, RF-80, RF-84", 4, 3),
    "InformeGeneral": ("C", ["- trabajador: todos o uno", "- estado: filtro", "- incluirDetalle: binario"], ["+ porSemana()", "+ porCultivoYLote()"],
                       "RF-79, RN-39", 3, 4),
    "EstadoDeCuenta": ("C", ["- trabajador: Trabajador"], ["+ semanas(): lista"], "RF-83", 4, 4),
    "Comprobante": ("C", ["- trabajador: Trabajador", "- jornadas: lista", "- pago: Pago (opcional)"], ["+ total(): entero", "+ imagen(): PNG"],
                    "RF-61, RF-62, RF-81", 5, 4),
}

# (clase A, clase B, tipo, multiplicidad A→B, descripción)
RELACIONES = [
    ("Dispositivo", "Cuenta", "Asociación", "0..* a 1", "Cada celular tiene un dueño, escogido en la configuración inicial presencial (RF-68)."),
    ("Dispositivo", "CopiaSeguridad", "Asociación", "1 a 0..*", "El celular genera copias completas de su base de datos (RF-85)."),
    ("Cuenta", "TipoCuenta", "Asociación", "0..* a 1", "Una sola cuenta de administrador general; las demás, personales (RN-33)."),
    ("Cuenta", "RegistroBitacora", "Asociación", "1 a 0..*", "Cada acción importante queda a nombre de la cuenta que la hizo (RN-34)."),
    ("Cuenta", "Pago", "Asociación", "1 a 0..*", "La cuenta con sesión firma el pago con su contraseña (RN-35) y también puede anularlo."),
    ("Trabajador", "Jornada", "Asociación", "1 a 0..*", "Un trabajador tiene a lo sumo una jornada por día (RN-12)."),
    ("Trabajador", "Pago", "Asociación", "1 a 0..*", "Cada pago es de un solo trabajador."),
    ("Tarifa", "Jornada", "Asociación", "1 a 0..*", "Cada jornada guarda la tarifa con que se calculó y se corrige con ella (RN-13)."),
    ("Tarifa", "ModoRedondeo", "Asociación", "0..* a 1", "Modo del redondeo del total (RN-07)."),
    ("Jornada", "Labor", "Composición", "1 a 1..*", "La jornada se divide en labores que suman sus horas (RN-09); sin la jornada no existen."),
    ("Jornada", "ResultadoPago", "Composición", "1 a 1", "Resultado del cálculo con su desglose (RF-10 a RF-12)."),
    ("Jornada", "TipoJornada", "Asociación", "0..* a 1", "Normal o Dura para todo el día (RN-08)."),
    ("Jornada", "EstadoPago", "Dependencia", "0..* a 1", "El estado se deduce de los pagos vigentes; no se guarda en la jornada (RN-29)."),
    ("Labor", "Lote", "Asociación", "0..* a 1", "La labor se hizo en un lote activo (RN-14)."),
    ("Labor", "Actividad", "Asociación", "0..* a 1", "La actividad debe ser general o propia del cultivo del lote (RN-25)."),
    ("Cultivo", "Lote", "Composición", "1 a 0..*", "Cada siembra de un cultivo es un lote con nombre único (RN-22)."),
    ("Cultivo", "Actividad", "Asociación", "0..* a 0..*", "Actividades propias de cada cultivo; las generales valen para todos (RN-25)."),
    ("Actividad", "GrupoActividad", "Asociación", "0..* a 1", "Cada actividad pertenece a un solo grupo (RN-38)."),
    ("Pago", "DetallePago", "Composición", "1 a 1..*", "Copia de cada jornada pagada; no se modifica (RN-40)."),
    ("DetallePago", "Jornada", "Asociación", "0..* a 0..1", "Cita la jornada pagada mientras exista; la copia queda aunque se elimine tras anular el pago."),
    ("InformePdf", "Periodo", "Asociación", "0..* a 1", "Cada informe cubre un periodo (hoy, semana, mes, todo o rango, RN-26)."),
    ("InformePdf", "InformeGeneral / EstadoDeCuenta / Comprobante", "Herencia", "—", "Las tres plantillas fijas de PDF (RF-84)."),
]

ETQ = {"C": "(C)", "E": "(E)", "A": "(A)"}


def dibujar(salida):
    im, dr = dc.nuevo(5000, 3700)
    f = dc.fuente(22)
    ft = dc.fuente(24, negrita=True)
    X = [50, 830, 1640, 2470, 3290, 4170]
    # primero se miden las cajas para saber la altura de cada fila
    tam = {}
    for n, (t, at, me, _, c, fi) in CLASES.items():
        caja = dc.clase_uml(dr, 0, 0, f"{ETQ[t]} {n}", at, me, f, ft)
        tam[n] = (caja[2] - caja[0], caja[3] - caja[1])
    dr.rectangle([0, 0, 5000, 3700], fill=dc.BLANCO)
    filas = {}
    for n, (t, at, me, _, c, fi) in CLASES.items():
        filas.setdefault(fi, []).append(tam[n][1])
    Y = [50]
    for fi in range(1, 5):
        Y.append(Y[-1] + max(filas[fi - 1]) + 170)
    # Las enumeraciones de la fila 3 van debajo de TipoJornada
    B = {}
    for n, (t, at, me, _, c, fi) in CLASES.items():
        y = Y[fi]
        if n == "EstadoPago":
            y = B["TipoJornada"][3] + 120
        if n in ("InformeGeneral", "EstadoDeCuenta", "Comprobante"):
            y = Y[4] + 40
        x = X[c]
        B[n] = [x, y, x + tam[n][0], y + tam[n][1]]

    def mid(b, lado, k=0.5):
        x1, y1, x2, y2 = b
        return {"izq": (x1, y1 + (y2 - y1) * k), "der": (x2, y1 + (y2 - y1) * k),
                "arr": (x1 + (x2 - x1) * k, y1), "aba": (x1 + (x2 - x1) * k, y2)}[lado]

    fm = dc.fuente(22)
    fr = dc.fuente(22, cursiva=False)

    def rel(pts, nombre=None, m1=None, m2=None, tipo=None, pos_n=None, punteada=False):
        dc.linea(dr, pts, dc.NEGRO, 2, punteada)
        if tipo == "rombo_lleno":
            dc.punta(dr, pts[1], pts[0], "rombo_lleno", dc.NEGRO, 20)
        if tipo == "abierta":
            dc.punta(dr, pts[-2], pts[-1], "abierta", dc.NEGRO, 18)
        for (p, q, m) in ((pts[0], pts[1], m1), (pts[-1], pts[-2], m2)):
            if not m:
                continue
            dx, dy = q[0] - p[0], q[1] - p[1]
            if abs(dx) > abs(dy):   # tramo horizontal: el número va arriba
                x = p[0] + (34 if dx > 0 else -34)
                dr.text((x - dc.ancho_texto(dr, m, fm) / 2, p[1] - 30), m, font=fm, fill=dc.NEGRO)
            else:                   # tramo vertical: el número va a la derecha
                y = p[1] + (22 if dy > 0 else -44)
                dr.text((p[0] + 10, y), m, font=fm, fill=dc.NEGRO)
        if nombre:
            if pos_n is None:
                a, b = max(zip(pts, pts[1:]), key=lambda s: abs(s[0][0] - s[1][0]) + abs(s[0][1] - s[1][1]))
                pos_n = ((a[0] + b[0]) / 2, (a[1] + b[1]) / 2)
            dc.etiqueta(dr, pos_n[0], pos_n[1], nombre, fr)

    b = B
    gap = lambda c1, c2: (b[c1][2] + b[c2][0]) / 2
    # cuentas y auditoría
    xd = b["Dispositivo"][0] + 80
    rel([(xd, b["Dispositivo"][3]), (xd, b["Cuenta"][1])], "Su dueño es", "0..*", "1")
    rel([mid(b["Dispositivo"], "der", 0.5), (b["CopiaSeguridad"][0], mid(b["Dispositivo"], "der", 0.5)[1])], "Genera", "1", "0..*")
    yt = (b["TipoCuenta"][1] + b["TipoCuenta"][3]) / 2
    rel([(b["Cuenta"][2], yt), (b["TipoCuenta"][0], yt)], "Es de tipo", "0..*", "1")
    rel([(xd, b["Cuenta"][3]), (xd, b["RegistroBitacora"][1])], "Hace", "1", "0..*")
    gx = b["Cuenta"][2] + 60
    yp = b["Pago"][1] + 60
    rel([(b["Cuenta"][2], b["Cuenta"][3] - 40), (gx, b["Cuenta"][3] - 40), (gx, yp), (b["Pago"][0], yp)], "Firma", "1", "0..*",
        pos_n=(gx, (b["Cuenta"][3] + yp) / 2 + 10))
    # jornadas
    xj = b["Jornada"][0] + 120
    rel([(xj, b["Trabajador"][3]), (xj, b["Jornada"][1])], "Trabaja", "1", "0..*")
    g23 = gap("Jornada", "Labor")
    yj = b["Jornada"][1] + 50
    rel([(b["Tarifa"][0], b["Tarifa"][3] - 60), (g23 + 20, b["Tarifa"][3] - 60), (g23 + 20, yj), (b["Jornada"][2], yj)], "Se calcula con", "1", "0..*",
        pos_n=(g23 + 20, (b["Tarifa"][3] - 60 + yj) / 2))
    ym = (b["ModoRedondeo"][1] + b["ModoRedondeo"][3]) / 2
    rel([(b["Tarifa"][2], ym), (b["ModoRedondeo"][0], ym)], "Redondea", "0..*", "1")
    yl = (b["Labor"][1] + b["Labor"][3]) / 2
    rel([(b["Jornada"][2], yl), (b["Labor"][0], yl)], "Contiene", "1", "1..*", tipo="rombo_lleno")
    rel([(b["Labor"][2], yl), (b["Lote"][0], yl)], "En", "0..*", "1")
    xlab = (b["Labor"][0] + b["Labor"][2]) / 2
    ya = b["Labor"][1] - 50
    xa1 = b["Actividad"][0] - 60
    yaa = b["Actividad"][1] + 45
    rel([(xlab, b["Labor"][1]), (xlab, ya), (xa1, ya), (xa1, yaa), (b["Actividad"][0], yaa)], "Actividad hecha", "0..*", "1")
    xc = b["Lote"][0] + 120
    rel([(xc, b["Cultivo"][1]), (xc, b["Lote"][3])], "Tiene", "1", "0..*", tipo="rombo_lleno")
    xa2 = b["Actividad"][0] + 260
    yc = b["Cultivo"][1] + 70
    rel([(b["Cultivo"][2], yc), (xa2, yc), (xa2, b["Actividad"][3])], "Propias", "0..*", "0..*", pos_n=((b["Cultivo"][2] + xa2) / 2, yc))
    xg = b["Actividad"][0] + 120
    rel([(xg, b["Actividad"][1]), (xg, b["GrupoActividad"][3])], "Pertenece a", "0..*", "1")
    xr = b["Jornada"][0] + 120
    rel([(xr, b["Jornada"][3]), (xr, b["ResultadoPago"][1])], "Calcula", "1", "1", tipo="rombo_lleno")
    ytj = (b["TipoJornada"][1] + b["TipoJornada"][3]) / 2
    yep = (b["EstadoPago"][1] + b["EstadoPago"][3]) / 2
    rel([(b["Jornada"][2], b["Jornada"][3] - 120), (g23 - 25, b["Jornada"][3] - 120), (g23 - 25, ytj), (b["TipoJornada"][0], ytj)], "Es", "0..*", "1",
        pos_n=(g23 - 25, ytj - 40))
    rel([(b["Jornada"][2], b["Jornada"][3] - 60), (g23 - 70, b["Jornada"][3] - 60), (g23 - 70, yep), (b["EstadoPago"][0], yep)], "Está", None, None,
        tipo="abierta", punteada=True, pos_n=(g23 - 70, yep - 40))
    # pagos
    g12 = gap("Pago", "ResultadoPago")
    rel([(b["Trabajador"][0], b["Trabajador"][3] - 50), (g12 - 35, b["Trabajador"][3] - 50), (g12 - 35, b["Pago"][1] + 120), (b["Pago"][2], b["Pago"][1] + 120)],
        "Recibe", "1", "0..*", pos_n=(g12 - 35, b["Jornada"][3] + 40))
    xp = b["Pago"][0] + 120
    rel([(xp, b["Pago"][3]), (xp, b["DetallePago"][1])], "Detalla", "1", "1..*", tipo="rombo_lleno")
    ydp = (b["DetallePago"][1] + b["DetallePago"][3]) / 2
    rel([(b["DetallePago"][2], ydp), (g12 + 35, ydp), (g12 + 35, b["Jornada"][3] - 30), (b["Jornada"][0], b["Jornada"][3] - 30)], "Copia de", "0..*", "0..1",
        pos_n=(g12 + 35, ydp - 60))
    # informes
    yi = (b["InformePdf"][1] + b["InformePdf"][3]) / 2
    rel([(b["InformePdf"][0], yi), (b["Periodo"][2], yi)], "Cubre", "0..*", "1")
    yh = (b["InformePdf"][3] + b["InformeGeneral"][1]) / 2
    xi = (b["InformePdf"][0] + b["InformePdf"][2]) / 2
    dc.linea(dr, [(xi, b["InformePdf"][3] + 30), (xi, yh)], dc.NEGRO, 2)
    for hijo in ("InformeGeneral", "EstadoDeCuenta", "Comprobante"):
        xh = (b[hijo][0] + b[hijo][2]) / 2
        dc.linea(dr, [(xh, b[hijo][1]), (xh, yh), (xi, yh)], dc.NEGRO, 2)
    dc.punta(dr, (xi, b["InformePdf"][3] + 60), (xi, b["InformePdf"][3]), "triangulo", dc.NEGRO, 24)

    # cajas encima de las líneas
    for n, (t, at, me, _, c, fi) in CLASES.items():
        x1, y1, _, _ = B[n]
        dc.clase_uml(dr, x1, y1, f"{ETQ[t]} {n}", at, me, f, ft,
                     cabeza=(220, 236, 226) if t == "C" else ((236, 230, 248) if t == "A" else (255, 243, 214)))
    alto = max(v[3] for v in B.values()) + 120
    leyenda = "(C) Clase · (A) Clase abstracta · (E) Enumeración · rombo negro: composición · triángulo: herencia · línea punteada: dependencia"
    fl = dc.fuente(24, cursiva=True)
    dr.text((5000 - dc.ancho_texto(dr, leyenda, fl) - 60, alto - 60), leyenda, font=fl, fill=dc.GRIS)
    dc.texto_centrado(dr, 2500, alto - 60, ["Planilla de Campo · Modelo de dominio (ERS 1.15)"], dc.fuente(26, negrita=True), dc.GRIS)
    im.crop((0, 0, 5000, alto)).save(salida)
    print("Modelo de dominio generado:", salida)


if __name__ == "__main__":
    dibujar(sys.argv[1])
