# -*- coding: utf-8 -*-
"""Genera Documentacion/Modelo de Dominio.docx con el catálogo de clases y relaciones de diagrama_dominio.py.
Uso: python generar_modelo_dominio.py "<ruta>/Modelo de Dominio.docx" """
import os
import sys
from doc_comun import Documento, FECHA
from diagrama_dominio import CLASES, RELACIONES, ETQ

SALIDA = sys.argv[1]
IMG = os.path.join(os.path.dirname(os.path.abspath(SALIDA)), "Diagramas", "Modelo de Dominio", "Modelo_Dominio.png")
VERSION = "1.0"

d = Documento("Modelo de Dominio – Planilla de Campo", "Modelo de Dominio – Planilla de Campo", "Modelo de Dominio")
d.PORTADA("Modelo de Dominio", f"Versión {VERSION} · Basado en la ERS versión 1.15 y los Casos de Uso 1.0")
d.HISTORIAL([[VERSION, FECHA, f"Versión inicial: {len(CLASES)} clases (de ellas 4 enumeraciones y 1 clase abstracta) y {len(RELACIONES)} relaciones, "
                              "a partir de la ERS 1.15 y su modelo de datos (Apéndice C)."]])

d.H(2, "Heurística aplicada")
for t in [
    "Sustantivos → clases. Adjetivos / propiedades → atributos. Verbos / acciones → métodos. El trabajador no usa la aplicación, pero es una clase porque "
    "la aplicación guarda sus datos; los socios aparecen como Cuenta, porque cada uno entra con la suya. WhatsApp, Google Drive y el menú de compartir "
    "son medios de salida y no clases del dominio.",
    "Jornada es la clase central: un trabajador, una fecha, un tipo (Normal o Dura) para todo el día y sus horas, divididas en una o varias Labor "
    "(lote + actividad + horas). El pago se calcula sobre el total del día con la Tarifa que la jornada guarda (RN-13) y el total se reparte entre las "
    "labores para el costo por lote y cultivo (RN-11).",
    "Cultivo es la especie (Ñame, Camote…), común con Cálculos de Ventas; Lote es cada siembra de un cultivo (Ñame 1, Ñame 2). Las actividades son un "
    "catálogo compartido, agrupado en GrupoActividad: una actividad general vale para todos los cultivos y una propia, solo para los marcados (RN-25).",
    "Tarifa es inmutable: cambiar precios crea una tarifa nueva. Su método calcular() vive en el módulo core (Kotlin puro, BigDecimal) y devuelve un "
    "ResultadoPago con el desglose y el total ya redondeado.",
    "Pago (en la base, la tabla comprobantes) es una constancia permanente: guarda una copia de cada jornada pagada en DetallePago y solo se anula "
    "(RN-40). EstadoPago no se guarda: se deduce de si la jornada está en un pago vigente (RN-29), por eso su relación es de dependencia.",
    "InformePdf es abstracta: sus tres plantillas fijas (InformeGeneral, EstadoDeCuenta y Comprobante, RF-84) se llenan con los datos de la base en el "
    "momento de generarlas. Periodo agrupa las reglas de Hoy, Semana (lunes a domingo), Mes, Todo y Rango (RN-26).",
    "Cuenta reemplaza al PIN de la versión 1.0: guarda la huella PBKDF2 con sal de la contraseña, nunca el texto. Dispositivo guarda el nombre del "
    "celular, la sociedad («Hermanos Araya») y el dueño. RegistroBitacora no se edita ni se borra (RN-34).",
    "Nombres en el código: las clases del dominio se programan en español y sin tildes (Jornada, Labor, Tarifa, Pago…), igual que las tablas de la base "
    "(jornadas, labores, tarifas, comprobantes, comprobante_jornadas…). Todo registro que sale del celular lleva su uuid, que nunca cambia (RN-18).",
]:
    d.P(t)

d.H(2, "Catálogos iniciales (configuración de la instalación)")
d.P("Datos que la aplicación crea al instalarse, con UUID fijos comunes a todos los celulares (ERS, Apéndice C):")
d.T(["Clase", "Datos iniciales", "Detalle"], [
    ["Cultivo", "Tiquisque, Ayote, Camote, Ñame", "Mismos nombres y UUID que Cálculos de Ventas (C.2)."],
    ["GrupoActividad", "8 grupos", "Preparación de terreno, Semilla, Siembra, Control de maleza, Manejo del cultivo, Cosecha, Transporte, Supervisión (C.3)."],
    ["Actividad", "32 actividades", "20 generales y 12 propias de algún cultivo (C.3); se pueden crear más en la aplicación."],
    ["Cuenta", "3 cuentas", "Andrés Araya Agüero (administrador general), Iván Araya y Edward Araya (personales), sin contraseña hasta activarlas (C.5)."],
    ["Tarifa", "Tarifa N.º 1", "Jornada base 8 h; hora ₡1 200; reconocimiento ₡2 000; extra normal ₡1 300; extra dura ₡2 000; redondeo al millar más cercano (RN-02)."],
    ["Dispositivo", "1 fila", "UUID generado en la primera apertura; sociedad «Hermanos Araya»."],
], [2000, 2300, 5060])

d.H(2, "Catálogo de clases")
d.T(["Clase", "Atributos", "Métodos", "Origen (RF)"],
    [[f"{ETQ[t]} {n}", "\n".join(a.lstrip("- ") for a in at), "\n".join(m.lstrip("+ ") for m in (me or [])) or "—", rf]
     for n, (t, at, me, rf, _, _) in CLASES.items()],
    [2000, 3260, 2600, 1500])
d.P("(C) Clase · (A) Clase abstracta · (E) Enumeración.", size=18, color="5D6D7E")

d.H(2, "Relaciones principales")
d.T(["Relación", "Tipo", "Multiplicidad", "Descripción"], [[f"{a} — {b}", t, m, desc] for a, b, t, m, desc in RELACIONES], [2500, 1400, 1300, 4160])

d.H(2, "Diagrama del modelo de dominio")
d.P("Vista general del modelo de dominio. El archivo de imagen en alta resolución se encuentra en Documentacion/Diagramas/Modelo de Dominio/"
    "Modelo_Dominio.png y se genera con Documentacion/Herramientas/diagrama_dominio.py.")
d.IMG(IMG, 16.5)

d.guardar(SALIDA)
