# -*- coding: utf-8 -*-
"""Genera Documentacion/Casos de Uso.docx a partir de datos_casos_uso.py.
Uso: python generar_casos_uso.py "<ruta>/Casos de Uso.docx"   (los diagramas deben existir en Diagramas/Casos de Usos)"""
import os
import sys
from doc_comun import Documento, FECHA
from datos_casos_uso import CASOS, SOCIO, ADMIN

SALIDA = sys.argv[1]
DIAG = os.path.join(os.path.dirname(os.path.abspath(SALIDA)), "Diagramas", "Casos de Usos")
VERSION = "1.0"

d = Documento("Casos de Uso – Planilla de Campo", "Casos de Uso – Planilla de Campo", "Casos de Uso")
d.PORTADA("Casos de Uso", f"Versión {VERSION} · Basados en la ERS versión 1.15 y las Historias de Usuario v1")
d.HISTORIAL([
    ["1.0", FECHA, "Versión inicial: 26 casos de uso expandidos (CU-01 a CU-26) que cubren los 82 requisitos funcionales vigentes de la ERS 1.15 "
                   "(RF-44 y RF-46 están retirados y RF-53 a RF-55 descartados), con el diagrama general CU-00 y un diagrama por caso."],
])

d.H(1, "Documento de Casos de Uso")
d.P("Aplicación Android Planilla de Campo para el registro y el pago de jornadas agrícolas")
d.P(f"Versión: {VERSION}", after=40)
d.P(f"Fecha: {FECHA}")

d.H(2, "Introducción")
d.P("Los casos de uso se presentan siguiendo el formato de Caso de Uso Expandido, incluyendo ID, nombre, actores, objetivo, precondiciones, flujo principal, "
    "flujos alternativos o de excepción y postcondiciones. Cada caso se acompaña de su diagrama, con los casos que incluye («include») y los que lo "
    "extienden («extend»).")
d.P("La aplicación funciona sin internet en el celular de cada socio de la finca. La usan los tres socios de la sociedad Hermanos Araya, cada uno con su "
    "propia cuenta, para registrar las jornadas de los peones, calcular lo que se les paga, ejecutar y consultar los pagos y generar los informes de planilla. "
    "El trabajador no usa la aplicación: recibe por WhatsApp el resumen de su jornada o su comprobante de pago.")
d.P("El pago de cada jornada se calcula con la tarifa vigente: jornada normal o dura, horas extra sobre la jornada base de 8 h y redondeo al millar más "
    "cercano, todo configurable. Cada jornada se divide en labores (lote + actividad + horas) y el total se reparte entre ellas para conocer el costo de "
    "mano de obra de cada lote y cultivo.")

d.H(2, "Objetivo del documento")
d.P("El objetivo de este documento es describir de forma detallada los casos de uso de la aplicación Planilla de Campo, mostrando cómo interactúan los "
    "socios con el sistema para cumplir cada objetivo de negocio: registrar y calcular jornadas, pagarlas con una constancia firmada, responder reclamos, "
    "analizar el gasto de la planilla y proteger los datos.")
d.P("Además, el documento consolida los requisitos funcionales de la ERS 1.15 en 26 casos de uso agrupados por objetivo, de modo que sirvan de guía para "
    "el diseño de las pantallas, la programación y las pruebas.")
d.P("También permite identificar los actores involucrados, las condiciones necesarias para ejecutar cada caso de uso, los pasos del flujo normal y las "
    "excepciones que la aplicación debe resolver.")

d.H(2, "Alcance del sistema")
d.P("El alcance de este documento se limita a la especificación expandida de 26 casos de uso de la versión 2.0 de Planilla de Campo, que funciona sin "
    "internet en celulares Android 8.0 o superior.")
d.P("Dentro del alcance se incluyen: configuración inicial presencial de cada celular, inicio de sesión con cuentas locales, registro y cálculo de "
    "jornadas con varias labores, historial con periodos y filtros, comprobantes de pago, ejecución y anulación de pagos firmados, pagos realizados y "
    "estado de cuenta, informes en PDF, administración de trabajadores, cultivos, lotes, actividades y tarifas, ayuda, bitácora y copias de seguridad.")
d.P("No forma parte del alcance la sincronización con una base de datos web, el respaldo JSON para el sistema central, los pagos parciales o adelantos ni "
    "la versión para iPhone; quedan como trabajo futuro (Apéndice D de la ERS).")

d.H(2, "Actores del sistema")
for t in [
    "**Socio (administrador de campo):** es el actor principal. Representa a cualquiera de los tres socios (Andrés Araya Agüero, Iván Araya y Edward Araya) "
    "que usa la aplicación en su celular, con su cuenta, para registrar jornadas, pagar, consultar e informar. Todas las cuentas tienen las mismas funciones.",
    "**Administrador general:** es una especialización del Socio (Andrés, el encargado de TI). Además de todo lo del Socio, configura cada celular en "
    "persona, restablece contraseñas, activa y desactiva cuentas, recupera su cuenta con el código del celular y autoriza la restauración de una copia.",
    "**Trabajador:** es un actor secundario humano. No usa la aplicación: recibe el resumen de su jornada o su comprobante de pago por WhatsApp y puede "
    "reclamar un pago, que se responde con el estado de cuenta y el comprobante guardado.",
    "**Base de datos local (SQLite):** es un componente del sistema que guarda en el celular, al momento y sin internet, cuentas, catálogos, tarifas, "
    "jornadas, pagos, copias y bitácora (planilla_campo.db).",
    "**Menú de compartir de Android:** es un actor secundario del sistema operativo (ACTION_SEND) por el que salen los textos, las imágenes, los PDF y las "
    "copias de seguridad hacia otras aplicaciones.",
    "**WhatsApp:** es un actor secundario externo que recibe los resúmenes, los comprobantes y los informes para enviarlos al trabajador o a los socios.",
    "**Google Drive:** es un sistema externo que recibe las copias de seguridad desde el menú de compartir y las sube cuando hay internet; de ahí se toman "
    "para restaurar.",
]:
    d.B(t)

d.H(2, "Diagrama general de casos de uso")
d.P("Diagrama CU-00: vista general de los 26 casos de uso. El Administrador general hereda todos los casos del Socio. La imagen en alta resolución se "
    "encuentra en Documentacion/Diagramas/Casos de Usos/CU-00_General.png.")
d.IMG(os.path.join(DIAG, "CU-00_General.png"), 15.5)

d.H(2, "Casos de Uso Expandidos")
d.TITULO_AZUL("Nota metodológica")
d.P("El presente documento contiene la especificación expandida de los casos de uso de la aplicación Planilla de Campo. Los casos se agrupan por objetivo "
    "del usuario y no por pantalla: un caso puede cubrir varios requisitos funcionales (RF) de la ERS. Los flujos alternativos se numeran FA-01, FA-02… "
    "dentro de cada caso e indican el paso del flujo principal en que ocurren. Las reglas de negocio (RN) se citan entre paréntesis.")
d.TITULO_AZUL("Mapa de trazabilidad Caso de Uso → Requerimientos Funcionales")
d.T(["ID", "Nombre del Caso de Uso", "RF cubiertos"], [[c["id"], c["nombre"], ", ".join(c["rf"])] for c in CASOS], [1100, 3900, 4360])

for c in CASOS:
    d.SALTO()
    d.TITULO_AZUL(f'{c["id"]} - {c["nombre"]}', antes=0)
    d.IMG(os.path.join(DIAG, f'{c["id"]}.png'), 16)
    actor = "Socio (administrador de campo)" if c["actor"] == SOCIO else c["actor"]
    otros = [("Socio dueño del celular" if c["id"] == "CU-01" else "Socio (administrador de campo)") if o == SOCIO else o for o in c["otros"]]
    sec = ", ".join(otros + [("Base de datos local (SQLite)" if s == "Base de datos local" else s) for s in c["sec"]])
    d.T(None, [
        ["ID del caso de uso", c["id"]],
        ["Nombre", c["nombre"]],
        ["Actor principal", actor],
        ["Actores secundarios", sec],
        ["Objetivo", c["objetivo"]],
        ["Precondiciones", c["pre"]],
        ["Flujo principal de eventos", "\n".join(f"{i}. {p}" for i, p in enumerate(c["flujo"], 1))],
        ["Flujos alternativos / excepción", "\n".join(f"- {a}" for a in c["alternos"])],
        ["Postcondiciones", c["post"]],
        ["Requisitos (ERS 1.15)", ", ".join(c["rf"])],
    ], [2500, 6860], cabeza_lateral=True)

d.SALTO()
d.H(2, "Reglas generales del sistema")
for t in [
    "Nada de la aplicación se usa sin una sesión iniciada. Las tres cuentas de los socios vienen con la aplicación y cada celular se configura una sola vez, "
    "en persona, con el administrador general. La sesión se bloquea tras 60 minutos sin uso y una cuenta se bloquea 5 minutos tras 5 contraseñas equivocadas.",
    "Las acciones delicadas (cambiar la tarifa, eliminar una jornada, ejecutar o anular un pago y cambiar el nombre de la sociedad) piden de nuevo la "
    "contraseña de quien tiene la sesión. Las contraseñas se guardan solo como huella PBKDF2 con sal.",
    "Un trabajador tiene a lo sumo una jornada por día. La jornada es Normal o Dura para todo el día, sus labores suman exactamente las horas del día "
    "(de 0.5 a 16 h, en medias horas) y no se guarda mientras no cuadren.",
    "El pago se calcula sobre el total de horas del día con la tarifa vigente en el módulo core (aritmética decimal exacta), se redondea según la tarifa y "
    "se reparte entre las labores en proporción a sus horas, al colón, para el costo por lote, cultivo y actividad.",
    "Cambiar los precios crea una tarifa nueva; una tarifa usada no se modifica. Cada jornada conserva su tarifa y, si se corrige, se recalcula con ella.",
    "Toda jornada nace pendiente y pasa a pagada al ejecutar un pago que la incluye. Un pago es una constancia permanente: no se borra ni se modifica, "
    "solo se anula con motivo, y guarda una copia de lo pagado. Una jornada pagada no se corrige ni se elimina sin anular antes el pago.",
    "El total de un comprobante o informe es la suma de los totales ya redondeados de cada jornada; no se vuelve a redondear ni se recalculan extras por semana.",
    "Los trabajadores, cultivos, lotes y actividades con jornadas no se eliminan: se desactivan. Todo registro tiene un UUID que nunca cambia.",
    "Los informes en PDF se llenan en el momento con los datos de la base, en tres plantillas fijas (informe general, estado de cuenta y comprobante); "
    "nadie los edita a mano.",
    "La aplicación no pide internet ni permisos: comparte con el menú nativo de Android. La copia de seguridad semanal es la base completa y se envía a "
    "Google Drive, que la sube cuando hay señal.",
    "Cada acción importante queda en la bitácora con la cuenta, la fecha y la hora; la bitácora no se edita ni se borra.",
]:
    d.P(t)

d.guardar(SALIDA)
