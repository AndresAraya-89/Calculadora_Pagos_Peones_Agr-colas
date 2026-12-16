# -*- coding: utf-8 -*-
"""Utilidades comunes para generar los documentos .docx de Planilla de Campo (Historias de Usuario,
Casos de Uso, Modelo de Dominio y Procesos) con el mismo formato que la ERS: se usa como machote la ERS
de Cálculos de Ventas (estilos, viñetas, márgenes y pie de página) y se reemplaza todo el contenido."""
import os
from xml.sax.saxutils import escape
import docx
from docx.oxml import parse_xml
from docx.shared import Cm

MACHOTE = r"C:\Users\User\Desktop\Calculos_Ventas\Documentacion\ERS.docx"
W = 'xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main"'
AZUL = "1A5276"
TEXTO = "1F2D3D"
FECHA = "Diciembre, 2026"
AUTOR = "Andrés Araya Agüero"
STAKEHOLDER = "Socios de la finca (Hermanos Araya)"
APP = "Planilla de Campo"
SUBTITULO = "App Android para el registro y el pago de jornadas agrícolas"


def r(texto, bold=False, color=None, size=None, font="Arial", italic=False):
    rpr = f'<w:rFonts w:ascii="{font}" w:cs="{font}" w:eastAsia="{font}" w:hAnsi="{font}"/>'
    if bold:
        rpr += "<w:b/><w:bCs/>"
    if italic:
        rpr += "<w:i/><w:iCs/>"
    if color:
        rpr += f'<w:color w:val="{color}"/>'
    if size:
        rpr += f'<w:sz w:val="{size}"/><w:szCs w:val="{size}"/>'
    return f'<w:r><w:rPr>{rpr}</w:rPr><w:t xml:space="preserve">{escape(texto)}</w:t></w:r>'


def runs(texto, **kw):
    """**negrita** dentro del texto."""
    partes = texto.split("**")
    return "".join(r(p, bold=(i % 2 == 1) or kw.get("bold", False), **{k: v for k, v in kw.items() if k != "bold"})
                   for i, p in enumerate(partes) if p)


class Documento:
    def __init__(self, pie, titulo, asunto):
        self.d = docx.Document(MACHOTE)
        body = self.d.element.body
        self.sect = body[-1]
        for el in list(body):
            if el is not self.sect:
                body.remove(el)
        for t in self.d.sections[0].footer._element.iter("{http://schemas.openxmlformats.org/wordprocessingml/2006/main}t"):
            if "Cálculos de Ventas" in (t.text or ""):
                t.text = pie + " · Página "
        cp = self.d.core_properties
        cp.title = titulo
        cp.subject = asunto
        cp.author = AUTOR

    def add(self, xml):
        self.sect.addprevious(parse_xml(xml))

    def P(self, texto, after=120, line=300, jc=None, keep=False, **kw):
        j = f'<w:jc w:val="{jc}"/>' if jc else ""
        k = "<w:keepNext/>" if keep else ""
        self.add(f'<w:p {W}><w:pPr>{k}<w:spacing w:after="{after}" w:line="{line}"/>{j}</w:pPr>{runs(texto, **kw)}</w:p>')

    def ETQ(self, etiqueta, texto, after=40):
        """«Etiqueta:» en negrita seguida del texto."""
        self.add(f'<w:p {W}><w:pPr><w:spacing w:after="{after}" w:line="290"/></w:pPr>{r(etiqueta + ":", bold=True)}{runs(" " + texto)}</w:p>')

    def VACIO(self):
        self.add(f"<w:p {W}/>")

    def SALTO(self):
        self.add(f'<w:p {W}><w:r><w:br w:type="page"/></w:r></w:p>')

    def H(self, nivel, texto):
        self.add(f'<w:p {W}><w:pPr><w:pStyle w:val="Heading{nivel}"/></w:pPr>{r(texto)}</w:p>')

    def B(self, texto):
        self.add(f'<w:p {W}><w:pPr><w:pStyle w:val="ListParagraph"/><w:numPr><w:ilvl w:val="0"/><w:numId w:val="2"/></w:numPr>'
                 f'<w:spacing w:after="80" w:line="290"/></w:pPr>{runs(texto)}</w:p>')

    def TITULO_AZUL(self, texto, antes=240):
        self.add(f'<w:p {W}><w:pPr><w:keepNext/><w:spacing w:after="80" w:before="{antes}"/></w:pPr>'
                 f'{r(texto, bold=True, color=AZUL, size=23)}</w:p>')

    def T(self, cabeza, filas, anchos, primera_negrita=True, cabeza_lateral=False):
        """Tabla con encabezado azul y filas alternas. Con cabeza_lateral, la primera columna va en azul claro
        (fichas de dos columnas: «Campo | Valor»); cabeza=None omite la fila de encabezado."""
        borde = '<w:tcBorders>' + "".join(f'<w:{b} w:val="single" w:color="B9CFE3" w:sz="4"/>' for b in ("top", "left", "bottom", "right")) + '</w:tcBorders>'
        mar = '<w:tcMar><w:top w:type="dxa" w:w="80"/><w:left w:type="dxa" w:w="120"/><w:bottom w:type="dxa" w:w="80"/><w:right w:type="dxa" w:w="120"/></w:tcMar>'

        def celda(txt, ancho, fondo=None, bold=False, color=TEXTO):
            shd = f'<w:shd w:fill="{fondo}" w:color="auto" w:val="clear"/>' if fondo else ""
            parrafos = "".join(f'<w:p><w:pPr><w:spacing w:after="40" w:line="260"/></w:pPr>{r(t, bold=True, color=color, size=20) if bold else runs(t, color=color, size=20)}</w:p>'
                               for t in str(txt).split("\n"))
            return f'<w:tc><w:tcPr><w:tcW w:type="dxa" w:w="{ancho}"/>{borde}{shd}{mar}</w:tcPr>{parrafos}</w:tc>'

        xml = (f'<w:tbl {W}><w:tblPr><w:tblW w:type="dxa" w:w="{sum(anchos)}"/><w:tblBorders>'
               + "".join(f'<w:{b} w:val="single" w:color="auto" w:sz="4"/>' for b in ("top", "left", "bottom", "right", "insideH", "insideV"))
               + '</w:tblBorders></w:tblPr><w:tblGrid>' + "".join(f'<w:gridCol w:w="{a}"/>' for a in anchos) + '</w:tblGrid>')
        if cabeza:
            xml += '<w:tr><w:trPr><w:tblHeader/></w:trPr>' + "".join(celda(c, a, AZUL, True, "FFFFFF") for c, a in zip(cabeza, anchos)) + '</w:tr>'
        for i, fila in enumerate(filas):
            if cabeza_lateral:
                xml += '<w:tr><w:trPr><w:cantSplit/></w:trPr>' + "".join(
                    celda(c, a, "D6E6F2" if j == 0 else None, j == 0, AZUL if j == 0 else TEXTO) for j, (c, a) in enumerate(zip(fila, anchos))) + '</w:tr>'
            else:
                fondo = "EBF5FB" if i % 2 == 1 else None
                xml += '<w:tr>' + "".join(celda(c, a, fondo, primera_negrita and j == 0) for j, (c, a) in enumerate(zip(fila, anchos))) + '</w:tr>'
        xml += '</w:tbl>'
        self.add(xml)
        self.VACIO()

    def IMG(self, ruta, ancho_cm=16.5, pie=None):
        if not os.path.exists(ruta):
            self.P(f"(Falta la imagen {os.path.basename(ruta)}: genere los diagramas primero.)", color="C0392B")
            return
        self.d.add_picture(ruta, width=Cm(ancho_cm))
        p = self.d.paragraphs[-1]
        p.alignment = 1
        # mover la imagen antes de la sección final
        self.sect.addprevious(p._p)
        if pie:
            self.P(pie, jc="center", size=18, color="5D6D7E", italic=True)

    def PORTADA(self, titulo_doc, version_linea):
        self.add(f'<w:p {W}><w:pPr><w:spacing w:before="2400"/></w:pPr></w:p>')
        self.add(f'<w:p {W}><w:pPr><w:spacing w:after="120"/><w:jc w:val="center"/></w:pPr>{r(APP, True, AZUL, 52)}</w:p>')
        self.add(f'<w:p {W}><w:pPr><w:spacing w:after="600"/><w:jc w:val="center"/></w:pPr>{r(SUBTITULO, color=TEXTO, size=28)}</w:p>')
        self.add(f'<w:p {W}><w:pPr><w:spacing w:after="160"/><w:jc w:val="center"/></w:pPr>{r(titulo_doc, True, AZUL, 40)}</w:p>')
        self.add(f'<w:p {W}><w:pPr><w:spacing w:after="600"/><w:jc w:val="center"/></w:pPr>{r(version_linea, color=TEXTO, size=24)}</w:p>')
        for linea in [f"Elaborado por: {AUTOR}", f"Stakeholder: {STAKEHOLDER}", FECHA]:
            self.add(f'<w:p {W}><w:pPr><w:spacing w:after="80"/><w:jc w:val="center"/></w:pPr>{r(linea, size=24)}</w:p>')
        self.SALTO()

    def HISTORIAL(self, filas):
        self.H(1, "Historial de versiones")
        self.T(["Versión", "Fecha", "Cambios"], filas, [1100, 1700, 6560])
        self.SALTO()

    def guardar(self, ruta):
        self.d.save(ruta)
        print("Documento generado:", ruta)
