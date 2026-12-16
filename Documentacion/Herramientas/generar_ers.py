# -*- coding: utf-8 -*-
"""Genera Documentacion/ERS.docx de Planilla de Campo usando como machote la ERS de Cálculos de Ventas
(se conservan estilos, numeración de viñetas, márgenes y pie de página; se reemplaza todo el contenido)."""
import sys
from xml.sax.saxutils import escape
import docx
from docx.oxml import parse_xml

MACHOTE = r"C:\Users\User\Desktop\Calculos_Ventas\Documentacion\ERS.docx"
SALIDA = sys.argv[1]
PROTOTIPO = "https://claude.ai/artifact/VyYEoQcTz4H1Prtz9Xbi7U"

W = 'xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main"'
AZUL = "1A5276"
TEXTO = "1F2D3D"

d = docx.Document(MACHOTE)
body = d.element.body
sect = body[-1]
for el in list(body):
    if el is not sect:
        body.remove(el)

# Pie de página
for t in d.sections[0].footer._element.iter("{http://schemas.openxmlformats.org/wordprocessingml/2006/main}t"):
    if "Cálculos de Ventas" in (t.text or ""):
        t.text = "ERS – Planilla de Campo · Página "
cp = d.core_properties
cp.title = "ERS – Planilla de Campo"
cp.subject = "Especificación de Requerimientos del Software"
cp.author = "Andrés Araya Agüero"


def add(xml):
    sect.addprevious(parse_xml(xml))


def r(texto, bold=False, color=None, size=None, font="Arial"):
    rpr = f'<w:rFonts w:ascii="{font}" w:cs="{font}" w:eastAsia="{font}" w:hAnsi="{font}"/>'
    if bold:
        rpr += "<w:b/><w:bCs/>"
    if color:
        rpr += f'<w:color w:val="{color}"/>'
    if size:
        rpr += f'<w:sz w:val="{size}"/><w:szCs w:val="{size}"/>'
    return f'<w:r><w:rPr>{rpr}</w:rPr><w:t xml:space="preserve">{escape(texto)}</w:t></w:r>'


def runs(texto, **kw):
    """**negrita** dentro del texto."""
    partes = texto.split("**")
    return "".join(r(p, bold=(i % 2 == 1), **kw) for i, p in enumerate(partes) if p)


def P(texto, after=120, line=300, jc=None, **kw):
    j = f'<w:jc w:val="{jc}"/>' if jc else ""
    add(f'<w:p {W}><w:pPr><w:spacing w:after="{after}" w:line="{line}"/>{j}</w:pPr>{runs(texto, **kw)}</w:p>')


def VACIO():
    add(f"<w:p {W}/>")


def SALTO():
    add(f'<w:p {W}><w:r><w:br w:type="page"/></w:r></w:p>')


def H(nivel, texto):
    add(f'<w:p {W}><w:pPr><w:pStyle w:val="Heading{nivel}"/></w:pPr>{r(texto)}</w:p>')


def B(texto):
    add(f'<w:p {W}><w:pPr><w:pStyle w:val="ListParagraph"/><w:numPr><w:ilvl w:val="0"/><w:numId w:val="2"/></w:numPr>'
        f'<w:spacing w:after="80" w:line="290"/></w:pPr>{runs(texto)}</w:p>')


def REQ(ident, titulo, campos):
    add(f'<w:p {W}><w:pPr><w:keepNext/><w:spacing w:after="80" w:before="200"/></w:pPr>'
        f'{r(ident + " — " + titulo, bold=True, color=AZUL, size=23)}</w:p>')
    for i, (etq, txt) in enumerate(campos):
        corto = etq in ("Prioridad", "Estado")
        sp = '<w:spacing w:after="40"/>' if corto else '<w:spacing w:after="120" w:line="300"/>'
        add(f'<w:p {W}><w:pPr>{sp}</w:pPr>{r(etq + ":", bold=True)}{runs(" " + txt)}</w:p>')


def CODIGO(lineas):
    for ln in lineas:
        add(f'<w:p {W}><w:pPr><w:shd w:fill="F2F6FA" w:color="auto" w:val="clear"/><w:spacing w:after="0" w:line="240"/>'
            f'<w:ind w:left="240"/></w:pPr>{r(ln if ln else " ", color=TEXTO, size=18, font="Consolas")}</w:p>')
    VACIO()


def T(cabeza, filas, anchos):
    borde = '<w:tcBorders>' + "".join(f'<w:{b} w:val="single" w:color="B9CFE3" w:sz="4"/>' for b in ("top", "left", "bottom", "right")) + '</w:tcBorders>'
    mar = '<w:tcMar><w:top w:type="dxa" w:w="80"/><w:left w:type="dxa" w:w="120"/><w:bottom w:type="dxa" w:w="80"/><w:right w:type="dxa" w:w="120"/></w:tcMar>'

    def celda(txt, ancho, fondo=None, bold=False, color=TEXTO):
        shd = f'<w:shd w:fill="{fondo}" w:color="auto" w:val="clear"/>' if fondo else ""
        parrafos = "".join(f'<w:p><w:pPr><w:spacing w:line="260"/></w:pPr>{runs(t, color=color, size=20) if not bold else r(t, bold=True, color=color, size=20)}</w:p>'
                           for t in str(txt).split("\n"))
        return f'<w:tc><w:tcPr><w:tcW w:type="dxa" w:w="{ancho}"/>{borde}{shd}{mar}</w:tcPr>{parrafos}</w:tc>'

    xml = (f'<w:tbl {W}><w:tblPr><w:tblW w:type="dxa" w:w="{sum(anchos)}"/><w:tblBorders>'
           + "".join(f'<w:{b} w:val="single" w:color="auto" w:sz="4"/>' for b in ("top", "left", "bottom", "right", "insideH", "insideV"))
           + '</w:tblBorders></w:tblPr><w:tblGrid>' + "".join(f'<w:gridCol w:w="{a}"/>' for a in anchos) + '</w:tblGrid>')
    xml += '<w:tr><w:trPr><w:tblHeader/></w:trPr>' + "".join(celda(c, a, AZUL, True, "FFFFFF") for c, a in zip(cabeza, anchos)) + '</w:tr>'
    for i, fila in enumerate(filas):
        fondo = "EBF5FB" if i % 2 == 1 else None
        xml += '<w:tr>' + "".join(celda(c, a, fondo, j == 0) for j, (c, a) in enumerate(zip(fila, anchos))) + '</w:tr>'
    xml += '</w:tbl>'
    add(xml)
    VACIO()


def FUNCIONES(filas):
    T(["ID", "Función", "Descripción"], filas, [1250, 2650, 5460])


def RESTRICCIONES(filas):
    T(["ID", "Restricción", "Descripción"], filas, [1100, 2600, 5660])


POR_IMPL = ("Estado", "Por implementar")
POR_CONF = ("Estado", "Por implementar (regla por confirmar, ver Apéndice E)")
DE_V1 = ("Estado", "Implementado en la versión 1.0 (XML); se migra a Compose en la 2.0")
DESCARTADO = ("Estado", "Descartado en la ERS 1.3: la 1.0 se desinstala (RT-08) y no deja datos que pasar")
RETIRADO = ("Estado", "Retirado en la ERS 1.12: el JSON pasa a trabajo futuro (Apéndice D)")
ALTA, MEDIA, BAJA = ("Prioridad", "Alta"), ("Prioridad", "Media"), ("Prioridad", "Baja")

# ───────────────────────── Portada ─────────────────────────
add(f'<w:p {W}><w:pPr><w:spacing w:before="2400"/></w:pPr></w:p>')
add(f'<w:p {W}><w:pPr><w:spacing w:after="240"/><w:jc w:val="center"/></w:pPr>{r("Especificación de Requerimientos del Software (ERS)", True, AZUL, 40)}</w:p>')
add(f'<w:p {W}><w:pPr><w:spacing w:after="600"/><w:jc w:val="center"/></w:pPr>{r("Planilla de Campo – App Android para el registro y el pago de jornadas agrícolas", color=TEXTO, size=28)}</w:p>')
for linea in ["Versión: 1.15", "Fecha: Diciembre, 2026", "Elaborado por: Andrés Araya Agüero", "Stakeholder: Socios de la finca (administrador de campo)"]:
    add(f'<w:p {W}><w:pPr><w:spacing w:after="80"/><w:jc w:val="center"/></w:pPr>{r(linea, size=24)}</w:p>')
SALTO()

H(1, "Historial de versiones")
T(["Versión", "Fecha", "Cambios"], [
    ["1.0", "Diciembre, 2026",
     "Versión inicial de la ERS, para la versión 2.0 de la aplicación. La calculadora de la versión 1.0 pasa a ser un registro formal: "
     "base de datos SQLite con trabajadores, cultivos, catálogo compartido de actividades, jornadas con varias labores (cultivo + actividad + horas), "
     "historial con totales por trabajador y por cultivo, tarifas con historial, respaldo JSON con identificadores únicos para el futuro sistema "
     "central de la empresa y migración desde la versión 1.0 sin perder la configuración. Mismo stack y metodología que Cálculos de Ventas."],
    ["1.1", "Diciembre, 2026",
     "Lotes dentro de cada cultivo (Ñame 1, Ñame 2): el cultivo es la especie, común con Cálculos de Ventas, y ya no tiene «tipo»; las labores "
     "se registran por lote. Horas del día (empiezan en 8 h; se cambian con + y −) con control de las horas que faltan por asignar. Labores agrupadas por lote en la "
     "pantalla. Descripción del día automática, agrupada por lote; el texto libre pasa a ser una nota adicional. Nuevos RF-56 a RF-59 y RN-22 a RN-24; "
     "RF-06, RF-08, RF-13, RF-14, RF-18, RF-29, RF-32, RF-33, RF-42, RN-09, RN-14, RN-16, RN-18 y RN-20 ajustados. Base de datos: tabla lotes y "
     "columnas horas, descripcion y nota en jornadas. Actividad inicial «Cargar». Ejemplo real A.6 (jornada del lunes 7 de diciembre)."],
    ["1.2", "Diciembre, 2026",
     "Respuestas de los socios: se usa «lote»; cada lote guarda su fecha de siembra; las horas del día empiezan en 8 h; se pueden registrar días anteriores eligiendo la fecha; el teléfono del trabajador es opcional y no se muestra al registrar jornadas; sin cédula por ahora. Actividades generales (de todos los cultivos) y propias de un cultivo: nuevo RN-25 y columna actividades.general. La 1.0 instalada es el APK de GitHub Actions: la 2.0 se instala desinstalando la 1.0 (RT-08). RF-03, RF-04, RF-22, RF-25, RF-27, RF-31, RF-32, RF-59, RN-14, RN-17, RN-22 y RP-06 ajustados."],
    ["1.3", "Diciembre, 2026",
     "Historial: selector desplegable de periodo (hoy, semana, mes, todo o rango de fechas desde–hasta) y búsqueda por trabajador. Informe general del periodo y comprobante de pago por trabajador, que se comparte como imagen. Nuevos RF-60 a RF-63, RN-26 y RN-27, RP-09; RF-17, RF-18, RF-44, RF-45 y RT-06 ajustados. Base de datos: tablas comprobantes y comprobante_jornadas (por confirmar). Ejemplo A.7. Confirmado: una sola jornada por trabajador y día (RN-12, RF-16). Los socios enviarán la lista de actividades para cargarla como datos iniciales. Se descarta la migración desde la 1.0 (Módulo 10, RF-53 a RF-55)."],
    ["1.4", "Diciembre, 2026",
     "Jornadas: búsqueda del trabajador por nombre con sugerencias que muestran lo que se le debe en el periodo; al elegir una se abre su comprobante para verlo, compartirlo o pagarlo. Estado de pago de cada jornada (pendiente o pagada): el comprobante se marca como pagado («cancelado») y sus jornadas dejan de aparecer como deuda; un pago se puede anular con PIN. Nuevos RF-64 a RF-66 y RN-28 a RN-30; RF-17, RF-18, RF-20, RF-21, RF-61 y RF-63 ajustados. Base de datos: comprobantes con fecha de pago y anulación, y disparador contra pagos dobles. JSON con estado_pago y comprobantes."],
    ["1.5", "Diciembre, 2026",
     "Confirmado: la semana va de lunes a domingo, porque a veces se trabaja el domingo (cosechas o fuerza mayor). El comprobante lleva el nombre de la sociedad, «Hermanos Araya», editable en Administración. Nuevo RF-67; RN-26 y RF-61 ajustados; dispositivo guarda el nombre de la sociedad."],
    ["1.6", "Diciembre, 2026",
     "Cuentas de usuario e inicio de sesión obligatorio (usuario y contraseña), locales en cada celular: una cuenta de administrador general por celular y cuentas personales de los socios, todas con las mismas funciones; el administrador general además crea cuentas y restablece contraseñas. El PIN de administración se reemplaza por la confirmación con la contraseña. «Ejecutar pago»: el pago se firma con el nombre de la cuenta y su contraseña. Auditoría de quién registra, corrige, paga y anula. Nuevo Módulo 11 (RF-68 a RF-76) y RN-31 a RN-35; RF-21, RF-34, RF-50, RF-51, RF-61, RF-63, RF-66 y RF-67 ajustados. Base de datos: tablas usuarios y bitacora; columnas de autoría en jornadas, tarifas y comprobantes."],
    ["1.7", "Diciembre, 2026",
     "Respuestas del usuario sobre las cuentas: las cuentas personales las crea solo el administrador general, con una contraseña temporal que genera la aplicación; al primer ingreso, y después de cada restablecimiento, el socio está obligado a cambiarla (nuevo RF-77 y RN-36). Bloqueo por inactividad de 60 minutos. La firma del pago lleva el nombre completo y el usuario de la cuenta; el trabajador no firma, se le envía la imagen. Nueva columna comprobantes.pagado_por_usuario. Se cierran tres puntos del Apéndice E."],
    ["1.8", "Diciembre, 2026",
     "Las tres cuentas (Andrés Araya Agüero, administrador general; Iván Araya y Edward Araya, personales) vienen con la aplicación, con UUID fijos (Apéndice C.5); ya no se crean cuentas en el celular. Configuración inicial presencial: el administrador general activa su cuenta y luego la del dueño del celular, cada una con su contraseña generada, que se cambia al entrar. Solo la cuenta del dueño se activa en la configuración; las demás, solo con el administrador general (RN-37). RF-68, RF-70, RF-71, RF-72, RF-75, RN-33 y C.4 ajustados; columnas usuarios.activada_en y dispositivo.dueno_id."],
    ["1.9", "Diciembre, 2026",
     "Lista real de actividades enviada por los socios (Apéndice C.3): 21 actividades, 16 generales y 5 propias (seleccionar semilla, picar semilla, cortar semilla, aporcar y cortar ayote). «Fumigar» se llama ahora «Aplicar insecticidas» y los ejemplos usan actividades reales. Se cierra el punto de las actividades del Apéndice E."],
    ["1.10", "Diciembre, 2026",
     "Nombre y logo escogidos por los socios: la aplicación se llama «Planilla de Campo» (antes «Pago de Peones») y su logo es el sol sobre los lomillos (nuevo RP-10). Se corrige la sección 2.1: la aplicación no usa cuentas en línea, pero sí cuentas locales (Módulo 11)."],
    ["1.11", "Diciembre, 2026",
     "Lista definitiva de actividades de los socios, ordenada en 8 grupos (preparación de terreno, semilla, siembra, control de maleza, manejo del cultivo, cosecha, transporte y supervisión): 32 actividades, 20 generales y 12 propias (Apéndice C.3). Nuevos RN-38 y RF-78 (grupos de actividades) y tabla grupos_actividad. Algunos nombres cambian: «Aplicar insecticida», «Seleccionar producto», «Cargar y acomodar sacos», «Supervisar trabajo»."],
    ["1.12", "Diciembre, 2026",
     "Se retira el respaldo JSON de la 2.0 (RF-44 y RF-46 pasan a trabajo futuro, Apéndice B queda como propuesta y se quita la tabla respaldos). Compartir pasa a llamarse Informes: nuevo informe de planilla en PDF con filtros de periodo, trabajador y estado de pago, con vista previa y para compartir por WhatsApp (RF-79, RF-80, RN-39, RT-10, RP-11); el comprobante de pago también se puede compartir en PDF (RF-81). Botón «+ Nueva actividad» en el selector de labores (RF-78)."],
    ["1.13", "Diciembre, 2026",
     "Pagos como constancia permanente: pantalla Pagos realizados (RF-82) y estado de cuenta del trabajador por semana, para responder un reclamo de «esa semana no me la pagaste» (RF-83). Nueva RN-40: un pago nunca se borra ni se modifica, solo se anula, y su comprobante guarda una copia de cada jornada pagada. Disparadores nuevos en comprobantes, comprobante_jornadas y jornadas. Tres plantillas fijas de PDF que se llenan con los datos de la base: informe general, estado de cuenta de un trabajador y comprobante de pago (RF-84); el informe general de un mes agrega el gasto por semana y por trabajador y semana, los pagos del periodo y el detalle como anexo. Ejemplos A.9 y A.10 y PDF de ejemplo de un mes con 6 trabajadores."],
    ["1.14", "Diciembre, 2026",
     "Se confirma el reparto al colón (RN-11), por trazabilidad. Copia de seguridad completa de la base de datos que se comparte a Google Drive con un botón semanal, sin internet en la aplicación, con aviso a los 7 días y restauración desde la copia en la configuración inicial y en Administración (RF-85 a RF-87, RN-41, RT-11); vuelve la tabla respaldos. La sincronización automática con una base de datos web y sus copias en Drive quedan como trabajo futuro (Apéndice D)."],
    ["1.15", "Diciembre, 2026",
     "Se cierran los puntos por confirmar: la corrección de una jornada se recalcula con su tarifa original (RF-20); el domingo se paga con la misma tarifa por ahora (RN-42); Android 8.0 o superior (RT-01); el APK lo más liviano posible, con una meta de referencia de 10 MB (RNF-11). El Apéndice E queda sin puntos abiertos."],
], [1100, 1700, 6560])

# ───────────────────────── 1. Introducción ─────────────────────────
H(1, "1. Introducción")
H(2, "1.1 Propósito")
P("El presente documento constituye la Especificación de Requisitos de Software (ERS) del sistema **Planilla de Campo** (en la versión 1.0 se llamaba «Pago de Peones»), una aplicación móvil para Android "
  "que calcula y registra el pago diario de los peones agrícolas de la finca, según las horas trabajadas, el tipo de jornada (normal o dura) y las labores "
  "realizadas en cada cultivo. Sigue la práctica recomendada IEEE 830-1998 y la misma metodología de trabajo del proyecto Cálculos de Ventas.")
P("El documento está dirigido a los socios de la finca, al administrador de campo que usa la aplicación, al equipo de desarrollo y a quien construya "
  "más adelante el sistema central de la empresa, que recibirá los datos de esta aplicación y de Cálculos de Ventas.")

H(2, "1.2 Ámbito del Sistema")
P('Nombre del sistema: "Planilla de Campo" – Aplicación Android para el registro y el pago de jornadas agrícolas. Logo: el sol que sale sobre los lomillos (RP-10).')
P("La **versión 1.0** (noviembre de 2026) es una calculadora: el usuario elige si la jornada fue normal o dura, escribe las horas y la aplicación muestra "
  "el desglose y el total redondeado, que se puede compartir por WhatsApp. No guarda ningún cálculo: solo la configuración de precios, en el propio teléfono.")
P("La **versión 2.0**, que especifica este documento, convierte la calculadora en un registro formal y escalable. Cada cálculo se guarda en una base de "
  "datos SQLite dentro del teléfono y queda asociado a un trabajador, a una fecha (hoy por defecto, o un día anterior), a las horas del día (normalmente 8) y a una o varias "
  "labores: un lote de un cultivo (por ejemplo, Camote 1), una actividad (por ejemplo, Aplicar insecticida) y sus horas. Un trabajador puede laborar el mismo día en "
  "varios lotes y varias actividades; con ellas se arma sola la descripción de lo que se hizo. El pago se calcula sobre las horas del día y se reparte "
  "entre las labores para conocer el costo de cada lote y de cada cultivo. Las tarifas guardan su historial y cada jornada conserva la tarifa con que se calculó.")
P("Para los socios, la aplicación genera el informe de planilla en PDF: cuánto se gastó en mano de obra en un periodo, en total, por trabajador, por cultivo, "
  "por lote y por grupo de actividades, con lo pagado y lo pendiente. Cada registro lleva un identificador único (UUID) para conectarlo, en una versión futura, "
  "al sistema central de la empresa (Apéndice D).")
P("El sistema no calcula cargas sociales, aguinaldo, vacaciones ni planillas de la CCSS; no maneja adelantos ni pagos parciales; no envía datos a otros sistemas; y no sincroniza "
  "por internet. Esos temas quedan como trabajo futuro (Apéndice D).")

H(2, "1.3 Definiciones, Acrónimos y Abreviaturas")
for t in [
    "**ERS:** Especificación de Requisitos de Software basada en el estándar IEEE 830-1998.",
    "**RF / RNF:** Requisito Funcional / Requisito No Funcional.",
    "**RN / RT / RP:** Restricción de Negocio / Restricción Técnica / Restricción de Presentación de datos.",
    "**S:** Suposición; condición que se asume verdadera para que el sistema funcione.",
    "**Stakeholder:** Persona con interés directo en el sistema; aquí, los socios de la finca.",
    "**Administrador de campo:** Socio o encargado que dirige el trabajo en la finca y registra las jornadas en su celular.",
    "**Trabajador (peón):** Persona a quien se le paga por jornada. Se registra con nombre, apellidos, teléfono, fecha de registro y estado.",
    "**Jornada:** Trabajo de un trabajador en una fecha. Tiene un tipo (normal o dura), una o varias labores y un total a pagar.",
    "**Jornada base:** Cantidad de horas de una jornada completa (8 h por defecto). Sobre ella se cuentan las horas extra.",
    "**Jornada normal / dura:** Tipo de esfuerzo de todo el día. La jornada dura suma un reconocimiento y paga las horas extra a otra tarifa.",
    "**Reconocimiento:** Monto adicional que se paga por una jornada dura completa (₡2 000 por defecto).",
    "**Horas extra:** Horas del día por encima de la jornada base. La aplicación las detecta sola.",
    "**Horas del día:** Horas que trabajó el trabajador en la jornada, normalmente 8 (a veces más, por ejemplo 10). Las horas de las labores deben sumar exactamente esa cantidad.",
    "**Labor:** Parte de una jornada: un lote, una actividad y sus horas (ej. Camote 1 · Aplicar insecticida · 4 h).",
    "**Cultivo:** Especie que se siembra en la finca (ñame, tiquisque, camote, ayote…); en la finca también se le dice «tipo de cultivo». Es el mismo catálogo de Cálculos de Ventas.",
    "**Lote:** Siembra identificada de un cultivo en un sector de la finca (ej. Ñame 1 y Ñame 2). Las labores se registran por lote; los socios saben a qué sector corresponde cada uno.",
    "**Sector:** Zona de la finca donde está un lote. Se puede anotar en la descripción del lote.",
    "**Actividad:** Trabajo que se hace en uno o varios cultivos (sembrar semilla, sellar, limpiar con machete, aplicar insecticida, cosechar…). Pertenece a un grupo (preparación de terreno, semilla, siembra, control de maleza, manejo del cultivo, cosecha, transporte o supervisión). Se registra una sola vez en un catálogo compartido. Puede ser **general** (de todos los cultivos) o **propia** de los cultivos que se le marquen; vale para todos sus lotes.",
    "**Descripción del día:** Texto que la aplicación arma sola con los lotes y las actividades de la jornada (ej. «Camote 1: abonar (2 h) y aplicar insecticida (4 h). Ñame 1: cargar y acomodar sacos (4 h).»).",
    "**Tarifa:** Conjunto de precios y opciones de redondeo vigente desde una fecha. Cada cambio crea una tarifa nueva; las anteriores no se modifican.",
    "**Subtotal:** Monto exacto de la jornada antes del redondeo.",
    "**Total a pagar:** Subtotal redondeado según la tarifa; es lo que se le paga al trabajador.",
    "**Reparto por labor:** Parte del total que corresponde a cada labor, proporcional a sus horas. Sirve para conocer el costo de cada cultivo y actividad.",
    "**UUID:** Identificador único universal (ej. 0472f455-27af-5e84-8e7f-76b370904758). No se repite entre celulares y no cambia nunca.",
    "**Sistema central:** Sistema futuro de la empresa que recibirá los datos de esta aplicación y de Cálculos de Ventas (trabajo futuro).",
    "**JSON:** Formato de texto estructurado propuesto para el intercambio futuro con el sistema central; no se usa en la 2.0 (Apéndice B).",
    "**PDF:** Documento de páginas fijas que se abre igual en cualquier celular o computadora y se puede imprimir; es el formato del informe de planilla (RF-79).",
    "**Informe de planilla:** Informe gerencial de los socios con el gasto en mano de obra de un periodo (RF-79).",
    "**SQLite:** Base de datos local, guardada en el propio teléfono.",
    "**KMP (Kotlin Multiplatform):** Tecnología para reutilizar el módulo de cálculo en una futura versión de iPhone.",
    "**₡ (colón):** Moneda de Costa Rica.",
]:
    B(t)

H(2, "1.4 Referencias")
for t in [
    "Requisitos de la versión 1.0: Documentacion/Requisitos v1.0 (CLAUDE.md original).md.",
    "Código de la versión 1.0: PayCalculator.kt (reglas de cálculo y redondeo) y PayCalculatorTest.kt (casos de prueba obligatorios).",
    "ERS de Cálculos de Ventas, versión 2.2 (machote de este documento y referencia de la metodología, del stack y del modelo de datos).",
    f"Prototipo de pantallas de la versión 2.0 (canvas de diseño): {PROTOTIPO}",
    "README.md, CLAUDE.md y MEMORY.md del proyecto (descripción, convenciones y decisiones).",
    "GitHub: repositorio del proyecto – https://github.com/AndresAraya-89/Calculadora_Pagos_Peones_Agr-colas",
    "IEEE Std 830-1998, Recommended Practice for Software Requirements Specifications.",
]:
    B(t)

H(2, "1.5 Visión General del Documento")
P("El documento se organiza en las mismas secciones que la ERS de Cálculos de Ventas:")
B("**Introducción:** propósito, ámbito, terminología y referencias.")
B("**Descripción General:** contexto del producto, reglas de pago, funciones, usuarios, restricciones, suposiciones y dependencias.")
B("**Requisitos Específicos:** requisitos funcionales por módulo y requisitos no funcionales, con su prioridad y estado.")
B("**Apéndices:** ejemplos numéricos, propuesta de JSON para el futuro, modelo de datos, trabajo futuro y puntos por confirmar.")
P("Los identificadores (RF, RN, RT, RP, RNF, S) tienen numeración estable: los nuevos se agregan al final y nunca se renumeran, para que la documentación, "
  "el código y las pruebas puedan citarlos sin confusión.")
VACIO()

# ───────────────────────── 2. Descripción General ─────────────────────────
H(1, "2. Descripción General")
H(2, "2.1 Perspectiva del Producto")
P("Planilla de Campo sustituye el cálculo a mano del pago de los peones y, desde la versión 2.0, también la libreta donde se anota quién trabajó, cuántas horas "
  "y en qué. Funciona por completo dentro del teléfono: no requiere internet, cuentas en línea ni servidores. Las cuentas de los socios son locales en cada celular (Módulo 11).")
P("La aplicación permite al administrador de campo:")
for t in [
    "Registrar la jornada de cada trabajador con su fecha (hoy por defecto, o un día anterior), el tipo de jornada, las horas del día y las labores (lote, actividad y horas), con la descripción del día armada sola.",
    "Ver al instante el desglose del pago y el total redondeado, calculados con la tarifa vigente.",
    "Consultar el historial de jornadas y los totales por trabajador y por cultivo de un día, una semana o un rango de fechas.",
    "Administrar trabajadores, cultivos, actividades y tarifas.",
    "Compartir el resumen de una jornada y el comprobante de pago por WhatsApp, y generar el informe de planilla en PDF por periodo y trabajador.",
]:
    B(t)
P("Desde la perspectiva tecnológica, la aplicación usa el mismo stack que Cálculos de Ventas: Kotlin con Jetpack Compose, SQLite con SQLiteOpenHelper y un "
  "módulo **core** en Kotlin puro con toda la lógica de cálculo, redondeo, reparto, formato y armado de los informes, probado con pruebas unitarias y preparado para iPhone.")

H(3, "2.1.1 Reglas de pago por tipo de jornada")
P("El usuario solo elige si la jornada fue **Normal** o **Dura** y registra las horas de cada labor. La aplicación suma las horas del día y detecta sola si hay "
  "horas extra. Con los valores por defecto:")
T(["Caso", "Condición", "Fórmula", "Ejemplo"], [
    ["Normal", "Horas = jornada base (8 h)", "8 × ₡1 200", "₡9 600 → ₡10 000"],
    ["Dura", "Horas = 8 h", "8 × ₡1 200 + ₡2 000", "₡11 600 → ₡12 000"],
    ["Normal con extras", "Más de 8 h", "8 × ₡1 200 + extras × ₡1 300", "10 h: ₡12 200 → ₡12 000"],
    ["Dura con extras", "Más de 8 h", "8 × ₡1 200 + extras × ₡2 000\n(sin reconocimiento; interruptor)", "10 h: ₡13 600 → ₡14 000"],
    ["Menos de la jornada base", "Menos de 8 h", "horas × ₡1 200\n(sin reconocimiento; interruptor)", "6 h: ₡7 200 → ₡7 000"],
], [1900, 1900, 3160, 2400])
P("Todos los valores son editables en Tarifas:")
T(["Parámetro", "Valor por defecto", "Observación"], [
    ["Horas de una jornada base", "8", "Base para contar las horas extra"],
    ["Precio por hora normal", "₡1 200", "Se aplica a las horas base (o a todas si son menos de 8)"],
    ["Reconocimiento por jornada dura", "₡2 000", "Solo en jornada dura de 8 h, salvo interruptores"],
    ["Hora extra en jornada normal", "₡1 300", ""],
    ["Hora extra en jornada dura", "₡2 000", ""],
    ["Sumar reconocimiento en jornada dura con extras", "Apagado", "Interruptor (RN-04)"],
    ["Sumar reconocimiento si trabaja menos de la jornada base", "Apagado", "Interruptor, solo jornada dura (RN-05)"],
    ["Redondeo", "Activo, al millar más cercano", "Unidad ₡100, ₡500 o ₡1 000; modo más cercano, arriba o abajo (RN-07)"],
], [3600, 2200, 3560])

H(3, "2.1.2 Cultivos, lotes y actividades")
P("En la finca hay varias siembras del mismo cultivo, que los socios distinguen con un número: hoy hay dos de ñame, **Ñame 1** y **Ñame 2**. Por eso el "
  "**cultivo** es la especie (Ñame), el mismo de Cálculos de Ventas, y cada siembra es un **lote** de ese cultivo. Las **actividades** se asocian al cultivo y "
  "valen para todos sus lotes: si en el ñame se pica semilla, se puede picar semilla en Ñame 1 y en Ñame 2. Las actividades generales (mecanizar, sembrar semilla, sellar, limpiar con machete, abonar, cosechar, cargar y acomodar sacos…) valen en todos los cultivos. Las actividades se ordenan en 8 grupos, de la preparación del terreno a la supervisión (RN-38, Apéndice C.3).")
T(["Cultivo", "Lotes (ejemplo)", "Actividades propias (además de las 20 generales)"], [
    ["Ñame", "Ñame 1, Ñame 2", "Seleccionar semilla, pelar semilla, picar semilla, curar semilla, juntar varillas"],
    ["Tiquisque", "Tiquisque 1", "Seleccionar semilla, picar semilla, curar semilla, preparar y ensacar semilla, hacer huecos, aporcar, buscar y arrancar"],
    ["Camote", "Camote 1", "Picar semilla, cortar semilla, regar"],
    ["Ayote", "Ayote 1", "Cortar ayote"],
], [1800, 2600, 4960])
H(3, "2.1.3 Una jornada con varias labores")
P("Una jornada es normalmente de 8 horas (a veces más, según el trabajo) y puede tener varias actividades en varios lotes. Primero se eligen las **horas del día**; "
  "después se agregan los lotes y, en cada uno, sus actividades con sus horas. Cada combinación de lote y actividad es una **labor**. La aplicación muestra "
  "cuántas horas faltan por asignar y no deja guardar hasta que las labores sumen exactamente las horas del día.")
P("El pago **no** se calcula por labor: las reglas se aplican a las horas del día, porque las horas extra se cuentan sobre la jornada completa. Después, el "
  "total se reparte entre las labores en proporción a sus horas, para saber cuánto costó cada lote y cada cultivo. Con las labores se arma sola la "
  "**descripción del día**, agrupada por lote.")
P("Ejemplo real (Apéndice A.6): el lunes 7 de diciembre de 2026 un trabajador laboró 10 h en jornada normal: 2 h abonando y 4 h aplicando insecticida en Camote 1, y "
  "4 h cargando en Ñame 1. Pago: 8 × ₡1 200 + 2 × ₡1 300 = ₡12 200 → ₡12 000. Costo: Camote 1 ₡7 200 y Ñame 1 ₡4 800. Descripción del día: "
  "«Camote 1: abonar (2 h) y aplicar insecticida (4 h). Ñame 1: cargar y acomodar sacos (4 h).»")

H(3, "2.1.4 Integración futura con el sistema central")
P("El administrador de campo (casi siempre Iván) registra todo en el campo. En una versión futura los datos se cargarán por medio de una API a un sistema "
  "central de la empresa, junto con los de Cálculos de Ventas; la 2.0 no envía nada, pero se prepara desde ya para que todo calce:")
for t in [
    "Cada registro (trabajador, cultivo, lote, actividad, tarifa, jornada) tiene un **UUID** que se genera en el teléfono y nunca cambia (RN-18).",
    "Los cultivos son los mismos de Cálculos de Ventas, con el **mismo nombre y el mismo UUID fijo** (RN-19, Apéndice C.2).",
    "La estructura de intercambio (JSON) queda propuesta en el Apéndice B para cuando exista el sistema central.",
    "Cada celular se identifica con un UUID y un nombre (ej. «Celular de Iván»), para saber de dónde viene cada dato.",
]:
    B(t)

H(2, "2.2 Funciones del Producto")
H(3, "2.2.1 Inicio")
FUNCIONES([
    ["FI-01", "Resumen del día", "Muestra la fecha de hoy, las jornadas registradas hoy y la suma de sus totales."],
    ["FI-02", "Nueva jornada", "Botón principal, grande y destacado, para registrar una jornada."],
    ["FI-03", "Accesos y últimas jornadas", "Accesos a Jornadas, Trabajadores, Cultivos y actividades, Tarifas, Compartir y Ayuda, y las últimas 3 jornadas."],
])
H(3, "2.2.2 Registro y Cálculo de la Jornada")
FUNCIONES([
    ["FJ-01", "Fecha", "Hoy por defecto; se puede elegir un día anterior; se muestra como dd/mm/aaaa."],
    ["FJ-02", "Trabajador y tipo", "Se elige un trabajador activo y si la jornada fue Normal o Dura (para todo el día)."],
    ["FJ-03", "Horas del día", "Empiezan en 8 h; botón rápido «8 h» para volver a la jornada base y + y − de 0.5 en 0.5; una barra muestra las horas que faltan por asignar."],
    ["FJ-04", "Labores por lote", "Se agregan lotes y, en cada uno, sus actividades con horas; la pantalla las agrupa por lote."],
    ["FJ-05", "Cálculo en vivo", "Desglose (horas base, extras, reconocimiento, subtotal) y total redondeado, grande y destacado."],
    ["FJ-06", "Reparto", "Junto a cada actividad y a cada lote se ve su parte del total."],
    ["FJ-07", "Descripción del día", "Se arma sola con los lotes y las actividades; se puede agregar una nota."],
    ["FJ-08", "Guardar", "La jornada queda guardada con su tarifa, su UUID y la fecha y hora del registro."],
])
H(3, "2.2.3 Historial de Jornadas")
FUNCIONES([
    ["FH-01", "Lista y filtros", "Periodo en un desplegable (hoy, semana, mes, todo o rango de fechas desde–hasta), búsqueda del trabajador por nombre con sugerencias, y cultivo; la más reciente arriba."],
    ["FH-02", "Informe general", "Total a pagar por trabajador (días, horas y monto) y costo por lote, por cultivo y por actividad; se comparte como texto o imagen."],
    ["FH-03", "Detalle, corrección y eliminación", "Ver el desglose como se calculó, corregir una jornada o eliminarla con confirmación."],
    ["FH-04", "Comprobante de pago", "Por trabajador y periodo: cada jornada con su fecha y monto, y la suma; se comparte como imagen para pagarle."],
    ["FH-05", "Pagos", "Ejecutar el pago de un comprobante, firmado con la cuenta; cada jornada queda pendiente o pagada; anular un pago confirmando la contraseña."],
    ["FH-06", "Pagos realizados", "Lista de todos los pagos ejecutados (vigentes y anulados), por trabajador y por fecha; cada uno abre su comprobante tal como se emitió."],
    ["FH-07", "Estado de cuenta", "Por trabajador, semana por semana: cada día trabajado, su monto y si se pagó (número, fecha, hora y quién) o sigue pendiente."],
])
H(3, "2.2.4 Trabajadores")
FUNCIONES([
    ["FT-01", "Registro", "Nombre, apellidos, teléfono opcional, fecha de registro automática y estado (activo o inactivo)."],
    ["FT-02", "Mantenimiento", "Editar, buscar, activar, desactivar y eliminar (solo sin jornadas)."],
])
H(3, "2.2.5 Cultivos y Actividades")
FUNCIONES([
    ["FC-01", "Cultivos", "Nombre, descripción y estado; los iniciales son los de Cálculos de Ventas."],
    ["FC-02", "Catálogo de actividades", "Actividades con nombre y estado, compartidas: generales (todos los cultivos) o propias de algunos."],
    ["FC-03", "Actividades por cultivo", "En cada cultivo se marcan sus actividades propias; las generales ya vienen. Valen para todos sus lotes."],
    ["FC-04", "Lotes", "Cada cultivo tiene sus lotes (Ñame 1, Ñame 2), con nombre, fecha de siembra, descripción y estado."],
])
H(3, "2.2.6 Tarifas")
FUNCIONES([
    ["FTA-01", "Precios e interruptores", "Edición de los parámetros de pago y de los dos interruptores de reconocimiento."],
    ["FTA-02", "Redondeo", "Activar o desactivar, unidad (₡100, ₡500, ₡1 000) y modo (más cercano, arriba, abajo)."],
    ["FTA-03", "Historial", "Cada cambio crea una tarifa nueva con fecha; se ve la fecha de la última modificación."],
    ["FTA-04", "Valores por defecto", "Restaurar los valores por defecto, con confirmación."],
])
H(3, "2.2.7 Compartir e informes")
FUNCIONES([
    ["FW-01", "Resumen de la jornada", "Texto corto con el desglose y el total, para WhatsApp u otra app."],
    ["FW-02", "Enviar al trabajador", "Abre WhatsApp con el número del trabajador y el resumen listo."],
    ["FW-03", "Informe de planilla en PDF", "Gasto en mano de obra del periodo, de todos o de un trabajador: totales, pagado y pendiente, por trabajador, cultivo, lote y grupo de actividades, con vista previa."],
    ["FW-04", "Informe breve en texto", "Resumen corto del periodo para pegar en WhatsApp."],
    ["FW-05", "Comprobante en imagen o PDF", "Comprobante de pago como imagen PNG (para el trabajador) o PDF (para archivar)."],
])
H(3, "2.2.8 Ayuda")
FUNCIONES([
    ["FA-01", "Manual de usuario", "Explica en lenguaje sencillo cómo usar la aplicación, con los precios vigentes y ejemplos calculados en vivo."],
])
H(3, "2.2.9 Administración y Seguridad")
FUNCIONES([
    ["FAD-01", "Confirmación con contraseña", "Las acciones delicadas (cambiar tarifas, eliminar jornadas, anular pagos, ejecutar pagos) piden la contraseña de quien tiene la sesión."],
    ["FAD-02", "Dispositivo", "Nombre y UUID del celular, que aparecen en los informes y servirán para el sistema central."],
])
H(3, "2.2.10 Migración desde la Versión 1.0 (descartada)")
P("La 1.0 solo calculaba el monto: no guardaba jornadas, trabajadores ni montos, y la instalada no se puede actualizar (RT-08). Por eso la 2.0 se instala "
  "desde cero, con la tarifa N.º 1 en los valores por defecto, que son los mismos de la 1.0. Los requisitos RF-53 a RF-55 quedan como descartados, sin renumerar.")

H(3, "2.2.11 Cuentas de Usuario y Acceso")
FUNCIONES([
    ["FU-01", "Inicio de sesión", "Usuario y contraseña al abrir la aplicación; sin sesión no se puede usar ninguna función."],
    ["FU-02", "Cuentas", "Las cuentas de los tres socios vienen con la aplicación: una de administrador general y dos personales, con las mismas funciones. Cada celular se configura una vez, en persona, con el administrador general."],
    ["FU-03", "Administración de cuentas", "El administrador general restablece contraseñas (con una temporal generada), activa en un celular una cuenta que no esté activada y desactiva cuentas."],
    ["FU-04", "Auditoría", "Cada jornada, tarifa, pago y anulación guarda quién lo hizo y cuándo; bitácora de acciones."],
])

H(2, "2.3 Características de los Usuarios")
P("Cada socio usa la aplicación en su propio celular, con su cuenta. Las tres cuentas vienen con la aplicación; el administrador general (Andrés, encargado de TI) "
  "configura cada celular una sola vez, en persona con su dueño, y es quien restablece las contraseñas. Todas las cuentas tienen las mismas funciones (RN-33). "
  "La aplicación tiene un usuario directo, el administrador de campo; los socios de la finca como stakeholders; el trabajador como receptor indirecto; y, en el "
  "futuro, el sistema central como receptor de los datos.")
H(3, "2.3.1 Administrador de Campo (Usuario de la Aplicación)")
T(["Atributo", "Descripción"], [
    ["Nombre del perfil", "Administrador de campo"],
    ["Ejemplo", "Iván, uno de los tres socios, que dirige el trabajo diario en la finca"],
    ["Responsabilidad", "Registrar las jornadas de los peones, revisar el total a pagar y compartir comprobantes e informes"],
    ["Experiencia tecnológica", "Básica: usa WhatsApp y aplicaciones sencillas"],
    ["Entorno de uso", "En el campo, al sol, muchas veces con una sola mano y sin señal de internet"],
    ["Frecuencia de uso", "Todos los días de trabajo, una vez por trabajador"],
    ["Necesidad principal", "Calcular rápido y sin errores, y no perder ningún registro"],
], [2800, 6560])
H(3, "2.3.2 Socios de la Finca (Stakeholders)")
T(["Atributo", "Descripción"], [
    ["Nombre del perfil", "Socios de la finca (3 hermanos)"],
    ["Relación con el sistema", "Acuerdan en reunión los precios de la tarifa; reciben los comprobantes y el informe de planilla en PDF"],
    ["Necesidad principal", "Que todos paguen con las mismas reglas y saber cuánto cuesta cada cultivo"],
], [2800, 6560])
H(3, "2.3.3 Trabajador (Receptor Indirecto)")
T(["Atributo", "Descripción"], [
    ["Nombre del perfil", "Peón agrícola"],
    ["Relación con el sistema", "No usa la aplicación; puede recibir por WhatsApp el resumen de su jornada"],
    ["Necesidad principal", "Entender cuánto se le paga y por qué"],
], [2800, 6560])
H(3, "2.3.4 Sistema Central de la Empresa (Futuro)")
T(["Atributo", "Descripción"], [
    ["Nombre del perfil", "Sistema central"],
    ["Relación con el sistema", "Recibirá por una API los datos de esta aplicación y de Cálculos de Ventas (trabajo futuro)"],
    ["Necesidad principal", "Datos con identificadores únicos y la misma estructura en todas las aplicaciones"],
], [2800, 6560])

H(2, "2.4 Restricciones")
H(3, "2.4.1 Restricciones del Negocio")
RESTRICCIONES([
    ["RN-01", "Reglas de pago", "El pago se calcula con las cinco reglas de la sección 2.1.1: normal, dura, normal con extras, dura con extras y menos de la jornada base."],
    ["RN-02", "Valores por defecto", "Jornada base 8 h; hora normal ₡1 200; reconocimiento ₡2 000; extra normal ₡1 300; extra dura ₡2 000; interruptores apagados; redondeo activo al millar más cercano."],
    ["RN-03", "Horas extra automáticas", "Si las horas del día superan la jornada base, horas extra = horas del día − jornada base. El usuario no elige «con extras»."],
    ["RN-04", "Dura con extras", "En la jornada dura con horas extra no se suma el reconocimiento, salvo que se encienda el interruptor «Sumar reconocimiento en jornada dura con extras»."],
    ["RN-05", "Menos de la jornada base", "Se paga horas × precio por hora normal, sin reconocimiento; un interruptor permite sumarlo en la jornada dura."],
    ["RN-06", "Horas válidas", "Las horas van en medias horas (múltiplos de 0.5). Cada labor tiene más de 0 h; el total del día es mayor que 0 y no pasa de 16 h. No se aceptan horas vacías ni negativas."],
    ["RN-07", "Redondeo", "Con unidad u y resto r = subtotal mod u: «más cercano» baja si r < u/2 y sube si r ≥ u/2; «arriba» sube siempre; «abajo» baja siempre; si r = 0 no cambia. Desactivado, se paga el subtotal al colón. Ej. al millar: 12 200 → 12 000; 12 500 → 13 000."],
    ["RN-08", "Tipo para todo el día", "Una jornada es Normal o Dura completa, aunque tenga varias labores."],
    ["RN-09", "Horas del día = suma de las labores", "Las horas de las labores deben sumar exactamente las horas del día; toda jornada tiene al menos una labor. Mientras no cuadren, la jornada no se guarda."],
    ["RN-10", "Cálculo sobre el día", "Las reglas de pago se aplican al total de horas del día, no a cada labor por separado."],
    ["RN-11", "Reparto por labor", "Monto de la labor = total × horas de la labor ÷ horas del día, redondeado al colón; la diferencia de redondeo se suma a la labor con más horas (la primera, si empatan). La suma siempre es igual al total. El costo de un lote es la suma de sus labores. Confirmado por los socios: al colón, para tener la trazabilidad completa; las diferencias de ₡100 o ₡200 al cierre no se toman en cuenta."],
    ["RN-12", "Una jornada por día", "Un trabajador tiene a lo sumo una jornada por fecha, porque las extras se cuentan por día. Esa única jornada puede tener varias labores en distintos lotes y actividades."],
    ["RN-13", "Tarifas inmutables", "Cada jornada guarda la tarifa con que se calculó. Cambiar precios crea una tarifa nueva; una tarifa usada no se modifica ni se elimina. Corregir una jornada la recalcula con su tarifa original."],
    ["RN-14", "Labor válida", "Solo se elige un lote activo de un cultivo activo, y una actividad activa que sea general o esté asociada a ese cultivo."],
    ["RN-15", "Trabajador inactivo", "Un trabajador inactivo no aparece al registrar jornadas nuevas; sus jornadas anteriores se conservan."],
    ["RN-16", "No borrar con historia", "Un trabajador, cultivo, lote o actividad con jornadas no se elimina: se desactiva."],
    ["RN-17", "Fecha de la jornada", "Por defecto es la de hoy; se puede elegir un día anterior, nunca uno futuro. La fecha y hora del registro (registrada_en) las pone siempre el sistema."],
    ["RN-18", "Identificador único (UUID)", "Cada trabajador, cultivo, lote, actividad, tarifa, jornada y comprobante tiene un UUID generado en el teléfono, que nunca cambia ni se reutiliza. El número consecutivo (id) es solo local."],
    ["RN-19", "Cultivos comunes", "Los cultivos iniciales tienen el mismo nombre y el mismo UUID fijo que en Cálculos de Ventas (Apéndice C.2)."],
    ["RN-20", "Labores repetidas", "Si en una jornada se agrega otra vez el mismo lote con la misma actividad, las horas se suman en la labor que ya existe."],
    ["RN-21", "Montos", "El total a pagar es un monto entero en colones. El subtotal se guarda exacto (puede tener céntimos si un precio impar se multiplica por media hora)."],
    ["RN-22", "Lotes", "Cada lote pertenece a un solo cultivo y su nombre es único en la finca (ej. Ñame 1, Ñame 2). Guarda su fecha de siembra, que no puede ser futura. Las actividades se asocian al cultivo y valen para todos sus lotes."],
    ["RN-23", "Descripción del día", "Se arma con las labores agrupadas por lote, en el orden en que se agregaron: «Lote: actividad (horas) y actividad (horas).» Las actividades van en minúscula, separadas por coma y la última por «y»; cada lote termina en punto. Ej.: «Camote 1: abonar (2 h) y aplicar insecticida (4 h). Ñame 1: cargar y acomodar sacos (4 h).»"],
    ["RN-24", "Horas sugeridas", "Una actividad nueva trae por defecto las horas que faltan para completar el día (mínimo 0.5 h); si ya no faltan, trae 1 h y la aplicación avisa que sobran."],
    ["RN-25", "Actividades generales y propias", "Una actividad general vale para todos los cultivos, presentes y futuros, sin marcarla en cada uno. Una actividad propia vale solo en los cultivos donde se marcó. Pasar una actividad de propia a general no borra sus marcas; pasarla de general a propia pide marcar sus cultivos."],
    ["RN-26", "Periodos", "Hoy: la fecha de hoy. Semana: de lunes a domingo de la semana actual (se incluye el domingo, que a veces se trabaja por cosechas o fuerza mayor). Mes: del día 1 al último día del mes actual. Todo: todas las jornadas. Rango: desde y hasta elegidos, ambos incluidos; puede abarcar varios meses (ej. 01/12/2026 al 30/01/2027); «desde» no puede ser posterior a «hasta». Los periodos se aplican a la fecha de la jornada, no a la fecha en que se registró."],
    ["RN-27", "Total del comprobante", "El total de un comprobante o de un informe es la suma de los totales de sus jornadas, ya redondeados cada uno. No se vuelve a redondear ni se recalculan horas extra sobre la semana: las extras se cuentan por día (RN-12)."],
    ["RN-28", "Búsqueda por nombre", "Cada palabra escrita debe coincidir con el inicio de alguna palabra del nombre o los apellidos, sin importar tildes ni mayúsculas, en cualquier orden: «carlos rodri», «Rodríguez Carlos» y «solis» sugieren a Carlos Rodríguez Solís. Se incluyen los trabajadores inactivos, porque se les puede deber dinero."],
    ["RN-29", "Estado de pago", "Toda jornada nace pendiente. Pasa a pagada cuando se marca como pagado un comprobante que la incluye, y vuelve a pendiente si ese pago se anula. Una jornada solo puede estar en un pago vigente. Mientras esté pagada no se corrige ni se elimina: primero se anula el pago."],
    ["RN-30", "Lo que se le debe", "Lo que se le debe a un trabajador en un periodo es la suma de los totales de sus jornadas pendientes de ese periodo (RN-27). Un comprobante nuevo incluye solo jornadas pendientes."],
    ["RN-31", "Sesión obligatoria", "Ninguna pantalla ni función se usa sin una sesión iniciada. La sesión se cierra a mano o se bloquea tras 60 minutos sin uso (para dar tiempo a sacar cuentas en papel sin que se cierre), y se vuelve a pedir la contraseña."],
    ["RN-32", "Contraseñas", "Mínimo 8 caracteres, con al menos una letra y un número. Se guardan solo como huella PBKDF2 con sal (RNF-07), nunca en texto plano ni en los informes. Tras 5 intentos fallidos la cuenta se bloquea 5 minutos."],
    ["RN-33", "Cuentas y funciones", "Las cuentas de los socios vienen con la aplicación, con el mismo UUID en todos los celulares (Apéndice C.5): Andrés Araya Agüero, administrador general (una sola), e Iván Araya y Edward Araya, personales. En el celular no se crean cuentas; un socio nuevo se agrega en una nueva versión de la aplicación. Todas tienen exactamente las mismas funciones; el administrador general además restablece contraseñas, activa cuentas en un celular y desactiva cuentas. Las cuentas no se eliminan, solo se desactivan, para conservar la auditoría."],
    ["RN-34", "Auditoría", "Toda jornada guarda quién la registró y quién la corrigió; toda tarifa, quién la creó; todo pago, quién lo ejecutó; toda anulación, quién la hizo; con fecha y hora. La bitácora no se edita ni se borra desde la aplicación."],
    ["RN-35", "Firma del pago", "Ejecutar un pago equivale a firmarlo: se confirma con la contraseña de la cuenta con sesión iniciada y el comprobante muestra «Pagado por» con el nombre completo y el usuario de esa cuenta, la fecha y la hora: «Pagado por: Andrés Araya Agüero (andres) · 15/12/2026 4:06 p. m.». El nombre y el usuario quedan guardados tal como estaban al pagar. El trabajador no firma: se le envía la imagen del comprobante."],
    ["RN-36", "Contraseña temporal", "La genera la aplicación al activar una cuenta en un celular (RF-68) o al restablecer su contraseña (RF-71): 10 caracteres al azar (generador seguro), con letras y números y sin los que se confunden (0, O, 1, l, I). Se muestra una sola vez al administrador general para que se la dicte al socio, se guarda solo como huella (RN-32) y sirve solamente para entrar a cambiarla: con ella no se puede usar ninguna otra función. La contraseña nueva no puede ser igual a la temporal."],
    ["RN-37", "Activación presencial", "En cada celular, la configuración inicial se hace una sola vez y con el administrador general presente, que verifica que la cuenta escogida como dueña es de la persona que tiene el celular. En esa configuración se activan solo la cuenta del administrador general y la del dueño; las demás quedan «sin activar» en ese celular y solo el administrador general las puede activar (RF-71). Así nadie puede activar la cuenta de otro socio y firmar pagos a su nombre."],
    ["RN-38", "Grupos de actividades", "Cada actividad pertenece a un solo grupo. Los grupos iniciales, en este orden, son: Preparación de terreno, Semilla, Siembra, Control de maleza, Manejo del cultivo, Cosecha, Transporte, Supervisión (Apéndice C.3). Las listas de actividades se muestran por grupo y en ese orden; el grupo no cambia el cálculo del pago."],
    ["RN-39", "Cifras del informe de planilla", "Los montos son los totales ya redondeados de cada jornada (RN-27); el costo por cultivo, por lote y por actividad usa el monto repartido de cada labor (RN-11), de modo que cada desglose suma exactamente el total del informe. Pagado y pendiente se toman al momento de generar el informe (RN-29) y no cuentan los pagos anulados. El informe dice quién lo generó, la fecha y la hora, y la tarifa o tarifas usadas en el periodo."],
    ["RN-40", "Pagos permanentes", "Un pago ejecutado queda guardado para siempre como constancia: no se borra ni se modifica; si fue un error, se anula (RF-66) y sigue visible con el sello «Anulado». Al ejecutar el pago, el comprobante guarda una copia de cada jornada pagada (fecha, tipo, horas, descripción y monto), de modo que se ve igual que el día en que se pagó aunque después se anule y se corrija o elimine alguna de esas jornadas. La base de datos lo garantiza con disparadores (Apéndice C)."],
    ["RN-41", "Copia de seguridad", "La copia es siempre la base de datos completa del celular (todas las tablas: cuentas con sus contraseñas protegidas, trabajadores, cultivos, lotes, actividades, tarifas, jornadas, pagos y bitácora), así que basta la más reciente para restaurar. Se recomienda una por semana y guardarla en una carpeta privada de Google Drive. Restaurar reemplaza todos los datos del celular por los de la copia (no los mezcla) y lo autoriza el administrador general con la contraseña que tenía en la copia. Cada celular respalda solo sus propios datos."],
    ["RN-42", "Domingos", "El domingo trabajado se paga con la misma tarifa que cualquier otro día (decisión de los socios, diciembre de 2026). Si más adelante se decide un recargo, se agregará como un campo nuevo de la tarifa, sin cambiar las jornadas ya registradas."],
])
H(3, "2.4.2 Restricciones Técnicas")
RESTRICCIONES([
    ["RT-01", "Plataforma Android", "Android 8.0 o superior (minSdk 26, que incluye Android 8.1), igual que Cálculos de Ventas. La versión 1.0 admitía Android 7.0. Confirmado."],
    ["RT-02", "Kotlin y Jetpack Compose", "Interfaz en Jetpack Compose (Material 3), con una Activity y un ViewModel con navegación por pila de pantallas."],
    ["RT-03", "SQLite local", "Base de datos SQLite con SQLiteOpenHelper, sin Room ni KSP. El SQL vive en Esquema.kt; las migraciones nunca borran datos; las llaves foráneas están activas."],
    ["RT-04", "Módulo core", "Cálculo, redondeo, reparto, formato y contenido de los informes en un módulo Kotlin puro (JVM), sin Android, con BigDecimal y pruebas JUnit."],
    ["RT-05", "Sin internet ni permisos", "La aplicación no pide internet, ubicación ni almacenamiento."],
    ["RT-06", "Compartir nativo", "Se comparte con el Intent de Android (ACTION_SEND); el envío al trabajador abre WhatsApp con su número, sin bibliotecas. Las imágenes (comprobante, informe) se dibujan con Compose en un Bitmap, se guardan como PNG en la caché de la aplicación y se comparten con FileProvider (androidx.core), sin permiso de almacenamiento."],
    ["RT-07", "Mismo stack de la empresa", "Mismas versiones que Cálculos de Ventas: Gradle 9.9.3, AGP 9.5.3, Kotlin 2.4.21, Java 17, compileSdk 37."],
    ["RT-08", "Instalación de la 2.0", "La 1.0 instalada es el APK de GitHub Actions, firmado con una llave de depuración que no se conserva; Android no deja instalar la 2.0 encima. Se desinstala la 1.0 y se instala la 2.0, firmada con la llave release (keystore.properties fuera de git) y el mismo applicationId com.finca.pagopeones. Desde la 2.0, cada versión sí se instala encima de la anterior sin perder datos."],
    ["RT-09", "Formato JSON común (trabajo futuro)", "No se implementa en la 2.0. Cuando se implemente: UTF-8; claves en español con guion bajo; fechas ISO 8601; números sin formato; campo version_json. Se agregan claves nuevas sin quitar ni renombrar las existentes."],
    ["RT-10", "PDF nativo", "Los PDF se dibujan con android.graphics.pdf.PdfDocument y se muestran con PdfRenderer, ambos de Android, sin librerías ni permisos. Cada plantilla (RF-84) tiene un modelo en el módulo core (InformeGeneral, EstadoDeCuenta, Comprobante) que lee los datos ya consultados de SQLite y arma filas, subtotales y textos, con pruebas; la aplicación solo lo dibuja. Archivo en la caché de la aplicación, compartido con FileProvider."],
    ["RT-11", "Copia y restauración", "La copia se genera con VACUUM INTO (una instantánea coherente de SQLite aunque la base esté abierta) en la caché de la aplicación y se entrega con FileProvider y ACTION_SEND; la aplicación no pide el permiso de internet: la sube la aplicación de Drive, que deja la subida en cola si no hay señal. Para restaurar se abre el archivo con ACTION_OPEN_DOCUMENT, se valida (encabezado SQLite, PRAGMA integrity_check, versión del esquema no mayor que la de la aplicación), se aplican las migraciones si es de una versión anterior y se reemplaza el archivo de la base. Además se activa la copia automática de Android (Auto Backup) con reglas que incluyen la base de datos y excluyen la caché."],
])
H(3, "2.4.3 Restricciones de Presentación de Datos")
RESTRICCIONES([
    ["RP-01", "Montos en colones", "₡12 000: miles separados con espacio y sin decimales. Solo un subtotal con céntimos los muestra (₡11 550.50)."],
    ["RP-02", "Horas", "Con punto decimal y en medias horas: 9.5 h."],
    ["RP-03", "Fechas", "En pantallas, resúmenes y WhatsApp: dd/mm/aaaa (12/12/2026). En la base de datos (y en el JSON futuro): aaaa-mm-dd (2026-12-12)."],
    ["RP-04", "Total destacado", "El total a pagar se muestra grande y destacado, con el desglose a la vista."],
    ["RP-05", "Nombre del trabajador", "«Nombre Apellidos» (ej. Juan Pérez Mora)."],
    ["RP-06", "Teléfono", "Opcional. 8 dígitos de Costa Rica, mostrados como 8888 8888, solo en el detalle del trabajador."],
    ["RP-07", "Diseño", "Paleta verde y blanco, alto contraste (texto al menos 4.5:1, legible al sol), botones de al menos 48 dp, pensada para una sola mano."],
    ["RP-08", "Orden alfabético", "Las listas se ordenan con las reglas del español (la Ñ entre la N y la O)."],
    ["RP-09", "Comprobante en imagen", "Imagen vertical de 1080 px de ancho, fondo blanco y encabezado verde, letra grande; legible en el celular del trabajador sin hacer zoom. Una fila por jornada; si son muchas (más de 14), se generan varias imágenes numeradas «1 de 2», «2 de 2»."],
    ["RP-10", "Nombre y logo", "La aplicación se llama «Planilla de Campo»: así aparece en el inicio de sesión, en los encabezados, en los informes y en el nombre del APK; bajo el ícono, Android puede acortarlo a «Planilla de…». Los comprobantes de pago llevan el nombre de la sociedad (RF-67), no el de la aplicación. El logo es el sol que sale sobre los lomillos: medio sol blanco con cinco rayos sobre tres lomillos verde claro (#8FD19E), en fondo verde (#17633A). Se entrega como ícono adaptable de Android (capa del dibujo, dentro de la zona segura central de 66 dp, y capa de fondo verde) y como ícono monocromo para los íconos temáticos de Android 13 o superior. Archivos fuente en Documentacion/Logo/."],
    ["RP-11", "Diseño del PDF", "Tamaño carta, vertical, márgenes de 2 cm. Encabezado con el logo, el nombre de la sociedad, el título y el periodo; tablas con encabezado verde y filas alternas claras; montos alineados a la derecha con el formato ₡12 000; totales en negrita. Pie con «Generado por … · fecha y hora · Planilla de Campo 2.0 · Celular de …» y «Página X de Y». Se lee bien impreso en blanco y negro."],
])

H(2, "2.5 Suposiciones y Dependencias")
P("Estas condiciones se asumen verdaderas para que el sistema funcione correctamente. Si alguna falla, puede ser necesario revisar los requisitos.")
for t in [
    "S-01. Se asume que el administrador de campo cuenta con un teléfono Android 8.0 o superior.",
    "S-02. Se asume que las horas trabajadas se miden en medias horas.",
    "S-03. Se asume que las tarifas las acuerdan los tres socios en reunión y que una sola persona las digita en la aplicación.",
    "S-04. Se asume que cada celular tiene su propia base de datos; la 2.0 no envía datos a otro sistema.",
    "S-05. Se asume que los socios y los trabajadores usan WhatsApp como canal principal de comunicación.",
    "S-06. Se asume que la fecha y la hora del teléfono son correctas, porque la fecha de hoy y la hora del registro salen de él.",
    "S-07. Se asume que el JSON (Apéndice B) será el formato de entrada del futuro sistema central, y que crecerá agregando claves sin quitar ni renombrar las que ya existen.",
    "S-08. Se asume que el administrador general guarda en un lugar seguro el código de recuperación de cada celular (RF-72), porque sin internet no hay otra forma de recuperar su cuenta en ese celular.",
    "S-09. Se asume que cada socio tiene su propio celular Android y no presta su sesión abierta a otra persona.",
]:
    P(t)
H(3, "Dependencias técnicas internas")
B("**Módulo core:** las pantallas, los resúmenes, los comprobantes y los informes dependen del módulo de cálculo; un cambio en él afecta toda la aplicación.")
B("**Base de datos local (SQLite):** el historial depende del almacenamiento interno del teléfono; los comprobantes y los informes en PDF quedan como constancia fuera de él (ver Apéndice E sobre la copia de seguridad).")
H(3, "Dependencias de servicios de terceros")
B("**WhatsApp:** para enviar resúmenes, comprobantes e informes. La aplicación funciona sin él; solo no se podría compartir por ese medio.")
B("**Android Studio y Gradle:** necesarios para compilar y generar el instalador (APK).")
H(3, "Dependencias organizacionales y del cliente")
B("Disponibilidad de los socios para validar el prototipo, las reglas de pago y cada versión de la aplicación.")
B("Acuerdo con el equipo de Cálculos de Ventas para mantener los mismos cultivos y UUID (y, en el futuro, la misma estructura JSON).")
VACIO()

# ───────────────────────── 3. Requisitos Específicos ─────────────────────────
H(1, "3. Requisitos Específicos")

H(2, "Módulo 1: Inicio")
REQ("RF-01", "Pantalla de inicio con el resumen del día", [
    ("Descripción", "Al abrir la aplicación, el sistema deberá mostrar la fecha de hoy, la cantidad de jornadas registradas hoy y la suma de sus totales a pagar, junto con el botón principal «Nueva jornada»."),
    ("Salida", "«Hoy, 12/12/2026 · 3 jornadas · ₡38 000» y el botón «Nueva jornada»."), ALTA, POR_IMPL])
REQ("RF-02", "Accesos a los módulos y últimas jornadas", [
    ("Descripción", "El inicio deberá tener botones grandes para Jornadas, Trabajadores, Cultivos y actividades, Tarifas, Compartir y Ayuda, y mostrar las últimas 3 jornadas registradas (trabajador, fecha, tipo, horas y total)."),
    ("Salida", "Cuadrícula de accesos y lista de las últimas jornadas."), ALTA, POR_IMPL])

H(2, "Módulo 2: Registro y Cálculo de la Jornada")
REQ("RF-03", "Fecha de la jornada", [
    ("Descripción", "El sistema deberá poner por defecto la fecha de hoy del teléfono (RN-17). Con el botón «Cambiar fecha» se podrá elegir en un calendario un día anterior, para registrar jornadas atrasadas; no se permiten fechas futuras. Cuando la fecha no es la de hoy, se mostrará resaltada con el día de la semana. En pantallas, resúmenes y WhatsApp se mostrará como dd/mm/aaaa; en la base de datos, como aaaa-mm-dd (RP-03). Aparte se guarda la fecha y hora exactas en que se registró."),
    ("Salida", "«Hoy, sábado 12/12/2026 · Cambiar fecha» o, en un día anterior, «Lunes 07/12/2026 (día anterior)» resaltado."), ALTA, POR_IMPL])
REQ("RF-04", "Selección del trabajador", [
    ("Descripción", "El sistema deberá permitir elegir al trabajador de una lista de trabajadores activos ordenada alfabéticamente (RP-08), con búsqueda por nombre y apellidos sin importar tildes ni mayúsculas. Los inactivos no aparecen (RN-15). Si no hay trabajadores activos, se mostrará un aviso con un acceso para registrar uno."),
    ("Salida", "Nombre completo del trabajador elegido, con la opción «Cambiar» (el teléfono no se muestra aquí)."), ALTA, POR_IMPL])
REQ("RF-05", "Tipo de jornada", [
    ("Descripción", "El sistema deberá permitir elegir el tipo de jornada, Normal o Dura, con dos botones grandes. El tipo aplica a todo el día (RN-08). Por defecto viene Normal."),
    ("Salida", "El botón elegido queda resaltado y el cálculo se actualiza."), ALTA, DE_V1])
REQ("RF-06", "Registro de labores", [
    ("Descripción", "El sistema deberá permitir agregar una o varias labores. Para cada una se elige un lote activo, una actividad asociada y activa en el cultivo de ese lote (RN-14) y las horas, con botones + y − de 0.5 en 0.5 o digitándolas; las horas vienen sugeridas con lo que falta del día (RN-24). Si se repite el mismo lote con la misma actividad, las horas se suman en la labor existente (RN-20). La pantalla las agrupa por lote (RF-57)."),
    ("Salida", "Tarjetas por lote con sus actividades, sus horas y su parte del total."), ALTA, POR_IMPL])
REQ("RF-07", "Edición y eliminación de labores", [
    ("Descripción", "Antes de guardar, el sistema deberá permitir cambiar las horas de cada labor y quitar una labor."),
    ("Salida", "La lista, las horas del día y el cálculo se actualizan al instante."), ALTA, POR_IMPL])
REQ("RF-08", "Validación de las horas", [
    ("Descripción", "El sistema deberá validar que cada labor tenga más de 0 h en múltiplos de 0.5, que haya al menos una labor, que las horas del día sean mayores que 0 y no pasen de 16 h (RN-06) y que las labores sumen exactamente las horas del día (RN-09). Mientras haya un error, el botón «Guardar jornada» permanece deshabilitado."),
    ("Salida", "Mensaje en lenguaje sencillo, por ejemplo: «Faltan 4 h por asignar a las actividades» o «Las actividades suman 10 h y el día tiene 8 h»."), ALTA, DE_V1])
REQ("RF-09", "Detección automática de las horas extra", [
    ("Descripción", "El sistema deberá detectar las horas extra cuando las horas del día superan la jornada base de la tarifa vigente (RN-03), sin que el usuario elija un tipo «con extras»."),
    ("Salida", "En el desglose: «Horas base: 8 h» y «Horas extra: 2 h»."), ALTA, DE_V1])
REQ("RF-10", "Cálculo del pago", [
    ("Descripción", "El sistema deberá calcular el subtotal con la tarifa vigente aplicando las reglas RN-01 a RN-05 sobre el total de horas del día (RN-10), con aritmética decimal exacta en el módulo core."),
    ("Salida", "Monto de las horas base, de las horas extra, del reconocimiento y subtotal."), ALTA, DE_V1])
REQ("RF-11", "Redondeo del total", [
    ("Descripción", "El sistema deberá redondear el subtotal según la unidad y el modo de la tarifa vigente (RN-07) para obtener el total a pagar."),
    ("Salida", "Total a pagar y una nota: «Total redondeado al más cercano a ₡1 000»."), ALTA, DE_V1])
REQ("RF-12", "Desglose en vivo", [
    ("Descripción", "El sistema deberá mostrar el desglose (horas base × precio, horas extra × precio, reconocimiento y subtotal) y el total a pagar grande y destacado (RP-04), y actualizarlos con cada cambio de tipo, trabajador o labores."),
    ("Salida", "Tarjeta de desglose y franja «Total a pagar ₡14 000»."), ALTA, DE_V1])
REQ("RF-13", "Reparto del total por labor", [
    ("Descripción", "El sistema deberá repartir el total a pagar entre las labores en proporción a sus horas (RN-11) y mostrar el monto de cada labor y de cada lote. La suma de los montos es igual al total."),
    ("Salida", "En la tarjeta del lote: «Camote 1 · 6 h · ₡7 200»; en cada actividad: «Aplicar insecticida · 4 h · ₡4 800»."), ALTA, POR_IMPL])
REQ("RF-14", "Nota adicional de la jornada", [
    ("Descripción", "Además de la descripción del día que se arma sola (RF-58), el sistema deberá permitir escribir una nota opcional de hasta 200 caracteres (ej. «Llovió en la tarde»)."),
    ("Salida", "La nota se guarda con la jornada y aparece en el detalle, en el resumen y en el informe de planilla."), MEDIA, POR_IMPL])
REQ("RF-15", "Guardar la jornada", [
    ("Descripción", "Al tocar «Guardar jornada», el sistema deberá guardar en una sola transacción la jornada, sus labores con su monto, el resultado del cálculo y el vínculo con la tarifa vigente (RN-13), con un UUID nuevo (RN-18) y la fecha y hora del registro."),
    ("Salida", "Pantalla «Jornada N.º 15 guardada» con el resumen y los botones para compartirlo, enviarlo al trabajador o registrar otra jornada."), ALTA, POR_IMPL])
REQ("RF-16", "Una jornada por trabajador y fecha", [
    ("Descripción", "Si el trabajador ya tiene una jornada en la fecha, el sistema deberá avisarlo y ofrecer abrirla para corregirla, en lugar de crear otra (RN-12)."),
    ("Salida", "«Juan Pérez ya tiene una jornada el 07/12/2026 (N.º 12). ¿Desea abrirla para agregarle labores?»"), ALTA, POR_IMPL])
REQ("RF-56", "Horas del día", [
    ("Descripción", "Antes de las labores, el sistema deberá pedir las horas del día. Siempre empiezan en las horas de la jornada base de la tarifa vigente (8 h); un botón rápido «8 h» vuelve a ese valor y los botones + y − las cambian de 0.5 en 0.5 (de 0.5 a 16 h). No hay otros botones rápidos. Una barra muestra las horas asignadas a las labores y las que faltan o sobran."),
    ("Salida", "«10 h» grande y la barra «Asignadas 6 h de 10 h · faltan 4 h»; en verde cuando el día está completo."), ALTA, POR_IMPL])
REQ("RF-57", "Labores agrupadas por lote", [
    ("Descripción", "El sistema deberá mostrar las labores agrupadas en una tarjeta por lote, con las horas y el monto del lote y, dentro, cada actividad con sus horas (+ y −), su monto y el botón para quitarla. Cada tarjeta tiene el botón «+ Actividad en [lote]», que muestra como botones las actividades del cultivo que faltan. Debajo, el botón «+ Agregar otro lote» pide primero el lote (agrupado por cultivo) y luego la actividad."),
    ("Salida", "Tarjetas «Camote 1 · 6 h · ₡7 200» (Abonar 2 h, Aplicar insecticida 4 h) y «Ñame 1 · 4 h · ₡4 800» (Cargar y acomodar sacos 4 h)."), ALTA, POR_IMPL])
REQ("RF-58", "Descripción automática del día", [
    ("Descripción", "El sistema deberá armar la descripción del día con las labores, agrupadas por lote (RN-23), y mostrarla mientras se registra. Al guardar, la descripción queda guardada con la jornada como registro de lo que se hizo, y aparece en el historial, en el resumen de WhatsApp y en el JSON."),
    ("Salida", "«Camote 1: abonar (2 h) y aplicar insecticida (4 h). Ñame 1: cargar y acomodar sacos (4 h).»"), ALTA, POR_IMPL])

H(2, "Módulo 3: Historial de Jornadas")
REQ("RF-17", "Lista de jornadas", [
    ("Descripción", "El sistema deberá listar las jornadas guardadas, la más reciente arriba, con número, fecha, trabajador, tipo, horas, descripción del día, total y estado de pago (RF-65). Arriba tendrá un **botón desplegable de periodo** con las opciones Hoy, Semana, Mes, Todo y Rango de fechas (RN-26, RF-60), una búsqueda del trabajador por nombre con sugerencias (RF-64) y un filtro por cultivo. El periodo elegido se recuerda al volver a la pantalla."),
    ("Salida", "«Periodo: Semana (07/12 al 13/12/2026) ▾», el cuadro «¿Cuánto se le debe a…?» y la lista filtrada con la cantidad de jornadas."), ALTA, POR_IMPL])
REQ("RF-18", "Totales del periodo", [
    ("Descripción", "Para el filtro elegido, el sistema deberá mostrar por trabajador lo pendiente de pago y lo ya pagado (días, horas y monto, RN-30), el costo por lote, el costo por cultivo y el costo por actividad, sumando los montos del reparto por labor (RN-11)."),
    ("Salida", "Informe general: «Pendiente de pago ₡51 000 · Pagado ₡12 000»; por trabajador, días, horas y lo que se le debe, con un botón «Comprobante» en cada uno (RF-61); «Costo por lote» y «Costo por cultivo»; total general (RN-27). Botón «Compartir informe» (RF-45)."), ALTA, POR_IMPL])
REQ("RF-19", "Detalle de una jornada", [
    ("Descripción", "El sistema deberá mostrar el detalle de una jornada tal como se calculó: labores, desglose, total, tarifa usada (número y fecha) y descripción."),
    ("Salida", "Pantalla de detalle con acceso a compartir, corregir y eliminar."), ALTA, POR_IMPL])
REQ("RF-20", "Corrección de una jornada", [
    ("Descripción", "El sistema deberá permitir corregir el trabajador, el tipo, las labores y la descripción de una jornada, y recalcularla con la misma tarifa con que se registró (RN-13), aunque los precios hayan cambiado después: si la jornada se trabajó con la hora a ₡1 200, se corrige con ₡1 200; las horas o el tipo nuevos sí cambian el monto. Se guarda la fecha y hora de la modificación y quién la hizo. Una jornada pagada no se corrige hasta anular su pago (RN-29). Confirmado por los socios."),
    ("Salida", "La jornada queda con su nuevo resultado y la marca «Corregida el 13/12/2026»."), MEDIA, POR_IMPL])
REQ("RF-21", "Eliminación de una jornada", [
    ("Descripción", "El sistema deberá permitir eliminar una jornada con confirmación y la contraseña de la cuenta con sesión iniciada (RF-50); queda en la bitácora (RN-34). Una jornada pagada no se elimina hasta anular su pago (RN-29)."),
    ("Salida", "«¿Eliminar la jornada N.º 12 de Juan Pérez del 11/12/2026?»"), MEDIA, POR_IMPL])
REQ("RF-60", "Rango de fechas personalizado", [
    ("Descripción", "Al elegir «Rango de fechas» en el desplegable de periodo, el sistema deberá pedir la fecha «desde» y la fecha «hasta» con un calendario, con accesos rápidos «Este mes», «Mes anterior» y «Últimos 2 meses». El rango puede abarcar varios meses o años (RN-26). Si «desde» es posterior a «hasta», no se aplica y se avisa."),
    ("Salida", "«Del 01/12/2026 al 30/01/2027 · 42 jornadas»."), ALTA, POR_IMPL])
REQ("RF-61", "Comprobante de pago por trabajador", [
    ("Descripción", "Para un trabajador y el periodo elegido, el sistema deberá armar un comprobante con sus jornadas **pendientes** (RN-30): nombre de la sociedad («Hermanos Araya», RF-67), estado («Pendiente de pago» o «Pagado N.º 7 el 12/12/2026»), trabajador, periodo (desde–hasta), una fila por jornada con la fecha (día de la semana y dd/mm/aaaa), el tipo, las horas, la descripción del día y el monto; y al pie la cantidad de días, el total de horas y el **total a pagar** destacado (RN-27), la fecha de emisión y, si ya se pagó, «Pagado por» con el nombre completo y el usuario de la cuenta que ejecutó el pago, la fecha y la hora (RN-35). El trabajador no firma. Se abre desde la búsqueda por nombre (RF-64), desde el informe general (RF-18) o desde el detalle del trabajador."),
    ("Salida", "Vista previa del comprobante, igual a la imagen que se enviará (ejemplo A.7), con tres acciones: solo verlo, compartirlo (RF-62) o marcarlo como pagado (RF-63). Si hay jornadas del periodo ya pagadas, una nota lo dice: «1 jornada del periodo ya está pagada (comprobante N.º 1) y no se incluye»."), ALTA, POR_IMPL])
REQ("RF-64", "Búsqueda del trabajador con sugerencias", [
    ("Descripción", "En Jornadas, el sistema deberá tener un cuadro de búsqueda «¿Cuánto se le debe a…?». Mientras se escribe, sugerirá hasta 5 trabajadores cuyo nombre y apellidos coincidan (RN-28), cada uno con lo que se le debe en el periodo elegido: días, horas y total pendiente (RN-30), o «Al día» si no debe nada. Al tocar una sugerencia, se abre su comprobante de pago con el desglose (RF-61), para verlo, compartirlo (RF-62) o pagarlo (RF-63); al volver, la lista queda filtrada por ese trabajador, con la opción «Quitar filtro»."),
    ("Salida", "Al escribir «Carlos Rodríguez»: «Carlos Rodríguez Solís · 2 días · 16 h · ₡20 000»."), ALTA, POR_IMPL])
REQ("RF-62", "Compartir el comprobante como imagen", [
    ("Descripción", "El sistema deberá compartir el comprobante como imagen PNG (RP-09, RT-06), que es lo más rápido para el trabajador, y también como texto. Con la imagen se abre el menú de compartir de Android para elegir WhatsApp y el contacto."),
    ("Salida", "Botones «Compartir imagen» y «Compartir texto»."), ALTA, POR_IMPL])
REQ("RF-63", "Ejecutar el pago del comprobante", [
    ("Descripción", "Desde el comprobante, el botón «Ejecutar pago» deberá mostrar el trabajador, el monto y «Firmado por: (nombre completo y usuario de la cuenta)», y pedir la contraseña de la cuenta con sesión iniciada (RF-50) para firmarlo (RN-35). Al confirmar, guarda el pago: número consecutivo, fecha y hora del pago, total, la cuenta que lo ejecutó y las jornadas incluidas (Apéndice C). Esas jornadas pasan a pagadas (RN-29) y dejan de sumarse en lo que se le debe. El comprobante queda con el sello «Pagado» y «Pagado por: Iván Araya (ivan)», y se puede compartir como recibo. En la pantalla se dice «pagar»; «cancelar» no se usa en los botones, para no confundirlo con «volver»."),
    ("Salida", "«Ejecutar pago de ₡20 000 a Carlos Rodríguez Solís. Firmado por: Iván Araya (ivan). Escriba su contraseña para firmar.» → «Firmar y pagar» / «No, volver»."), ALTA, POR_IMPL])
REQ("RF-65", "Estado de pago de las jornadas", [
    ("Descripción", "Cada jornada deberá mostrar si está «Pendiente» o «Pagada» (con el número y la fecha del comprobante). En Jornadas habrá un filtro de estado: Todas, Pendientes o Pagadas. Al tocar la marca «Pagada» se abre el comprobante pagado, para verlo o compartirlo otra vez."),
    ("Salida", "«Pagada · N.º 1 · 05/12/2026» en verde o «Pendiente» en naranja."), ALTA, POR_IMPL])
REQ("RF-66", "Anular un pago", [
    ("Descripción", "El sistema deberá permitir anular un pago equivocado desde su comprobante, con confirmación y la contraseña de la cuenta con sesión iniciada (RF-50). El comprobante no se borra: queda marcado como anulado con la fecha, el motivo y la cuenta que lo anuló, y sus jornadas vuelven a pendientes (RN-29)."),
    ("Salida", "«Pago N.º 2 anulado el 12/12/2026. Las 2 jornadas vuelven a estar pendientes.»"), MEDIA, POR_IMPL])
REQ("RF-82", "Pagos realizados", [
    ("Descripción", "El sistema deberá tener la pantalla «Pagos realizados» (desde el Inicio y desde el detalle del trabajador) con todos los pagos ejecutados, del más reciente al más antiguo: número, trabajador, periodo pagado, días y horas, total, fecha y hora del pago y quién lo firmó; los anulados aparecen marcados. Se filtra por trabajador (con búsqueda por nombre) y por fecha del pago o por los días pagados (el mismo desplegable de periodo, RN-26). Al tocar un pago se abre su comprobante tal como se emitió (RN-40), con el sello y la firma, y se puede compartir otra vez como imagen, PDF o texto."),
    ("Salida", "«N.º 1 · Juan Pérez Mora · ₡12 000 · días del 30/11/2026 al 30/11/2026 · pagado el 05/12/2026 5:30 p. m. por Andrés Araya Agüero (andres)»."), ALTA, POR_IMPL])
REQ("RF-83", "Estado de cuenta del trabajador", [
    ("Descripción", "Al elegir un trabajador en Pagos realizados, el sistema deberá mostrar su estado de cuenta agrupado por semana (lunes a domingo, RN-26): cada día con jornada registrada, su monto y su estado: «Pagada · N.º X · fecha y hora · por quién» o «Pendiente»; por semana, lo pagado y lo pendiente. Sirve para responder un reclamo: se busca la semana reclamada y se abre el comprobante que la pagó para enseñarlo o enviarlo al trabajador. El estado de cuenta de un periodo se puede compartir en PDF (RT-10)."),
    ("Salida", "«Semana del 30/11 al 06/12/2026 · Lunes 30/11 · Dura 8 h · ₡12 000 · Pagada · N.º 1 · 05/12/2026 5:30 p. m. · Andrés Araya Agüero (andres)» → «Ver comprobante N.º 1». En PDF: plantilla 2 de RF-84."), ALTA, POR_IMPL])

H(2, "Módulo 4: Trabajadores")
REQ("RF-22", "Registro de trabajadores", [
    ("Descripción", "El sistema deberá permitir registrar un trabajador con nombre y apellidos (obligatorios) y teléfono opcional de 8 dígitos (RP-06), que se guarda solo como dato de contacto. La fecha de registro la pone el sistema y el estado inicial es Activo. Se genera su UUID (RN-18). Por ahora no se pide la cédula."),
    ("Salida", "El trabajador aparece en la lista y ya se puede elegir al registrar jornadas."), ALTA, POR_IMPL])
REQ("RF-23", "Edición de trabajadores", [
    ("Descripción", "El sistema deberá permitir corregir el nombre, los apellidos y el teléfono. La fecha de registro y el UUID no se modifican."),
    ("Salida", "Los datos nuevos se ven en la lista y en las jornadas siguientes; las jornadas guardadas siguen ligadas al mismo trabajador."), ALTA, POR_IMPL])
REQ("RF-24", "Activar y desactivar trabajadores", [
    ("Descripción", "El sistema deberá permitir cambiar el estado de un trabajador entre Activo e Inactivo (RN-15)."),
    ("Salida", "Botón de estado en cada trabajador; los inactivos se ven en gris."), ALTA, POR_IMPL])
REQ("RF-25", "Lista y búsqueda de trabajadores", [
    ("Descripción", "El sistema deberá listar los trabajadores en orden alfabético, con búsqueda por nombre o apellidos sin importar tildes ni mayúsculas y filtro por estado."),
    ("Salida", "Lista con iniciales, nombre completo, fecha de registro y estado; el teléfono solo se ve al abrir el trabajador."), ALTA, POR_IMPL])
REQ("RF-26", "Eliminación de trabajadores", [
    ("Descripción", "El sistema deberá permitir eliminar un trabajador solo si no tiene jornadas; si tiene, ofrecerá desactivarlo (RN-16)."),
    ("Salida", "«Juan Pérez tiene 24 jornadas. Puede desactivarlo para que no aparezca en jornadas nuevas.»"), MEDIA, POR_IMPL])
REQ("RF-27", "Aviso de trabajador repetido", [
    ("Descripción", "Al registrar o editar, el sistema deberá avisar si ya existe un trabajador con el mismo nombre y apellidos (sin importar tildes ni mayúsculas), y permitir continuar o cancelar."),
    ("Salida", "«Ya existe Juan Pérez Mora. ¿Desea registrarlo de todos modos?»"), MEDIA, POR_IMPL])

H(2, "Módulo 5: Cultivos y Actividades")
REQ("RF-28", "Cultivos iniciales comunes con Cálculos de Ventas", [
    ("Descripción", "Al instalar, el sistema deberá crear los cultivos Tiquisque, Ayote, Camote y Ñame con los mismos nombres y UUID fijos que Cálculos de Ventas (RN-19, Apéndice C.2)."),
    ("Salida", "Los cuatro cultivos aparecen activos en Cultivos y actividades."), ALTA, POR_IMPL])
REQ("RF-29", "Creación y edición de cultivos", [
    ("Descripción", "El sistema deberá permitir crear y editar cultivos con nombre (único, sin importar tildes ni mayúsculas) y descripción. El cultivo es la especie (ñame, camote…); las siembras se registran como lotes (RF-59)."),
    ("Salida", "Tarjeta del cultivo con nombre, descripción, estado y sus lotes."), ALTA, POR_IMPL])
REQ("RF-30", "Activar y desactivar cultivos", [
    ("Descripción", "El sistema deberá permitir activar y desactivar un cultivo. Un cultivo inactivo no aparece al registrar labores; sus jornadas se conservan."),
    ("Salida", "Botón de estado en el cultivo."), ALTA, POR_IMPL])
REQ("RF-31", "Catálogo de actividades", [
    ("Descripción", "El sistema deberá permitir crear y editar actividades con nombre (único) y descripción opcional, y activarlas o desactivarlas. El catálogo es compartido: una actividad se registra una sola vez. Cada actividad es **general** (se hace en todos los cultivos, también en los que se creen después; ej. sembrar semilla, cosechar, cargar) o **propia** de los cultivos que se le marquen (ej. aporcar solo en tiquisque, cortar semilla solo en camote) (RN-25)."),
    ("Salida", "Lista de actividades con su estado y la etiqueta «Todos los cultivos» o los cultivos en que se hacen."), ALTA, POR_IMPL])
REQ("RF-32", "Actividades de cada cultivo", [
    ("Descripción", "El sistema deberá permitir marcar, en cada cultivo, las actividades propias que se hacen en él (relación de muchos a muchos); valen para todos sus lotes (RN-22). Al registrar una labor en un lote se ofrecen las actividades generales y las propias de su cultivo, si están activas (RN-14, RN-25)."),
    ("Salida", "En el cultivo: en Camote: «Generales: sembrar semilla, sellar, abonar, cosechar…» (fijas) y «Propias: picar semilla ✓, cortar semilla ✓, regar ✓»."), ALTA, POR_IMPL])
REQ("RF-33", "Eliminación de cultivos, lotes y actividades", [
    ("Descripción", "El sistema deberá permitir eliminar un cultivo, un lote o una actividad solo si no se ha usado en ninguna jornada; si se usó, ofrecerá desactivarlo (RN-16)."),
    ("Salida", "Mensaje de confirmación o la opción de desactivar."), MEDIA, POR_IMPL])
REQ("RF-34", "Cambios en cultivos y actividades con autoría", [
    ("Descripción", "Los cambios en Cultivos, lotes y actividades deberán quedar en la bitácora con la cuenta que los hizo (RN-34). Ya no se pide PIN: la sesión identifica a la persona (RN-31)."),
    ("Salida", "En la bitácora: «12/12/2026 4:10 p. m. · Iván Araya · creó el lote Ñame 3»."), MEDIA, POR_IMPL])
REQ("RF-59", "Lotes de cada cultivo", [
    ("Descripción", "El sistema deberá permitir crear, editar, activar y desactivar los lotes de cada cultivo (RN-22): nombre único, sugerido con el cultivo y el número siguiente (ej. «Ñame 3»); fecha de siembra (calendario, dd/mm/aaaa; se puede dejar en blanco si no se sabe); descripción opcional para anotar el sector o la ubicación; y estado. La lista muestra la edad de cada lote (ej. «sembrado hace 5 meses»). Un lote inactivo (por ejemplo, ya cosechado) no aparece al registrar labores; sus jornadas se conservan. Cada lote tiene su UUID (RN-18)."),
    ("Salida", "En el cultivo: «Ñame 1 · sembrado 15/03/2026 · hace 9 meses» y el botón «+ Nuevo lote (Ñame 3)»."), ALTA, POR_IMPL])
REQ("RF-78", "Actividades agrupadas", [
    ("Descripción", "Al agregar una labor, el sistema deberá mostrar las actividades disponibles para el cultivo del lote (RF-32) separadas por grupo, en el orden de RN-38, y sin las que ya están en ese lote. En Cultivos y actividades, la lista también va por grupo; al crear una actividad se escoge su grupo. Al final del selector de labores hay un botón «+ Nueva actividad» para crearla en el momento (nombre, grupo y si es general o solo de este cultivo) sin salir de la jornada; queda en el catálogo y se puede usar de una vez. La lista inicial de los socios (Apéndice C.3) es el punto de partida."),
    ("Salida", "En Camote 1: «Preparación de terreno: mecanizar, lomillar, alistar terreno · Semilla: picar semilla, cortar semilla · Siembra: … · Manejo del cultivo: abonar, aplicar insecticida, …, regar · Cosecha: …»."), MEDIA, POR_IMPL])

H(2, "Módulo 6: Tarifas")
REQ("RF-35", "Edición de los precios", [
    ("Descripción", "El sistema deberá permitir editar las horas de la jornada base (de 1 a 16) y los precios de la hora normal, del reconocimiento por jornada dura, de la hora extra normal y de la hora extra dura (enteros mayores que 0)."),
    ("Salida", "Campos con teclado numérico y los ejemplos de RF-41 actualizados."), ALTA, DE_V1])
REQ("RF-36", "Interruptores de reconocimiento", [
    ("Descripción", "El sistema deberá ofrecer los interruptores «Sumar reconocimiento en jornada dura con extras» (RN-04) y «Sumar reconocimiento si trabaja menos de la jornada base» (RN-05), apagados por defecto."),
    ("Salida", "Dos interruptores con «Sí» o «No»."), ALTA, DE_V1])
REQ("RF-37", "Opciones de redondeo", [
    ("Descripción", "El sistema deberá permitir activar o desactivar el redondeo y elegir la unidad (₡100, ₡500, ₡1 000) y el modo (más cercano, siempre hacia arriba, siempre hacia abajo) (RN-07)."),
    ("Salida", "Botones de unidad y de modo, con el elegido resaltado."), ALTA, DE_V1])
REQ("RF-38", "Historial de tarifas", [
    ("Descripción", "Al guardar cambios, el sistema deberá crear una tarifa nueva, numerada, con fecha y hora de vigencia y una nota opcional (ej. «Acordado en reunión del 10/12/2026»). Las tarifas anteriores no se modifican (RN-13). Se muestra la lista del historial."),
    ("Salida", "«Tarifa N.º 2 vigente desde el 12/12/2026» y la lista de tarifas anteriores."), ALTA, POR_IMPL])
REQ("RF-39", "Fecha de la última modificación", [
    ("Descripción", "El sistema deberá mostrar en Tarifas y en Ayuda la tarifa vigente y la fecha desde la que rige, porque los precios se cambian en reunión de los tres socios."),
    ("Salida", "«Vigente: N.º 1 desde 04/11/2026»."), ALTA, DE_V1])
REQ("RF-40", "Restaurar valores por defecto", [
    ("Descripción", "El sistema deberá permitir restaurar los valores por defecto (RN-02), pidiendo confirmación. Al confirmar se crea una tarifa nueva."),
    ("Salida", "«¿Restaurar los precios por defecto? Se creará la tarifa N.º 3.»"), MEDIA, DE_V1])
REQ("RF-41", "Ejemplos en vivo al editar", [
    ("Descripción", "Mientras se editan los precios, el sistema deberá mostrar el total de una jornada normal y una dura de 8 h y de 10 h con los valores escritos, para ver el efecto antes de guardar."),
    ("Salida", "«Normal 8 h → ₡10 000 · Dura 10 h → ₡14 000»."), MEDIA, POR_IMPL])

H(2, "Módulo 7: Compartir e Informes")
REQ("RF-42", "Resumen de la jornada por WhatsApp", [
    ("Descripción", "El sistema deberá generar un texto con el número de jornada, fecha, trabajador, tipo y horas del día, la descripción del día (RF-58), el desglose, el total a pagar y la nota, y compartirlo con ACTION_SEND (RT-06)."),
    ("Salida", "Texto listo para WhatsApp u otra aplicación (ejemplo en el prototipo)."), ALTA, DE_V1])
REQ("RF-43", "Enviar el resumen al trabajador", [
    ("Descripción", "Si el trabajador tiene teléfono, el sistema deberá abrir WhatsApp con su número (prefijo 506) y el resumen listo para enviar."),
    ("Salida", "Botón «Enviar a Juan por WhatsApp»; sin teléfono, el botón no aparece."), MEDIA, POR_IMPL])
REQ("RF-44", "Respaldo JSON del periodo", [
    ("Descripción", "Retirado de la 2.0 por decisión de los socios (diciembre de 2026): por ahora el JSON no tiene quién lo reciba. Queda la propuesta de estructura en el Apéndice B para cuando exista el sistema central (Apéndice D)."),
    ("Salida", "No hay botón de JSON en la aplicación."), BAJA, RETIRADO])
REQ("RF-45", "Informe breve en texto", [
    ("Descripción", "Además del PDF (RF-79), el sistema deberá ofrecer un resumen corto del mismo informe como texto para WhatsApp: periodo, cantidad de jornadas, total, pagado y pendiente, y una línea por trabajador. Sin el detalle de las labores, para que WhatsApp no lo corte."),
    ("Salida", "«Hermanos Araya · Informe de planilla · 07/12/2026 al 13/12/2026 · 8 jornadas · total ₡88 000 · pendiente ₡76 000 …»"), MEDIA, POR_IMPL])
REQ("RF-46", "Control de respaldos enviados", [
    ("Descripción", "Retirado de la 2.0 junto con el respaldo JSON (RF-44)."),
    ("Salida", "—"), BAJA, RETIRADO])
REQ("RF-79", "Informe general de planilla en PDF", [
    ("Descripción", "En la pantalla Informes, el sistema deberá generar el informe general (plantilla 1 de RF-84, uso gerencial de los socios) con tres filtros: periodo (el mismo desplegable del historial: hoy, semana, mes, todo o rango de fechas que puede abarcar varios meses, RN-26), trabajador (todos o uno, con búsqueda por nombre) y estado de pago (todas, pendientes o pagadas). Si se elige un solo trabajador se usa la plantilla 2, el estado de cuenta (RF-83). El informe general lleva: resumen (trabajadores, jornadas, días con trabajo, horas y horas extra, total, pagado, pendiente y promedio por jornada); si el periodo pasa de una semana, el gasto por semana y una tabla de gasto por trabajador y semana; tabla por trabajador (días, jornadas duras, horas, extra, promedio por día, total, pagado y pendiente); costo por cultivo y lote; costo por grupo de actividades y por actividad; los pagos ejecutados en el periodo con quién los firmó; y, como anexo, el detalle de las jornadas agrupado por trabajador con sus subtotales. El anexo se puede quitar con el interruptor «Incluir el detalle de cada jornada» (encendido por defecto). Las reglas de las cifras están en RN-39."),
    ("Salida", "«Informe general - 2026-12-01 al 2026-12-31.pdf»: un mes con 6 trabajadores da 8 páginas, 3 de resumen y 5 de anexo (Documentacion/Ejemplos, Apéndice A.10)."), ALTA, POR_IMPL])
REQ("RF-80", "Vista previa y envío del informe", [
    ("Descripción", "Antes de compartir, el sistema deberá mostrar el PDF en la misma aplicación, página por página (PdfRenderer de Android). Desde la vista previa se comparte con el menú nativo (ACTION_SEND con tipo application/pdf, RT-06), para WhatsApp, correo o Drive. El archivo se genera en la memoria temporal de la aplicación y se entrega por FileProvider, sin pedir permisos. Cada informe generado queda en la bitácora (RF-76) con el periodo y los filtros."),
    ("Salida", "Pantalla «Vista previa» con las páginas y los botones «Compartir PDF» y «Volver»."), ALTA, POR_IMPL])
REQ("RF-81", "Comprobante de pago en PDF", [
    ("Descripción", "Además de la imagen PNG (para que el trabajador lo vea directo en WhatsApp), el sistema deberá permitir compartir el comprobante de pago (RF-62, RF-63) como PDF de una página (plantilla 3 de RF-84), con el mismo contenido, el sello y la firma del pago, para archivarlo o imprimirlo."),
    ("Salida", "Botones «Imagen», «PDF» y «Texto» para compartir el comprobante."), MEDIA, POR_IMPL])
REQ("RF-84", "Plantillas de los PDF", [
    ("Descripción", "La aplicación deberá tener tres plantillas fijas de PDF, con el diseño de RP-11, que se llenan con los datos de la base de datos SQLite en el momento de generarlas: (1) Informe general de planilla (RF-79), para los socios; (2) Estado de cuenta de un trabajador (RF-83): resumen, cada semana con sus días, montos y cómo se pagó, los pagos recibidos y dónde trabajó; (3) Comprobante de pago (RF-61, RF-81): una página con el sello, los días pagados, el total y la firma, para el trabajador. Los filtros solo escogen qué datos entran; la plantilla acomoda sola sus secciones (por ejemplo, las tablas por semana solo aparecen si el periodo pasa de una semana) y reparte las tablas largas en varias páginas, repitiendo el encabezado de la tabla y con «Página X de Y». Nadie edita un PDF a mano: si un dato está mal, se corrige en la aplicación y se genera de nuevo."),
    ("Salida", "Ejemplos de las tres plantillas con un mes de 6 trabajadores en Documentacion/Ejemplos."), ALTA, POR_IMPL])

H(2, "Módulo 8: Ayuda")
REQ("RF-47", "Manual de usuario", [
    ("Descripción", "El sistema deberá incluir un manual en lenguaje sencillo: cómo registrar una jornada, cómo se calculan las horas extra, cómo se reparte el total entre labores, cómo administrar trabajadores, cultivos y tarifas, y cómo compartir."),
    ("Salida", "Pantalla «Ayuda» con pasos numerados."), ALTA, DE_V1])
REQ("RF-48", "Precios vigentes y ejemplos en vivo", [
    ("Descripción", "La ayuda deberá mostrar los precios de la tarifa vigente leídos de la base de datos (no escritos a mano) y ejemplos calculados en vivo con el módulo core."),
    ("Salida", "«Precios vigentes (tarifa N.º 1)» y ejemplos como «Dura 10 h → ₡13 600 → ₡14 000»."), ALTA, DE_V1])
REQ("RF-49", "Explicación del redondeo", [
    ("Descripción", "La ayuda deberá explicar el redondeo con la unidad y el modo vigentes y con ejemplos (9 600, 11 600, 12 200, 12 500, 13 600)."),
    ("Salida", "Tabla de ejemplos: «₡12 200 → ₡12 000»."), ALTA, DE_V1])

H(2, "Módulo 9: Administración y Seguridad")
REQ("RF-50", "Confirmación con la contraseña", [
    ("Descripción", "Las acciones delicadas deberán pedir de nuevo la contraseña de la cuenta con sesión iniciada: cambiar la tarifa, eliminar una jornada, ejecutar un pago, anular un pago y cambiar el nombre de la sociedad. Reemplaza al PIN de administración de las versiones anteriores de este documento."),
    ("Salida", "«Para continuar, escriba su contraseña, Iván.»"), ALTA, POR_IMPL])
REQ("RF-51", "Bloqueo por intentos fallidos", [
    ("Descripción", "Tras 5 contraseñas equivocadas seguidas, en el inicio de sesión o en una confirmación, la cuenta se deberá bloquear 5 minutos (RN-32). El administrador general puede restablecer la contraseña de una cuenta personal (RF-71)."),
    ("Salida", "«Contraseña incorrecta. Le quedan 4 intentos.» / «Cuenta bloqueada por 5 minutos.»"), ALTA, POR_IMPL])
REQ("RF-52", "Identificación del dispositivo", [
    ("Descripción", "En la primera apertura, el sistema deberá generar el UUID del dispositivo y pedir un nombre corto (ej. «Celular de Iván»), editable después. El nombre aparece al pie de los informes."),
    ("Salida", "«Nombre de este celular: Celular de Iván»."), ALTA, POR_IMPL])
REQ("RF-67", "Nombre de la sociedad", [
    ("Descripción", "El sistema deberá guardar el nombre de la sociedad dueña de la finca, que aparece en el encabezado de los comprobantes y de los informes. Viene como «Hermanos Araya» y se puede cambiar en Administración, confirmando la contraseña de la cuenta con sesión iniciada (RF-50). Un cambio no altera los comprobantes ya pagados: cada pago guarda el nombre con que se emitió."),
    ("Salida", "Encabezado del comprobante: «Hermanos Araya · Comprobante de pago»."), ALTA, POR_IMPL])
REQ("RF-85", "Hacer copia de seguridad", [
    ("Descripción", "En Administración, el botón «Hacer copia de seguridad» deberá generar un archivo con la base de datos completa (RN-41, RT-11), llamado «PlanillaDeCampo-aaaa-mm-dd-<celular>.db», y abrir el menú de compartir de Android para escoger Google Drive y la carpeta. Funciona sin señal: Drive sube el archivo cuando hay internet. Antes muestra un resumen (fecha, jornadas, pagos y tamaño) y, después, registra la copia en la tabla respaldos y en la bitácora."),
    ("Salida", "«Copia del 15/12/2026: 134 jornadas, 22 pagos, 1.2 MB. Escoja Drive y la carpeta «Planilla de Campo - copias».»"), ALTA, POR_IMPL])
REQ("RF-86", "Aviso de copia pendiente", [
    ("Descripción", "El Inicio deberá avisar cuando pasen 7 días o más desde la última copia de seguridad, o si nunca se ha hecho, con un botón para hacerla en ese momento. En Administración se ve la fecha de la última copia."),
    ("Salida", "«Hace 9 días que no se hace una copia de seguridad.» → «Hacer copia ahora»."), MEDIA, POR_IMPL])
REQ("RF-87", "Restaurar desde una copia", [
    ("Descripción", "El sistema deberá permitir restaurar una copia (RN-41, RT-11) en dos lugares: (1) en la primera apertura, antes de la configuración presencial (RF-68), con la opción «Restaurar desde una copia de seguridad» para un celular nuevo o una reinstalación: se escoge el archivo (desde Drive o el celular), se muestra de qué celular y de qué fecha es, con cuántas jornadas y pagos, y la autoriza el administrador general con la contraseña que tenía en la copia; al terminar se inicia sesión con las cuentas de la copia y no hace falta repetir la configuración; (2) en Administración, con la contraseña del administrador general y la advertencia de que se reemplazarán todos los datos del celular; antes de reemplazarlos se guarda una copia de los datos actuales en el mismo celular, por si hay que deshacerlo. Un archivo dañado o de otra aplicación se rechaza sin tocar los datos."),
    ("Salida", "«Copia del Celular de Iván, 15/12/2026 · 134 jornadas · 22 pagos. Se reemplazarán los datos de este celular. Contraseña de andres para restaurar.» → «Restaurar» / «No, volver»."), ALTA, POR_IMPL])

H(2, "Módulo 10: Migración desde la Versión 1.0 (descartado)")
P("Se conservan los identificadores para no renumerar (metodología). En su lugar, al abrir la 2.0 por primera vez se crea la tarifa N.º 1 con los valores por defecto y se hace la configuración inicial presencial (RF-68).")
REQ("RF-53", "Tarifa inicial desde la configuración de la 1.0", [
    ("Descripción", "Al instalar la versión 2.0 encima de la 1.0, el sistema deberá copiar la configuración guardada en SharedPreferences (precios, interruptores y redondeo) a la tarifa N.º 1, vigente desde la fecha de la última modificación guardada (o desde la migración si no hay), con la nota «Valores de la versión 1.0». Sin configuración previa, la tarifa N.º 1 lleva los valores por defecto."),
    ("Salida", "Los precios que ya usaban siguen iguales."), BAJA, DESCARTADO])
REQ("RF-54", "PIN de la versión 1.0", [
    ("Descripción", "Si la versión 1.0 tenía PIN, el sistema deberá convertirlo en huella PBKDF2 en la tabla seguridad y pedir la pregunta de seguridad en el primer ingreso a la administración."),
    ("Salida", "El mismo PIN sigue funcionando."), BAJA, DESCARTADO])
REQ("RF-55", "Limpieza segura de la configuración anterior", [
    ("Descripción", "Las preferencias de la versión 1.0 se deberán borrar solo después de que la migración termine con éxito en una transacción; si falla, se reintentará en la siguiente apertura sin perder datos."),
    ("Salida", "Ningún dato de la 1.0 se pierde aunque la migración se interrumpa."), BAJA, DESCARTADO])

H(2, "Módulo 11: Cuentas de Usuario y Acceso")
REQ("RF-68", "Configuración inicial presencial", [
    ("Descripción", "En la primera apertura en un celular, el sistema deberá mostrar un asistente que se hace una sola vez, con el administrador general presente (RN-37): "
     "(1) activar la cuenta del administrador general: la app genera su contraseña temporal (RN-36), él entra con ella y crea la suya (RF-77); "
     "(2) mostrar una sola vez el código de recuperación de ese celular (RF-72); "
     "(3) preguntar «¿De quién es este celular?» (Iván Araya, Edward Araya o el del administrador general) y poner el nombre del celular (RF-52); confirmar la sociedad (RF-67); "
     "(4) activar la cuenta del dueño: la app genera su contraseña temporal, el dueño entra con ella y crea la suya (RF-77). "
     "Mientras el asistente no termine, no se puede usar nada más, y no se vuelve a mostrar."),
    ("Salida", "«Celular de Iván configurado. Activas aquí: Andrés Araya Agüero (administrador general) e Iván Araya. Edward Araya: sin activar en este celular.»"), ALTA, POR_IMPL])
REQ("RF-69", "Inicio de sesión", [
    ("Descripción", "Al abrir la aplicación, el sistema deberá mostrar la pantalla de inicio de sesión con usuario y contraseña (con botón para mostrar u ocultar la contraseña). Sin sesión iniciada no se puede usar ninguna función (RN-31). El usuario no distingue mayúsculas; la contraseña sí. Si entra con una contraseña temporal, pasa directo a cambiarla (RF-77)."),
    ("Salida", "Pantalla «Planilla de Campo · Hermanos Araya · Iniciar sesión», con el logo; al entrar, el inicio dice «Hola, Iván»."), ALTA, POR_IMPL])
REQ("RF-70", "Cuentas incluidas en la aplicación", [
    ("Descripción", "La aplicación deberá traer las cuentas de los tres socios con nombre, usuario, tipo y UUID fijo (Apéndice C.5), sin contraseña: cada una se activa en cada celular según RN-37. "
     "En el celular no se crean cuentas nuevas; si entra un socio nuevo, se agrega en una nueva versión de la aplicación, para que tenga el mismo UUID en todos los celulares y en el sistema central."),
    ("Salida", "En «Cuentas y bitácora»: «Andrés Araya Agüero · andres · administrador general», «Iván Araya · ivan · personal», «Edward Araya · edward · personal · sin activar en este celular»."), ALTA, POR_IMPL])
REQ("RF-71", "Restablecer la contraseña de una cuenta", [
    ("Descripción", "Si un socio olvida su contraseña, avisa al administrador general y le presta su celular; con su cuenta de administrador general, este deberá poder restablecerla. El sistema genera una contraseña temporal nueva (RN-36), la muestra una sola vez, desbloquea la cuenta si estaba bloqueada y la marca para cambiarla al entrar (RF-77). Lo mismo sirve para activar en ese celular una cuenta que quedó sin activar (RN-37). Queda en la bitácora."),
    ("Salida", "«Contraseña de Iván Araya restablecida. Contraseña temporal: 3hW8qZ5nVe. Al entrar deberá cambiarla.»"), ALTA, POR_IMPL])
REQ("RF-72", "Recuperación de la cuenta de administrador general", [
    ("Descripción", "Si el administrador general olvida su contraseña en un celular, la deberá poder cambiar escribiendo el código de recuperación de ese celular, que se mostró en la configuración inicial (RF-68). Cada celular tiene su propio código. Al usarlo se genera uno nuevo. Como todo es local y sin internet, no hay recuperación por correo."),
    ("Salida", "«¿Olvidó su contraseña? Escriba su código de recuperación.»"), ALTA, POR_IMPL])
REQ("RF-73", "Cerrar sesión y bloqueo por inactividad", [
    ("Descripción", "El sistema deberá permitir cerrar sesión desde el inicio y bloquear la sesión tras 60 minutos sin uso (RN-31); al volver, pide la contraseña de la misma cuenta o permite cambiar de cuenta. Lo que se estaba digitando no se pierde."),
    ("Salida", "«Sesión bloqueada por 60 minutos sin uso. Escriba su contraseña, Iván.»"), ALTA, POR_IMPL])
REQ("RF-74", "Cambiar mi contraseña", [
    ("Descripción", "Cada cuenta deberá poder cambiar su propia contraseña escribiendo la actual y la nueva dos veces (RN-32)."),
    ("Salida", "«Contraseña actualizada.»"), MEDIA, POR_IMPL])
REQ("RF-75", "Lista y desactivación de cuentas", [
    ("Descripción", "El administrador general deberá ver las cuentas del celular (nombre, usuario, tipo, estado —activa, sin activar en este celular, temporal o desactivada— y último ingreso) y poder desactivar o reactivar una cuenta personal. Una cuenta desactivada no puede iniciar sesión, pero sus registros y firmas se conservan (RN-33)."),
    ("Salida", "«Iván Araya · ivan · personal · activa · último ingreso 12/12/2026 3:50 p. m.»"), MEDIA, POR_IMPL])
REQ("RF-76", "Bitácora de auditoría", [
    ("Descripción", "El sistema deberá registrar en una bitácora cada acción importante con la fecha y hora, la cuenta y lo que se hizo: inicio y cierre de sesión, registro, corrección y eliminación de jornadas, cambios de tarifa, cultivos, lotes y actividades, pagos ejecutados y anulados, y cambios de cuentas (RN-34). Se puede consultar y filtrar por cuenta y por periodo."),
    ("Salida", "«12/12/2026 4:05 p. m. · Iván Araya · ejecutó el pago N.º 2 (₡20 000) a Carlos Rodríguez Solís»."), ALTA, POR_IMPL])

REQ("RF-77", "Cambio obligatorio de la contraseña temporal", [
    ("Descripción", "Al iniciar sesión con una contraseña temporal (RF-70, RF-71), el sistema deberá mostrar solo la pantalla para crear la contraseña propia: la nueva dos veces, con las reglas de RN-32 y distinta de la temporal. Hasta que la cambie, no puede usar ninguna otra función. Al cambiarla entra al inicio y queda en la bitácora."),
    ("Salida", "«Bienvenido, Iván. Antes de seguir, cree su propia contraseña, una que usted recuerde.» → «Contraseña creada. Ya puede usar la aplicación.»"), ALTA, POR_IMPL])

H(2, "Requisitos No Funcionales")
for ident, titulo, desc, crit, prio in [
    ("RNF-01", "Funcionamiento sin conexión", "La aplicación deberá funcionar por completo sin internet: registrar, calcular, guardar, consultar y compartir.", "Con el teléfono en modo avión se registra, guarda y comparte una jornada de principio a fin.", "Alta"),
    ("RNF-02", "Precisión del cálculo", "Los cálculos deberán hacerse con aritmética decimal exacta (BigDecimal) en el módulo core.", "Las pruebas unitarias reproducen los seis casos obligatorios y los ejemplos del Apéndice A.", "Alta"),
    ("RNF-03", "Usabilidad en el campo", "Lenguaje sencillo, botones de al menos 48 dp, alto contraste legible al sol y uso con una sola mano (RP-07).", "Un usuario nuevo registra una jornada con dos labores en menos de un minuto sin ayuda.", "Alta"),
    ("RNF-04", "Rendimiento", "El cálculo y el desglose deberán actualizarse en menos de 1 segundo; el historial deberá abrir fluido con miles de jornadas.", "Con 5 000 jornadas, la lista y los totales del mes aparecen en menos de 1 segundo en un teléfono de gama media.", "Media"),
    ("RNF-05", "Integridad de los datos", "Cada jornada se guarda en una transacción, con llaves foráneas y restricciones CHECK activas; nada se guarda a medias.", "Las pruebas del esquema rechazan horas inválidas, labores de cultivo/actividad no asociados y tarifas usadas modificadas.", "Alta"),
    ("RNF-06", "Migración sin pérdida", "Las actualizaciones de la aplicación y de la base de datos nunca deberán borrar datos.", "Las migraciones de la base de datos se prueban en la JVM con sqlite-jdbc antes de cada entrega.", "Alta"),
    ("RNF-07", "Seguridad", "Las contraseñas y el código de recuperación se guardan solo como huella PBKDF2 con sal (20 000 iteraciones). Los datos solo salen del teléfono cuando el usuario los comparte.", "Las tablas usuarios y seguridad no contienen contraseñas ni códigos en texto plano, y el JSON no incluye ninguna huella.", "Alta"),
    ("RNF-08", "Mantenibilidad", "La lógica de negocio vive en el módulo core, separada de la interfaz; los requisitos tienen numeración estable y cada regla tiene su prueba.", "Cambiar un precio por defecto o una regla toca solo core y sus pruebas.", "Media"),
    ("RNF-09", "Portabilidad", "El módulo core deberá poder compartirse con una futura versión de iPhone mediante Kotlin Multiplatform.", "core compila sin dependencias de Android.", "Baja"),
    ("RNF-10", "Interoperabilidad (trabajo futuro)", "Cuando se implemente, el JSON deberá ser versionado (version_json) y común con Cálculos de Ventas, para el sistema central.", "Un JSON generado se valida contra la estructura del Apéndice B.", "Alta"),
    ("RNF-11", "Tamaño y consumo", "La aplicación deberá ser lo más liviana posible, porque entre menos recursos consuma, más rápido funciona: sin librerías que no sean indispensables, con R8 y shrinkResources en el APK release. Meta de referencia: menos de 10 MB (la 1.0, sin Compose, pesaba menos de 2 MB); pasarse un poco no impide la entrega, pero se revisa qué lo causó.", "Se mide el APK release de cada entrega y se anota en sus notas de versión.", "Media"),
]:
    REQ(ident, titulo, [("Descripción", desc), ("Criterio de verificación", crit), ("Prioridad", prio), ("Estado", "Por implementar")])

# ───────────────────────── 4. Apéndices ─────────────────────────
H(1, "4. Apéndices")
H(2, "Apéndice A: Ejemplos numéricos")
P("Todos los ejemplos usan la tarifa por defecto (RN-02) y cada uno tendrá su prueba unitaria en el módulo core.")
H(3, "A.1 Casos de prueba obligatorios (de la versión 1.0)")
T(["Caso", "Cálculo", "Subtotal", "Total"], [
    ["Normal 8 h", "8 × ₡1 200", "₡9 600", "₡10 000"],
    ["Dura 8 h", "8 × ₡1 200 + ₡2 000", "₡11 600", "₡12 000"],
    ["Normal 10 h", "₡9 600 + 2 × ₡1 300", "₡12 200", "₡12 000"],
    ["Dura 10 h", "₡9 600 + 2 × ₡2 000", "₡13 600", "₡14 000"],
    ["Subtotal de ₡12 500", "500 ≥ 500 → sube", "₡12 500", "₡13 000"],
    ["Normal 6 h", "6 × ₡1 200", "₡7 200", "₡7 000"],
], [2200, 3560, 1800, 1800])
H(3, "A.2 Jornada dura con dos labores")
T(["Paso", "Cálculo", "Valor"], [
    ["Labores", "Camote 1 · Limpiar con machete 4 h\nÑame 1 · Sembrar semilla 6 h", "2 labores"],
    ["Horas del día", "4 + 6", "10 h"],
    ["Horas base", "8 h × ₡1 200", "₡9 600"],
    ["Horas extra", "(10 − 8) h × ₡2 000 (dura)", "₡4 000"],
    ["Reconocimiento", "Dura con extras, interruptor apagado (RN-04)", "₡0"],
    ["Subtotal", "₡9 600 + ₡4 000", "₡13 600"],
    ["Total a pagar", "Resto 600 ≥ 500 → sube al millar", "₡14 000"],
    ["Reparto: Camote 1", "₡14 000 × 4 ÷ 10", "₡5 600"],
    ["Reparto: Ñame 1", "₡14 000 × 6 ÷ 10", "₡8 400"],
], [2400, 4560, 2400])
H(3, "A.3 Jornada normal con tres labores iguales (reparto con diferencia de redondeo)")
T(["Paso", "Cálculo", "Valor"], [
    ["Labores", "Ñame 1 · Limpiar con guadaña 3 h\nÑame 1 · Abonar 3 h\nCamote 1 · Limpiar con machete 3 h", "3 labores"],
    ["Horas del día", "3 + 3 + 3", "9 h"],
    ["Subtotal", "8 × ₡1 200 + 1 × ₡1 300", "₡10 900"],
    ["Total a pagar", "Resto 900 ≥ 500 → sube", "₡11 000"],
    ["Reparto exacto", "₡11 000 × 3 ÷ 9 = ₡3 666.67 cada una → ₡3 667", "₡11 001"],
    ["Diferencia", "₡11 000 − ₡11 001 = −₡1, a la labor con más horas (empate: la primera)", "₡3 666 · ₡3 667 · ₡3 667"],
], [2400, 4560, 2400])
H(3, "A.4 Opciones de redondeo con un subtotal de ₡12 250")
T(["Unidad", "Más cercano", "Siempre arriba", "Siempre abajo"], [
    ["₡100", "Resto 50 ≥ 50 → ₡12 300", "₡12 300", "₡12 200"],
    ["₡500", "Resto 250 ≥ 250 → ₡12 500", "₡12 500", "₡12 000"],
    ["₡1 000", "Resto 250 < 500 → ₡12 000", "₡13 000", "₡12 000"],
], [1600, 3160, 2300, 2300])
H(3, "A.5 Jornada dura de menos de 8 horas")
T(["Interruptor «Sumar reconocimiento si trabaja menos de la jornada base»", "Cálculo", "Total"], [
    ["Apagado (por defecto)", "6 × ₡1 200 = ₡7 200", "₡7 000"],
    ["Encendido", "6 × ₡1 200 + ₡2 000 = ₡9 200", "₡9 000"],
], [4000, 3360, 2000])
H(3, "A.6 Jornada real del lunes 7 de diciembre de 2026: varios lotes y actividades")
T(["Paso", "Cálculo", "Valor"], [
    ["Tipo y horas del día", "Jornada normal", "10 h"],
    ["Labores", "Camote 1 · Abonar 2 h\nCamote 1 · Aplicar insecticida 4 h\nÑame 1 · Cargar y acomodar sacos 4 h", "2 + 4 + 4 = 10 h"],
    ["Horas base", "8 h × ₡1 200", "₡9 600"],
    ["Horas extra", "(10 − 8) h × ₡1 300 (normal)", "₡2 600"],
    ["Subtotal", "₡9 600 + ₡2 600", "₡12 200"],
    ["Total a pagar", "Resto 200 < 500 → baja al millar", "₡12 000"],
    ["Reparto por labor", "₡12 000 × 2 ÷ 10 · × 4 ÷ 10 · × 4 ÷ 10", "₡2 400 · ₡4 800 · ₡4 800"],
    ["Costo por lote", "Camote 1 = ₡2 400 + ₡4 800\nÑame 1 = ₡4 800", "₡7 200\n₡4 800"],
    ["Descripción del día", "Armada sola (RN-23)", "Camote 1: abonar (2 h) y aplicar insecticida (4 h). Ñame 1: cargar y acomodar sacos (4 h)."],
], [2400, 3960, 3000])

H(3, "A.7 Comprobante de pago de una semana")
P("Carlos Rodríguez Solís, periodo Semana (07/12/2026 al 13/12/2026), con dos jornadas normales de 8 h:")
T(["Fecha", "Jornada", "Descripción del día", "Monto"], [
    ["Lunes 07/12/2026", "Normal · 8 h", "Ñame 2: sembrar semilla (6 h) y limpiar con guadaña (2 h).", "₡10 000"],
    ["Sábado 12/12/2026", "Normal · 8 h", "Ñame 1: limpiar con guadaña (8 h).", "₡10 000"],
    ["Total", "2 días · 16 h", "₡10 000 + ₡10 000 (RN-27)", "₡20 000"],
], [2200, 1800, 3560, 1800])
P("Cada jornada se calculó y redondeó por separado (8 h × ₡1 200 = ₡9 600 → ₡10 000). El comprobante suma esos totales: ₡20 000, no 16 h × ₡1 200 = ₡19 200 "
  "redondeado, ni 8 h de extras sobre la semana.")
P("Al tocar «Marcar como pagado» y confirmar, se guarda el pago N.º 2 del 12/12/2026 por ₡20 000; las dos jornadas pasan a «Pagada · N.º 2» y lo que se le "
  "debe a Carlos en esa semana queda en ₡0 («Al día»). Si se abre un comprobante de «Todo», la jornada del 27/11/2026 sigue pendiente y es la única que aparece.")

H(3, "A.8 Informe de planilla de todo el periodo")
P("Periodo Todo (27/11/2026 al 12/12/2026), todos los trabajadores, todas las jornadas, con las 8 jornadas del prototipo (se ven en su pantalla Informes). "
  "El ejemplo de un mes completo está en el A.10.")
T(["Trabajador", "Días", "Horas", "Total", "Pagado", "Pendiente"], [
    ["Carlos Rodríguez Solís", "3", "24 h", "₡30 000", "₡0", "₡30 000"],
    ["Juan Pérez Mora", "2", "16 h", "₡24 000", "₡12 000", "₡12 000"],
    ["Luis Vargas Quesada", "2", "19.5 h", "₡24 000", "₡0", "₡24 000"],
    ["Marvin Jiménez Rojas", "1", "6 h", "₡7 000", "₡0", "₡7 000"],
    ["Total", "8", "65.5 h", "₡85 000", "₡12 000", "₡73 000"],
], [2900, 900, 1100, 1500, 1460, 1500])
P("Cada fila suma los totales redondeados de sus jornadas (RN-27, RN-39); lo pagado es la jornada del 30/11/2026 de Juan (pago N.º 1). Por cultivo: Ñame ₡51 200, "
  "Camote ₡17 000, Tiquisque ₡11 116 y Ayote ₡5 684, que suman ₡85 000. Tiquisque y Ayote no dan cifras redondas porque la jornada de Luis del 12/12/2026 "
  "(9.5 h, ₡12 000) se reparte por horas: 5 h → ₡6 316 y 4.5 h → ₡5 684 (RN-11). Por grupo: Control de maleza ₡36 016, Cosecha ₡22 484, Manejo del cultivo ₡19 000 "
  "y Siembra ₡7 500.")

H(3, "A.9 Reclamo de una semana ya pagada")
P("A finales de diciembre, Juan Pérez Mora dice que no se le pagó la semana del 30/11 al 06/12/2026. En Pagos realizados se elige a Juan y su estado de cuenta muestra:")
T(["Semana", "Día", "Jornada", "Monto", "Estado"], [
    ["30/11 al 06/12/2026", "Lunes 30/11/2026", "Dura · 8 h", "₡12 000", "Pagada · N.º 1 · 05/12/2026 5:30 p. m. · Andrés Araya Agüero (andres)"],
    ["07/12 al 13/12/2026", "Viernes 11/12/2026", "Dura · 8 h", "₡12 000", "Pendiente"],
], [1900, 1800, 1300, 1100, 3260])
P("En esa semana Juan trabajó un solo día, el lunes, y se le pagó el 05/12/2026 con el comprobante N.º 1. Se toca «Ver comprobante N.º 1» y se le enseña "
  "o se le envía la imagen con el sello «Pagado» y la firma. El comprobante se ve igual que el día del pago (RN-40). Lo que sí se le debe es el viernes 11/12/2026: ₡12 000.")

H(3, "A.10 Informe general de un mes con varios trabajadores")
P("Mes de diciembre de 2026 con 6 trabajadores (datos de ejemplo calculados con las reglas vigentes): 134 jornadas en 26 días con trabajo, "
  "1 101 h de las cuales 39 h son extra; total de mano de obra ₡1 437 000, pagado ₡1 159 000 en 22 pagos semanales y pendiente ₡278 000. "
  "Promedio por jornada: ₡10 724. Los tres PDF de ejemplo (informe general, estado de cuenta de Juan Pérez y su comprobante N.º 8) están en Documentacion/Ejemplos.")
T(["Semana (lunes a domingo, RN-26)", "Jornadas", "Total", "Pagado", "Pendiente"], [
    ["01/12 al 06/12/2026", "27", "₡280 000", "₡280 000", "₡0"],
    ["07/12 al 13/12/2026", "34", "₡390 000", "₡390 000", "₡0"],
    ["14/12 al 20/12/2026", "34", "₡382 000", "₡382 000", "₡0"],
    ["21/12 al 27/12/2026", "19", "₡185 000", "₡107 000", "₡78 000"],
    ["28/12 al 31/12/2026", "20", "₡200 000", "₡0", "₡200 000"],
    ["Total", "134", "₡1 437 000", "₡1 159 000", "₡278 000"]
], [3160, 1300, 1700, 1600, 1600])
P("La semana del 21 al 27/12 tiene pagos parciales: se les pagó a cuatro trabajadores y a dos no; la del 28 al 31/12 está pendiente. En el informe, el costo por actividad "
  "muestra montos como ₡303 998 (Cosechar) porque el total de cada jornada se reparte al colón entre sus labores (RN-11, Apéndice E).")

H(2, "Apéndice B: Propuesta de estructura JSON (trabajo futuro)")
P("No se implementa en la 2.0 (RF-44 retirado en la ERS 1.12); se conserva como propuesta para el sistema central. Ejemplo con la jornada del A.6. El encabezado y las reglas de formato (RT-09) son la propuesta de estructura común para todas "
  "las aplicaciones de la empresa; Cálculos de Ventas la adoptaría en una versión futura (Apéndice D).")
CODIGO("""{
  "documento": "jornadas",
  "app": "pago_peones",
  "version_app": "2.0",
  "version_json": 1,
  "dispositivo": { "uuid": "d1e5c0a2-7b4e-4c1a-9f00-1a2b3c4d5e6f", "nombre": "Celular de Iván" },
  "generado": "2026-12-07T17:30:00-06:00",
  "desde": "2026-12-07",
  "hasta": "2026-12-07",
  "usuarios": [
    { "uuid": "45196577-2fbc-59c3-9fc1-07bb9b3accfa", "nombre_completo": "Iván Araya", "usuario": "ivan", "rol": "personal" }
  ],
  "trabajadores": [
    { "uuid": "5b0e7c2a-1f3d-4a8e-9c61-2d4f8a7b3e10", "nombre": "Juan", "apellidos": "Pérez Mora",
      "telefono": "88123456", "fecha_registro": "2026-11-04", "activo": true }
  ],
  "cultivos": [
    { "uuid": "0472f455-27af-5e84-8e7f-76b370904758", "nombre": "Camote", "activo": true },
    { "uuid": "bbdceb9d-5ccc-535d-8653-8e0c78076063", "nombre": "Ñame", "activo": true }
  ],
  "lotes": [
    { "uuid": "a7c2e9d4-3b1f-4e6a-8d20-5f9b1c7e4a36", "nombre": "Camote 1",
      "cultivo_uuid": "0472f455-27af-5e84-8e7f-76b370904758", "fecha_siembra": "2026-08-20",
      "descripcion": null, "activo": true },
    { "uuid": "c41b8f03-6d2e-4a97-b5c8-2e7a0d9f1b54", "nombre": "Ñame 1",
      "cultivo_uuid": "bbdceb9d-5ccc-535d-8653-8e0c78076063", "fecha_siembra": "2026-03-15",
      "descripcion": "Sector de abajo, junto a la quebrada", "activo": true }
  ],
  "actividades": [
    { "uuid": "707d7f29-a934-55a8-beca-419c65b59407", "nombre": "Abonar", "grupo_uuid": "29184627-bd74-531e-80d5-698e05878dbe", "grupo": "Manejo del cultivo",
      "general": true, "cultivos": [] },
    { "uuid": "ce60da2a-64a7-5ede-80c0-d578379f0db2", "nombre": "Aplicar insecticida", "grupo_uuid": "29184627-bd74-531e-80d5-698e05878dbe", "grupo": "Manejo del cultivo",
      "general": true, "cultivos": [] },
    { "uuid": "5cf32592-fd27-5820-a781-fbb5020b07cc", "nombre": "Picar semilla", "grupo_uuid": "903ad277-bc08-5d16-b298-655cf7141818", "grupo": "Semilla",
      "general": false, "cultivos": ["bbdceb9d-5ccc-535d-8653-8e0c78076063", "28165c1d-ef66-5182-b0ef-6828004ee818", "0472f455-27af-5e84-8e7f-76b370904758"] },
    { "uuid": "6aaf3cd8-19c7-53d1-a26a-c912720d079c", "nombre": "Cargar y acomodar sacos", "grupo_uuid": "66f915a9-2009-5d57-8ef7-d53a2183b85c", "grupo": "Cosecha",
      "general": true, "cultivos": [] }
  ],
  "tarifas": [
    { "uuid": "9c3a1e77-4b2d-4f0a-8e5c-6a1d2b3c4e5f", "numero": 1, "vigente_desde": "2026-11-04T08:00:00-06:00",
      "horas_base": 8, "precio_hora": 1200, "reconocimiento_dura": 2000,
      "extra_normal": 1300, "extra_dura": 2000,
      "reconocimiento_dura_con_extras": false, "reconocimiento_menos_jornada": false,
      "redondeo_activo": true, "unidad_redondeo": 1000, "modo_redondeo": "mas_cercano" }
  ],
  "jornadas": [
    { "uuid": "3e8f0d6b-9a24-4c7e-b1f5-0c2d7e9a6b41", "id_jornada": 15, "fecha": "2026-12-07",
      "registrada_en": "2026-12-07T15:42:10-06:00", "registrada_por_uuid": "45196577-2fbc-59c3-9fc1-07bb9b3accfa",
      "modificada_en": null, "modificada_por_uuid": null,
      "trabajador_uuid": "5b0e7c2a-1f3d-4a8e-9c61-2d4f8a7b3e10", "trabajador": "Juan Pérez Mora",
      "tarifa_uuid": "9c3a1e77-4b2d-4f0a-8e5c-6a1d2b3c4e5f",
      "tipo_jornada": "normal", "horas": 10,
      "descripcion": "Camote 1: abonar (2 h) y aplicar insecticida (4 h). Ñame 1: cargar y acomodar sacos (4 h).",
      "nota": null,
      "horas_base": 8, "horas_extra": 2,
      "monto_horas": 9600, "monto_extra": 2600, "reconocimiento": 0,
      "subtotal": 12200, "total": 12000,
      "estado_pago": "pagada", "comprobante_uuid": "6d2f9a41-0b7e-4c58-93a1-e4f7c2b8d015",
      "labores": [
        { "lote_uuid": "a7c2e9d4-3b1f-4e6a-8d20-5f9b1c7e4a36", "lote": "Camote 1", "cultivo": "Camote",
          "actividad_uuid": "707d7f29-a934-55a8-beca-419c65b59407", "actividad": "Abonar",
          "horas": 2, "monto": 2400 },
        { "lote_uuid": "a7c2e9d4-3b1f-4e6a-8d20-5f9b1c7e4a36", "lote": "Camote 1", "cultivo": "Camote",
          "actividad_uuid": "ce60da2a-64a7-5ede-80c0-d578379f0db2", "actividad": "Aplicar insecticida",
          "horas": 4, "monto": 4800 },
        { "lote_uuid": "c41b8f03-6d2e-4a97-b5c8-2e7a0d9f1b54", "lote": "Ñame 1", "cultivo": "Ñame",
          "actividad_uuid": "6aaf3cd8-19c7-53d1-a26a-c912720d079c", "actividad": "Cargar y acomodar sacos",
          "horas": 4, "monto": 4800 }
      ] }
  ],
  "comprobantes": [
    { "uuid": "6d2f9a41-0b7e-4c58-93a1-e4f7c2b8d015", "numero": 1,
      "trabajador_uuid": "5b0e7c2a-1f3d-4a8e-9c61-2d4f8a7b3e10", "desde": "2026-12-07", "hasta": "2026-12-13",
      "dias": 1, "horas": 10, "total": 12000, "sociedad": "Hermanos Araya",
      "pagado_en": "2026-12-12T16:05:00-06:00",
      "pagado_por_uuid": "45196577-2fbc-59c3-9fc1-07bb9b3accfa", "pagado_por": "Iván Araya", "pagado_por_usuario": "ivan",
      "anulado_en": null, "anulado_por_uuid": null, "motivo_anulacion": null,
      "jornadas": ["3e8f0d6b-9a24-4c7e-b1f5-0c2d7e9a6b41"] }
  ]
}""".split("\n"))
P("Reglas del formato:")
B("Las jornadas citan los catálogos por su **UUID** y repiten el nombre solo para leerlo a simple vista; el sistema central decide por el UUID.")
B("El documento incluye completos los trabajadores, cultivos, lotes, actividades y tarifas que usan sus jornadas, para que el sistema central pueda crearlos si no los tiene.")
B("Cada labor cita su **lote** por UUID; el cultivo se repite solo para leerlo, porque sale del lote. Así el sistema central puede sumar el costo por lote y por cultivo.")
B("descripcion es la descripción del día armada por la aplicación (RN-23) y nota es el texto libre opcional que escribió el administrador (RF-14).")
B("usuarios trae solo nombre, usuario y tipo de las cuentas que aparecen en el documento; nunca contraseñas, huellas ni códigos de recuperación (RN-32). Las jornadas y los pagos citan la cuenta por UUID (RN-34).")
B("estado_pago es «pendiente» o «pagada» (RN-29); si está pagada, comprobante_uuid cita el pago vigente. comprobantes trae los pagos del periodo, también los anulados, para que el sistema central lleve la cuenta de lo pagado.")
B("Las fechas van en ISO 8601 (aaaa-mm-dd y, con hora, la zona −06:00 de Costa Rica); los montos y las horas, como números sin formato.")
B("version_json sube solo si se quita o cambia el significado de una clave; agregar claves nuevas no la cambia.")

H(2, "Apéndice C: Modelo de datos (versión 1)")
P("Modelo relacional normalizado de la base de datos local planilla_campo.db. Los números con decimales (horas, subtotal) se guardan como TEXT, igual que en Cálculos "
  "de Ventas, para no perder exactitud; los montos enteros, como INTEGER; las fechas, como TEXT en ISO 8601.")
import os as _os
_DIAG = _os.path.join(_os.path.dirname(_os.path.abspath(SALIDA)), "Diagramas", "Bases de Datos", "Diagrama entidad-relacion.png")
if _os.path.exists(_DIAG):
    P("Diagrama entidad-relación (17 tablas; la imagen completa, para ampliar, está en Documentacion/Diagramas/Bases de Datos/Diagrama entidad-relacion.png y se "
      "genera con Documentacion/Herramientas/diagrama_bd.py a partir del SQL de este apéndice):")
    d.add_picture(_DIAG, width=docx.shared.Cm(16.5))
    d.paragraphs[-1].alignment = 1
T(["Tabla", "Columnas", "Relación y uso"], [
    ["dispositivo", "id (= 1), uuid, nombre, sociedad, dueno_id, creado_en", "Una sola fila; identifica el celular (RF-52); dueno_id es la cuenta del dueño escogida en la configuración (RF-68)."],
    ["trabajadores", "id, uuid, nombre, apellidos, telefono, fecha_registro, activo", "Catálogo de trabajadores; 1 : N con jornadas."],
    ["cultivos", "id, uuid, nombre, descripcion, foto, activo", "Catálogo común con Cálculos de Ventas (mismas columnas y UUID); 1 : N con lotes; N : M con actividades."],
    ["lotes", "id, uuid, cultivo_id, nombre, fecha_siembra, descripcion, activo", "Cada siembra de un cultivo (Ñame 1, Ñame 2); nombre único en la finca (RN-22); 1 : N con labores. La descripción puede decir el sector donde está."],
    ["grupos_actividad", "id, uuid, nombre, orden", "Grupos de actividades con UUID fijos (RN-38, Apéndice C.3)."],
    ["actividades", "id, uuid, grupo_id, nombre, descripcion, general, activo", "Catálogo compartido; general = 1 vale para todos los cultivos (RN-25); cada una en un grupo (RN-38)."],
    ["cultivo_actividades", "cultivo_id, actividad_id, activo", "Relación N : M de las actividades propias; llave primaria compuesta (RF-32)."],
    ["tarifas", "id, uuid, numero, vigente_desde, horas_base, precio_hora, reconocimiento_dura, extra_normal, extra_dura, reconocimiento_dura_con_extras, reconocimiento_menos_jornada, redondeo_activo, unidad_redondeo, modo_redondeo, nota", "Historial inmutable (RN-13); la vigente es la de mayor número; 1 : N con jornadas."],
    ["jornadas", "id, uuid, trabajador_id, tarifa_id, fecha, tipo, horas, descripcion, nota, registrada_en, registrada_por, modificada_en, modificada_por", "Datos de entrada de la jornada: horas del día (RF-56), descripción del día armada por la aplicación (RN-23) y nota libre (RF-14); UNIQUE (trabajador_id, fecha) (RN-12)."],
    ["labores", "id, jornada_id, lote_id, actividad_id, horas, monto", "1 : N con jornadas; un disparador comprueba que la actividad esté asociada al cultivo del lote (RN-14); UNIQUE (jornada_id, lote_id, actividad_id) (RN-20). monto = reparto (RN-11)."],
    ["resultados_jornada", "jornada_id, horas_base, horas_extra, monto_horas, monto_extra, reconocimiento, subtotal, total", "1 : 1 con jornadas; registro histórico de lo calculado, como resultados_venta en Cálculos de Ventas."],
    ["comprobantes", "id, uuid, numero, trabajador_id, desde, hasta, dias, horas, total, sociedad, pagado_en, pagado_por, pagado_por_nombre, pagado_por_usuario, anulado_en, anulado_por, motivo_anulacion", "Pagos registrados (RF-63); numero UNIQUE consecutivo. anulado_en NULL = pago vigente (RF-66)."],
    ["comprobante_jornadas", "id, comprobante_id, jornada_id, jornada_uuid, fecha, tipo_jornada, horas, descripcion, monto", "Jornadas de cada pago, con una copia de lo que se pagó (RN-40). Un disparador impide que una jornada esté en dos pagos vigentes (RN-29); otros impiden modificar o borrar estas filas. Si una jornada de un pago anulado se elimina, jornada_id queda vacío y la copia se conserva. El estado de pago de una jornada se deduce de aquí."],
    ["usuarios", "id, uuid, nombre_completo, usuario, rol, clave_hash, clave_sal, debe_cambiar_clave, intentos_fallidos, bloqueado_hasta, activo, activada_en, ultimo_ingreso", "Las tres cuentas de los socios, con UUID fijos (C.5; Módulo 11); sin contraseña hasta que se activan en el celular; rol administrador (una sola) o personal; usuario UNIQUE sin distinguir mayúsculas."],
    ["bitacora", "id, uuid, fecha_hora, usuario_id, accion, registro_uuid, detalle", "Auditoría de acciones (RF-76); solo se agregan filas."],
    ["respaldos", "id, uuid, generado_en, generado_por, archivo, tamano_bytes, cantidad_jornadas, cantidad_pagos, huella_sha256", "Registro de cada copia de seguridad generada (RF-85, RF-86); generado_por es la cuenta."],
    ["seguridad", "id (= 1), recuperacion_hash, recuperacion_sal", "Código de recuperación del administrador general (RF-72)."],
], [2000, 3960, 3400])
H(3, "C.1 Definición SQL (propuesta)")
CODIGO("""CREATE TABLE usuarios (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    uuid TEXT NOT NULL UNIQUE,
    nombre_completo TEXT NOT NULL,
    usuario TEXT NOT NULL UNIQUE COLLATE NOCASE,
    rol TEXT NOT NULL CHECK (rol IN ('administrador', 'personal')),
    clave_hash TEXT,
    clave_sal TEXT,
    debe_cambiar_clave INTEGER NOT NULL DEFAULT 0 CHECK (debe_cambiar_clave IN (0, 1)),
    intentos_fallidos INTEGER NOT NULL DEFAULT 0,
    bloqueado_hasta TEXT,
    activo INTEGER NOT NULL DEFAULT 1 CHECK (activo IN (0, 1)),
    activada_en TEXT,
    ultimo_ingreso TEXT,
    CHECK ((clave_hash IS NULL) = (activada_en IS NULL) AND (clave_hash IS NULL) = (clave_sal IS NULL))
);
CREATE UNIQUE INDEX un_solo_administrador ON usuarios(rol) WHERE rol = 'administrador';
CREATE TABLE trabajadores (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    uuid TEXT NOT NULL UNIQUE,
    nombre TEXT NOT NULL,
    apellidos TEXT NOT NULL,
    telefono TEXT CHECK (telefono IS NULL OR (length(telefono) = 8 AND telefono NOT GLOB '*[^0-9]*')),
    fecha_registro TEXT NOT NULL,
    activo INTEGER NOT NULL DEFAULT 1 CHECK (activo IN (0, 1))
);
CREATE TABLE cultivos (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    uuid TEXT NOT NULL UNIQUE,
    nombre TEXT NOT NULL UNIQUE,
    descripcion TEXT,
    foto TEXT,
    activo INTEGER NOT NULL DEFAULT 1 CHECK (activo IN (0, 1))
);
CREATE TABLE lotes (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    uuid TEXT NOT NULL UNIQUE,
    cultivo_id INTEGER NOT NULL REFERENCES cultivos(id),
    nombre TEXT NOT NULL UNIQUE,
    fecha_siembra TEXT,
    descripcion TEXT,
    activo INTEGER NOT NULL DEFAULT 1 CHECK (activo IN (0, 1))
);
CREATE TABLE grupos_actividad (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    uuid TEXT NOT NULL UNIQUE,
    nombre TEXT NOT NULL UNIQUE,
    orden INTEGER NOT NULL UNIQUE
);
CREATE TABLE actividades (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    uuid TEXT NOT NULL UNIQUE,
    grupo_id INTEGER NOT NULL REFERENCES grupos_actividad(id),
    nombre TEXT NOT NULL UNIQUE,
    descripcion TEXT,
    general INTEGER NOT NULL DEFAULT 0 CHECK (general IN (0, 1)),
    activo INTEGER NOT NULL DEFAULT 1 CHECK (activo IN (0, 1))
);
CREATE TABLE cultivo_actividades (
    cultivo_id INTEGER NOT NULL REFERENCES cultivos(id),
    actividad_id INTEGER NOT NULL REFERENCES actividades(id),
    activo INTEGER NOT NULL DEFAULT 1 CHECK (activo IN (0, 1)),
    PRIMARY KEY (cultivo_id, actividad_id)
);
CREATE TABLE tarifas (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    uuid TEXT NOT NULL UNIQUE,
    numero INTEGER NOT NULL UNIQUE,
    vigente_desde TEXT NOT NULL,
    horas_base TEXT NOT NULL CHECK (CAST(horas_base AS REAL) > 0 AND CAST(horas_base AS REAL) <= 16),
    precio_hora INTEGER NOT NULL CHECK (precio_hora > 0),
    reconocimiento_dura INTEGER NOT NULL CHECK (reconocimiento_dura >= 0),
    extra_normal INTEGER NOT NULL CHECK (extra_normal > 0),
    extra_dura INTEGER NOT NULL CHECK (extra_dura > 0),
    reconocimiento_dura_con_extras INTEGER NOT NULL DEFAULT 0 CHECK (reconocimiento_dura_con_extras IN (0, 1)),
    reconocimiento_menos_jornada INTEGER NOT NULL DEFAULT 0 CHECK (reconocimiento_menos_jornada IN (0, 1)),
    redondeo_activo INTEGER NOT NULL DEFAULT 1 CHECK (redondeo_activo IN (0, 1)),
    unidad_redondeo INTEGER NOT NULL DEFAULT 1000 CHECK (unidad_redondeo IN (100, 500, 1000)),
    modo_redondeo TEXT NOT NULL DEFAULT 'mas_cercano' CHECK (modo_redondeo IN ('mas_cercano', 'arriba', 'abajo')),
    nota TEXT,
    creada_por INTEGER REFERENCES usuarios(id)
);
CREATE TABLE jornadas (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    uuid TEXT NOT NULL UNIQUE,
    trabajador_id INTEGER NOT NULL REFERENCES trabajadores(id),
    tarifa_id INTEGER NOT NULL REFERENCES tarifas(id),
    fecha TEXT NOT NULL,
    tipo TEXT NOT NULL CHECK (tipo IN ('normal', 'dura')),
    horas TEXT NOT NULL CHECK (CAST(horas AS REAL) > 0 AND CAST(horas AS REAL) <= 16),
    descripcion TEXT NOT NULL,
    nota TEXT CHECK (nota IS NULL OR length(nota) <= 200),
    registrada_en TEXT NOT NULL,
    registrada_por INTEGER NOT NULL REFERENCES usuarios(id),
    modificada_en TEXT,
    modificada_por INTEGER REFERENCES usuarios(id),
    UNIQUE (trabajador_id, fecha)
);
CREATE TABLE labores (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    jornada_id INTEGER NOT NULL REFERENCES jornadas(id) ON DELETE CASCADE,
    lote_id INTEGER NOT NULL REFERENCES lotes(id),
    actividad_id INTEGER NOT NULL REFERENCES actividades(id),
    horas TEXT NOT NULL CHECK (CAST(horas AS REAL) > 0 AND CAST(horas AS REAL) * 2 = CAST(CAST(horas AS REAL) * 2 AS INTEGER)),
    monto INTEGER NOT NULL,
    UNIQUE (jornada_id, lote_id, actividad_id)
);
CREATE TRIGGER labores_actividad_del_cultivo BEFORE INSERT ON labores
WHEN (SELECT general FROM actividades WHERE id = NEW.actividad_id) = 0
 AND NOT EXISTS (SELECT 1 FROM lotes l JOIN cultivo_actividades ca ON ca.cultivo_id = l.cultivo_id
                 WHERE l.id = NEW.lote_id AND ca.actividad_id = NEW.actividad_id)
BEGIN SELECT RAISE(ABORT, 'actividad no asociada al cultivo del lote'); END;
CREATE TRIGGER labores_actividad_del_cultivo_upd BEFORE UPDATE OF lote_id, actividad_id ON labores
WHEN (SELECT general FROM actividades WHERE id = NEW.actividad_id) = 0
 AND NOT EXISTS (SELECT 1 FROM lotes l JOIN cultivo_actividades ca ON ca.cultivo_id = l.cultivo_id
                 WHERE l.id = NEW.lote_id AND ca.actividad_id = NEW.actividad_id)
BEGIN SELECT RAISE(ABORT, 'actividad no asociada al cultivo del lote'); END;
CREATE TABLE resultados_jornada (
    jornada_id INTEGER PRIMARY KEY REFERENCES jornadas(id) ON DELETE CASCADE,
    horas_base TEXT NOT NULL,
    horas_extra TEXT NOT NULL,
    monto_horas TEXT NOT NULL,
    monto_extra TEXT NOT NULL,
    reconocimiento INTEGER NOT NULL,
    subtotal TEXT NOT NULL,
    total INTEGER NOT NULL
);
CREATE INDEX idx_jornadas_fecha ON jornadas(fecha);
CREATE INDEX idx_labores_jornada ON labores(jornada_id);
CREATE INDEX idx_labores_lote ON labores(lote_id);
CREATE INDEX idx_lotes_cultivo ON lotes(cultivo_id);
CREATE TABLE comprobantes (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    uuid TEXT NOT NULL UNIQUE,
    numero INTEGER NOT NULL UNIQUE,
    trabajador_id INTEGER NOT NULL REFERENCES trabajadores(id),
    desde TEXT NOT NULL,
    hasta TEXT NOT NULL CHECK (hasta >= desde),
    dias INTEGER NOT NULL,
    horas TEXT NOT NULL,
    total INTEGER NOT NULL,
    sociedad TEXT NOT NULL,
    pagado_en TEXT NOT NULL,
    pagado_por INTEGER NOT NULL REFERENCES usuarios(id),
    pagado_por_nombre TEXT NOT NULL,
    pagado_por_usuario TEXT NOT NULL,
    anulado_en TEXT,
    anulado_por INTEGER REFERENCES usuarios(id),
    motivo_anulacion TEXT,
    CHECK ((anulado_en IS NULL) = (anulado_por IS NULL))
);
CREATE TABLE comprobante_jornadas (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    comprobante_id INTEGER NOT NULL REFERENCES comprobantes(id),
    jornada_id INTEGER REFERENCES jornadas(id) ON DELETE SET NULL,
    jornada_uuid TEXT NOT NULL,
    fecha TEXT NOT NULL,
    tipo_jornada TEXT NOT NULL,
    horas TEXT NOT NULL,
    descripcion TEXT NOT NULL,
    monto INTEGER NOT NULL,
    UNIQUE (comprobante_id, jornada_uuid)
);
CREATE INDEX idx_comprobante_jornadas_jornada ON comprobante_jornadas(jornada_id);
CREATE TRIGGER pago_doble BEFORE INSERT ON comprobante_jornadas
WHEN EXISTS (SELECT 1 FROM comprobante_jornadas cj JOIN comprobantes c ON c.id = cj.comprobante_id
             WHERE cj.jornada_id = NEW.jornada_id AND c.anulado_en IS NULL)
BEGIN SELECT RAISE(ABORT, 'la jornada ya está en un pago vigente'); END;
CREATE TRIGGER comprobantes_sin_borrar BEFORE DELETE ON comprobantes
BEGIN SELECT RAISE(ABORT, 'un pago no se borra: se anula'); END;
CREATE TRIGGER comprobantes_solo_anular BEFORE UPDATE ON comprobantes
WHEN OLD.anulado_en IS NOT NULL
  OR NEW.uuid IS NOT OLD.uuid OR NEW.numero IS NOT OLD.numero OR NEW.trabajador_id IS NOT OLD.trabajador_id
  OR NEW.desde IS NOT OLD.desde OR NEW.hasta IS NOT OLD.hasta OR NEW.dias IS NOT OLD.dias OR NEW.horas IS NOT OLD.horas
  OR NEW.total IS NOT OLD.total OR NEW.sociedad IS NOT OLD.sociedad OR NEW.pagado_en IS NOT OLD.pagado_en
  OR NEW.pagado_por IS NOT OLD.pagado_por OR NEW.pagado_por_nombre IS NOT OLD.pagado_por_nombre
  OR NEW.pagado_por_usuario IS NOT OLD.pagado_por_usuario
BEGIN SELECT RAISE(ABORT, 'un pago solo se puede anular, una vez'); END;
CREATE TRIGGER comprobante_jornadas_sin_borrar BEFORE DELETE ON comprobante_jornadas
BEGIN SELECT RAISE(ABORT, 'el detalle de un pago no se borra'); END;
CREATE TRIGGER comprobante_jornadas_fijas BEFORE UPDATE ON comprobante_jornadas
WHEN NOT (NEW.jornada_id IS NULL AND OLD.jornada_id IS NOT NULL
          AND NEW.comprobante_id = OLD.comprobante_id AND NEW.jornada_uuid = OLD.jornada_uuid
          AND NEW.fecha = OLD.fecha AND NEW.tipo_jornada = OLD.tipo_jornada AND NEW.horas = OLD.horas
          AND NEW.descripcion = OLD.descripcion AND NEW.monto = OLD.monto)
BEGIN SELECT RAISE(ABORT, 'el detalle de un pago no se modifica'); END;
CREATE TRIGGER jornada_pagada_sin_borrar BEFORE DELETE ON jornadas
WHEN EXISTS (SELECT 1 FROM comprobante_jornadas cj JOIN comprobantes c ON c.id = cj.comprobante_id
             WHERE cj.jornada_id = OLD.id AND c.anulado_en IS NULL)
BEGIN SELECT RAISE(ABORT, 'la jornada está pagada: primero se anula el pago'); END;
CREATE TRIGGER jornada_pagada_sin_cambios BEFORE UPDATE ON jornadas
WHEN EXISTS (SELECT 1 FROM comprobante_jornadas cj JOIN comprobantes c ON c.id = cj.comprobante_id
             WHERE cj.jornada_id = OLD.id AND c.anulado_en IS NULL)
BEGIN SELECT RAISE(ABORT, 'la jornada está pagada: primero se anula el pago'); END;
CREATE TABLE dispositivo (
    id INTEGER PRIMARY KEY CHECK (id = 1),
    uuid TEXT NOT NULL UNIQUE,
    nombre TEXT NOT NULL,
    sociedad TEXT NOT NULL DEFAULT 'Hermanos Araya',
    dueno_id INTEGER REFERENCES usuarios(id),
    creado_en TEXT NOT NULL
);
CREATE TABLE seguridad (
    id INTEGER PRIMARY KEY CHECK (id = 1),
    recuperacion_hash TEXT NOT NULL,
    recuperacion_sal TEXT NOT NULL
);
CREATE TABLE respaldos (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    uuid TEXT NOT NULL UNIQUE,
    generado_en TEXT NOT NULL,
    generado_por INTEGER NOT NULL REFERENCES usuarios(id),
    archivo TEXT NOT NULL,
    tamano_bytes INTEGER NOT NULL,
    cantidad_jornadas INTEGER NOT NULL,
    cantidad_pagos INTEGER NOT NULL,
    huella_sha256 TEXT NOT NULL
);
CREATE TABLE bitacora (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    uuid TEXT NOT NULL UNIQUE,
    fecha_hora TEXT NOT NULL,
    usuario_id INTEGER NOT NULL REFERENCES usuarios(id),
    accion TEXT NOT NULL,
    registro_uuid TEXT,
    detalle TEXT
);
CREATE INDEX idx_bitacora_fecha ON bitacora(fecha_hora);
CREATE TRIGGER bitacora_sin_cambios BEFORE UPDATE ON bitacora
BEGIN SELECT RAISE(ABORT, 'la bitácora no se modifica'); END;
CREATE TRIGGER bitacora_sin_borrar BEFORE DELETE ON bitacora
BEGIN SELECT RAISE(ABORT, 'la bitácora no se borra'); END;""".split("\n"))
P("Que las horas del día sean la suma de sus labores (RN-09), que "
  "la descripción siga el formato de RN-23 y que las tarifas usadas no se modifiquen (RN-13) lo garantiza el módulo core y lo comprueban las pruebas del "
  "esquema. Las horas del día se guardan en jornadas (son un dato de entrada); resultados_jornada guarda solo lo calculado.")
H(3, "C.2 Cultivos iniciales con UUID fijos (comunes con Cálculos de Ventas)")
P("Los UUID son de versión 5, calculados a partir del nombre, para que ambas aplicaciones generen exactamente los mismos.")
T(["Cultivo", "UUID"], [
    ["Tiquisque", "28165c1d-ef66-5182-b0ef-6828004ee818"],
    ["Ayote", "769f4206-5943-503b-b423-5d893188ac48"],
    ["Camote", "0472f455-27af-5e84-8e7f-76b370904758"],
    ["Ñame", "bbdceb9d-5ccc-535d-8653-8e0c78076063"],
], [2600, 6760])
P("No se instalan lotes: el administrador crea en la aplicación los que tiene la finca (Ñame 1, Ñame 2, Camote 1…), cada uno con un UUID aleatorio (versión 4), "
  "porque cada siembra es única y nace en un celular.")
H(3, "C.3 Actividades iniciales (lista definitiva de los socios, diciembre de 2026)")
P("Lista enviada por los socios: 32 actividades en 8 grupos; 20 son generales (todos los cultivos) y 12 propias de los cultivos indicados. "
  "Los UUID son de versión 5: «empresa:grupo-actividad:» o «empresa:actividad:» más el nombre en minúscula. Se cargan como datos iniciales; después se pueden agregar otras en la aplicación (RF-31, RF-78).")
T(["Orden", "Grupo", "UUID"], [
    ["1", "Preparación de terreno", "6537a5f6-a80a-507d-93bb-bb07f9f5aa9a"],
    ["2", "Semilla", "903ad277-bc08-5d16-b298-655cf7141818"],
    ["3", "Siembra", "6bc346a0-fba4-504f-9d1e-f282ce429660"],
    ["4", "Control de maleza", "d0d6c420-b733-5a11-8d48-9dfd41c6bd0d"],
    ["5", "Manejo del cultivo", "29184627-bd74-531e-80d5-698e05878dbe"],
    ["6", "Cosecha", "66f915a9-2009-5d57-8ef7-d53a2183b85c"],
    ["7", "Transporte", "cfe47dfd-00f1-507e-a3ee-42722c88a751"],
    ["8", "Supervisión", "7757e590-0b02-5f5a-99e8-f4fe99012d1a"],
], [1000, 3200, 5160])
T(["Grupo", "Actividad", "Cultivos", "UUID"], [
    ["Preparación de terreno", "Mecanizar", "Todos", "77c29b59-e25e-5e0c-bdbc-7adb2d265aad"],
    ["Preparación de terreno", "Lomillar", "Todos", "0eaa30b7-1d7b-5f05-b8cc-93fa939de4de"],
    ["Preparación de terreno", "Alistar terreno", "Todos", "d6f051df-c945-59d9-90fa-5d9e418a69bd"],
    ["Semilla", "Seleccionar semilla", "Ñame, Tiquisque", "ae539578-48b5-58ac-a680-ee40c2bdc8ab"],
    ["Semilla", "Pelar semilla", "Ñame", "5c0f09d7-186b-57aa-8d2f-0496c03c6850"],
    ["Semilla", "Picar semilla", "Ñame, Tiquisque, Camote", "5cf32592-fd27-5820-a781-fbb5020b07cc"],
    ["Semilla", "Cortar semilla", "Camote", "c4c2959f-e325-5a22-bff7-e7ed00449550"],
    ["Semilla", "Curar semilla", "Ñame, Tiquisque", "2e522472-3e6f-55b0-89d1-4a1bc725e358"],
    ["Semilla", "Preparar y ensacar semilla", "Tiquisque", "cfd631ae-2477-577f-af22-f2cfb31de479"],
    ["Siembra", "Hacer huecos", "Tiquisque", "94b05b1a-2d78-50d9-8fc4-0368e81723ca"],
    ["Siembra", "Sembrar semilla", "Todos", "d82ae2d8-a228-5c8d-a759-2185c678f30b"],
    ["Siembra", "Enterrar semilla", "Todos", "bb0b44e1-4a42-5e79-bb2a-fb90451b92c8"],
    ["Control de maleza", "Sellar", "Todos", "1faeb19e-c118-544e-8a51-759b3f934456"],
    ["Control de maleza", "Limpiar con guadaña", "Todos", "1c8a2270-9edb-5a89-ae33-72eb2a2af3fe"],
    ["Control de maleza", "Limpiar con machete", "Todos", "25f74871-7775-5983-98ab-0d53b7217f1c"],
    ["Manejo del cultivo", "Aporcar", "Tiquisque", "348cff8c-f60c-5548-9bc7-1a7b605e977b"],
    ["Manejo del cultivo", "Abonar", "Todos", "707d7f29-a934-55a8-beca-419c65b59407"],
    ["Manejo del cultivo", "Aplicar insecticida", "Todos", "ce60da2a-64a7-5ede-80c0-d578379f0db2"],
    ["Manejo del cultivo", "Aplicar fungicida", "Todos", "37fd0f30-3bd1-5749-b9bd-ca993254c417"],
    ["Manejo del cultivo", "Aplicar foliar", "Todos", "1e341fe0-1c1d-5d43-aa48-d36fce094c23"],
    ["Manejo del cultivo", "Regar", "Camote", "bd59de81-96b8-5100-95b9-2da28e646517"],
    ["Manejo del cultivo", "Juntar varillas", "Ñame", "493f3a56-e74f-5d91-921f-7d0768f751d5"],
    ["Cosecha", "Buscar y arrancar", "Tiquisque", "0d246fc8-5e87-51dc-80b0-0b43ab97bf98"],
    ["Cosecha", "Cortar ayote", "Ayote", "7520387b-cffe-536e-82d4-42fd13b5f91b"],
    ["Cosecha", "Cosechar", "Todos", "7ad7cb16-fe7a-5704-b58d-9e685f06a1ee"],
    ["Cosecha", "Seleccionar producto", "Todos", "ce357746-026f-5e08-9671-a8eedca364cc"],
    ["Cosecha", "Pesar", "Todos", "0c3b55f6-2124-5eee-874e-08ef9971b7d4"],
    ["Cosecha", "Cargar y acomodar sacos", "Todos", "6aaf3cd8-19c7-53d1-a26a-c912720d079c"],
    ["Transporte", "Jalar semilla o producto", "Todos", "4bed2383-cac7-50bf-af45-1f6eb56bae69"],
    ["Transporte", "Transportar peones", "Todos", "ea7d97ea-48ee-5fe0-8957-98457ca9869f"],
    ["Supervisión", "Supervisar trabajo", "Todos", "d9a119cd-4a36-5e35-a017-7bbb844f1fe8"],
    ["Supervisión", "Supervisar venta", "Todos", "044d3a98-c81d-53b3-8370-0c3b5474b279"],
], [2000, 2300, 1700, 3360])
P("Descripciones iniciales: **Mecanizar**: arar con maquinaria. **Sellar**: con veneno: paraquat y sellador (producto Zeus), para que no nazca la semilla de maleza por un tiempo. **Aplicar fungicida**: sobre todo en tiquisque. **Seleccionar producto**: seleccionar el producto cosechado (distinta de «Seleccionar semilla»).")
H(3, "C.4 Primera apertura de la versión 2.0")
for t in [
    "Se crean todas las tablas y se cargan los cultivos, las actividades y las cuentas iniciales (C.2, C.3 y C.5); se genera el UUID del dispositivo.",
    "Se hace la configuración inicial presencial (RF-68): se activa la cuenta del administrador general, se muestra el código de recuperación del celular, se escoge el dueño y se activa su cuenta; sin ella no se puede seguir.",
    "Se crea la tarifa N.º 1 con los valores por defecto (los mismos de la 1.0), vigente desde la primera apertura, a nombre del administrador general.",
    "No se lee nada de la 1.0: se desinstala antes (RT-08) y no guardaba cálculos (Módulo 10 descartado).",
]:
    B(t)

H(3, "C.5 Cuentas incluidas con UUID fijos")
P("Los UUID son de versión 5, calculados con el prefijo «empresa:usuario:» y el usuario, para que las tres cuentas tengan el mismo UUID en todos los celulares y en el sistema central. Vienen sin contraseña (RN-37).")
T(["Cuenta", "Usuario", "Tipo", "UUID"], [
    ["Andrés Araya Agüero", "andres", "Administrador general", "3b78d61a-de8a-5ecd-a684-79020b08234b"],
    ["Iván Araya", "ivan", "Personal", "45196577-2fbc-59c3-9fc1-07bb9b3accfa"],
    ["Edward Araya", "edward", "Personal", "5027d4b2-be02-51c9-8b6f-4f8a54d51775"],
], [2400, 1200, 1900, 3860])

H(2, "Apéndice D: Trabajo futuro")
for t in [
    "**Sincronización con una base de datos web (decisión del 15/12/2026, después de la 2.0):** la aplicación sigue guardando todo en el celular, porque en la finca no siempre hay señal; al llegar a la casa con internet, los registros nuevos o modificados se suben solos a una base de datos en un servidor web (posiblemente un plan gratuito, por definir). Así se juntan los datos de los celulares de los socios. Los UUID de todos los registros (RN-18) evitan duplicados, y el JSON del Apéndice B es la base del formato de intercambio.",
    "**Copias de la base del servidor en Google Drive:** la base de datos web se respalda en Google Drive, en otro ambiente, para restaurarla si algo le pasa al servidor.",
    "**Sistema central y API:** cargar los datos de esta aplicación y de Cálculos de Ventas en un sistema central de la empresa.",
    "**Estructura común en Cálculos de Ventas:** agregar UUID a sus registros, los mismos UUID fijos de los cultivos y el encabezado JSON del Apéndice B.",
    "**Ventas por lote:** que Cálculos de Ventas registre de qué lote sale cada venta (con los mismos UUID de lote), para que el sistema central calcule la ganancia de cada siembra: ventas del lote menos su costo de mano de obra.",
    "**Pagos parciales y adelantos:** pagar solo una parte de lo pendiente o registrar adelantos que se descuentan en el siguiente comprobante.",
    "**Trabajadores:** cédula y otros datos que pida el sistema central o la CCSS.",
    "**Versión para iPhone:** reutilizar el módulo core mediante Kotlin Multiplatform.",
]:
    B(t)

H(2, "Apéndice E: Puntos por confirmar")
P("En esta versión no quedan puntos abiertos: los socios confirmaron el reparto al colón (RN-11), la corrección con la tarifa original (RF-20), el domingo con la misma "
  "tarifa (RN-42), Android 8.0 como mínimo (RT-01) y un APK lo más liviano posible (RNF-11). Las preguntas nuevas que surjan al programar se anotarán aquí.")

d.save(SALIDA)
print("ERS generada:", SALIDA)
