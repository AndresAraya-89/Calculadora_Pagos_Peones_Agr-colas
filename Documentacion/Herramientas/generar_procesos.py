# -*- coding: utf-8 -*-
"""Genera Documentacion/Procesos.docx a partir de datos_procesos.py (los diagramas deben existir en Diagramas/Procesos).
Uso: python generar_procesos.py "<ruta>/Procesos.docx" """
import os
import sys
from doc_comun import Documento, FECHA
from datos_procesos import PROCESOS, OPERATIVO, APOYO, GESTION

SALIDA = sys.argv[1]
DIAG = os.path.join(os.path.dirname(os.path.abspath(SALIDA)), "Diagramas", "Procesos")
VERSION = "1.0"
P = {p["id"]: p for p in PROCESOS}

d = Documento("Procesos – Planilla de Campo", "Diagramas de Procesos – Planilla de Campo", "Diagramas de Procesos")
d.PORTADA("Diagramas de Procesos", f"Versión {VERSION} · Basados en la ERS versión 1.15 y los Casos de Uso 1.0")
d.HISTORIAL([[VERSION, FECHA, "Versión inicial: 11 procesos (3 operativos, 6 de apoyo y 2 de gestión), cada uno con su ficha y su diagrama."]])

d.H(3, "Documento de Diagramas de Procesos")
d.P("Aplicación Android Planilla de Campo para el registro y el pago de jornadas agrícolas")
d.P(f"Versión: {VERSION}", after=40)
d.P(f"Fecha: {FECHA}")

d.H(3, "Introducción y Nota Metodológica")
d.P("Los diagramas de procesos se presentan como un insumo para el modelado del sistema y siguen la notación de diagramas de actividad. Su propósito no es "
    "repetir cada caso de uso, sino mostrar cómo fluye el trabajo de la planilla en la finca: desde la jornada del peón hasta su pago, la constancia, "
    "el informe a los socios y la protección de los datos.")
d.P("Por esta razón, en este documento varios casos de uso se agrupan dentro de un solo proceso integral (por ejemplo, todo el pago a un trabajador, "
    "que reúne la búsqueda de lo que se le debe, el comprobante, la firma y el envío).")
d.P("Sobre la técnica de diagramación, todos los procesos usan la notación de «activity diagram». La diferencia práctica aplicada es la siguiente:")
d.B("**Flujograma:** se utiliza para lógicas lineales con decisiones, donde existe un solo responsable. Se diagrama sin carriles.")
d.B("**Diagrama de Actividad UML:** se emplea cuando el flujo cruza entre varios actores. Utiliza carriles (uno por actor) para mostrar quién hace cada paso.")
d.P("Notación: el círculo negro es el inicio; el círculo con borde, el fin; el hexágono, una decisión con sus salidas rotuladas; el rombo pequeño, la "
    "unión de caminos; las flechas que vuelven hacia arriba indican que el paso se repite.")

d.H(3, "Objetivo del documento")
d.P("El objetivo de este documento es describir de forma gráfica y detallada los flujos de trabajo operativos, de apoyo y de gestión de la planilla de "
    "la finca de Hermanos Araya, tal como los resuelve la aplicación Planilla de Campo.")
d.P("Asimismo, busca complementar los requerimientos funcionales y los casos de uso con una perspectiva de negocio, mostrando las entradas, las salidas y "
    "los actores de cada proceso, y su trazabilidad con la ERS 1.15 y los Casos de Uso 1.0.")

d.H(3, "Alcance del modelado de procesos")
d.P("El alcance de este documento comprende el modelado de 11 procesos de la planilla agrícola: el registro y el cálculo de las jornadas, el pago y su "
    "constancia, la atención de reclamos, la administración de catálogos, la seguridad de las cuentas y los datos, la definición de la tarifa y el "
    "análisis de la planilla.")
d.P("La capa de gestión es intencionalmente delgada: los precios se deciden en reunión de los socios (P9) y la aplicación solo los aplica; el análisis (P10) "
    "se apoya en el informe en PDF. La sincronización con una base de datos web y el sistema central quedan fuera, como trabajo futuro.")

d.H(3, "Inventario y Cuadro Resumen de Clasificación")
d.P("El inventario consta de 11 procesos distribuidos según su naturaleza:")
d.B("**3 Procesos Operativos:** representan el núcleo de la planilla: el registro y cálculo de la jornada, el pago a los trabajadores y la asignación de "
    "labores con el reparto del costo.")
d.B("**6 Procesos de Apoyo:** brindan el soporte para que la planilla sea confiable: corrección de jornadas, atención de reclamos, catálogos, copia de "
    "seguridad, configuración y acceso, y anulación de pagos.")
d.B("**2 Procesos de Gestión:** representan el nivel de decisión: la tarifa acordada por los socios y el análisis gerencial con el informe de planilla.")
d.P("A continuación, se detalla la clasificación técnica de cada proceso modelado:")
corto = {OPERATIVO: "Operativo", APOYO: "Apoyo", GESTION: "Gestión"}
orden = ["P1", "P2", "P3", "P4", "P5", "P6", "P7", "P8", "P11", "P9", "P10"]
d.T(["Tipo", "ID", "Proceso", "Técnica sugerida"], [[corto[P[i]["tipo"]], i, P[i]["nombre"], P[i]["tecnica"]] for i in orden], [1500, 800, 4060, 3000])


def proceso(p):
    d.H(2, f'{p["id"]} — {p["nombre"]}')
    d.IMG(os.path.join(DIAG, f'{p["id"]}.png'), 14.5 if p["carriles"] else 11.5)
    d.T(None, [
        ["Tipo", p["tipo"]],
        ["Entradas", p["entradas"]],
        ["Salidas", p["salidas"]],
        ["Actores", p["actores"]],
        ["RF cubiertos", p["rf"]],
        ["Casos de uso", p["cu"]],
        ["Técnica", p["nota"]],
    ], [2300, 7060], cabeza_lateral=True)


for titulo, ids in [("1. Procesos Operativos (Clave)", ["P1", "P2", "P3"]),
                    ("2. Procesos de Apoyo (Soporte)", ["P4", "P5", "P6", "P7", "P8", "P11"]),
                    ("3. Procesos de Gestión (Estratégicos)", ["P9", "P10"])]:
    d.SALTO()
    d.H(1, titulo)
    for k, i in enumerate(ids):
        if k:
            d.SALTO()
        proceso(P[i])

d.guardar(SALIDA)
