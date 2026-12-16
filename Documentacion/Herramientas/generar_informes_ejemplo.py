# Ejemplos de los 3 tipos de PDF de Planilla de Campo (ERS 1.13: RF-79, RF-81, RF-83; RP-11).
# En la app los dibuja Android (PdfDocument); este script solo muestra el diseño con datos de ejemplo.
import json, sys, datetime as dt
from reportlab.lib.pagesizes import letter
from reportlab.lib.units import cm
from reportlab.lib import colors
from reportlab.pdfbase import pdfmetrics
from reportlab.pdfbase.ttfonts import TTFont
from reportlab.platypus import BaseDocTemplate, Frame, PageTemplate, Paragraph, Table, TableStyle, Spacer, Flowable, KeepTogether, PageBreak
from reportlab.lib.styles import ParagraphStyle
from reportlab.pdfgen import canvas as cv

pdfmetrics.registerFont(TTFont("A", "C:/Windows/Fonts/arial.ttf"))
pdfmetrics.registerFont(TTFont("AB", "C:/Windows/Fonts/arialbd.ttf"))
VERDE, OSCURO, CLARO, SUAVE, GRIS, BORDE, NARANJA = map(colors.HexColor, ["#17633A", "#0E4A27", "#8FD19E", "#EEF6F0", "#4A5F52", "#C4E2CE", "#7A3A05"])
FONDO_GRUPO = colors.HexColor("#DDEFE3")
W = letter[0] - 4 * cm
SOCIEDAD = "Hermanos Araya"

def col(n): return "₡" + f"{round(n):,}".replace(",", " ")
def hrs(h): return (str(int(h)) if float(h).is_integer() else str(round(h, 1))) + " h"
def P(t, f="A", s=8.5, c=colors.black, a=0, l=None): return Paragraph(str(t), ParagraphStyle("x", fontName=f, fontSize=s, leading=l or s * 1.25, textColor=c, alignment=a))
def B(t, s=8.5, a=0, c=colors.black): return P(t, f="AB", s=s, a=a, c=c)
def fecha(f): return dt.date(int(f[6:]), int(f[3:5]), int(f[:2]))
def ddmm(d): return d.strftime("%d/%m/%Y")
DIAS = ["Lunes", "Martes", "Miércoles", "Jueves", "Viernes", "Sábado", "Domingo"]

class Logo(Flowable):
    def __init__(self, t): super().__init__(); self.t = t; self.width = self.height = t
    def draw(self):
        c, k = self.canv, self.t / 108
        c.saveState(); c.scale(k, k); c.translate(0, 108); c.scale(1, -1)
        c.setFillColor(VERDE); c.roundRect(0, 0, 108, 108, 26, stroke=0, fill=1)
        k2 = 24 * 0.5523; c.setFillColor(colors.white); p = c.beginPath(); p.moveTo(30, 62); p.curveTo(30, 62 - k2, 54 - k2, 38, 54, 38); p.curveTo(54 + k2, 38, 78, 62 - k2, 78, 62); p.close(); c.drawPath(p, stroke=0, fill=1)
        c.setStrokeColor(colors.white); c.setLineWidth(5); c.setLineCap(1)
        for x1, y1, x2, y2 in [(54, 32, 54, 23), (33, 41, 27, 35), (75, 41, 81, 35), (25, 54, 17, 52), (83, 54, 91, 52)]: c.line(x1, y1, x2, y2)
        c.setStrokeColor(CLARO); c.setLineWidth(6)
        for (x0, y0, cx, cy, x1, y1) in [(12, 72, 54, 63, 96, 72), (17, 84, 54, 75, 91, 84), (24, 96, 54, 87, 84, 96)]:
            p = c.beginPath(); p.moveTo(x0, y0); p.curveTo(x0 + 2 / 3 * (cx - x0), y0 + 2 / 3 * (cy - y0), x1 + 2 / 3 * (cx - x1), y1 + 2 / 3 * (cy - y1), x1, y1); c.drawPath(p, stroke=1, fill=0)
        c.restoreState()

class Sello(Flowable):
    def __init__(self, texto): super().__init__(); self.texto = texto; self.width, self.height = 5.2 * cm, 1.2 * cm
    def draw(self):
        c = self.canv; c.saveState(); c.translate(self.width / 2, self.height / 2); c.rotate(-6)
        c.setStrokeColor(VERDE); c.setFillColor(VERDE); c.setLineWidth(2); c.roundRect(-self.width / 2, -self.height / 2 + 4, self.width, self.height - 8, 5)
        c.setFont("AB", 13); c.drawCentredString(0, -5, self.texto); c.restoreState()

def tabla(cab, filas, anchos, der=(), extra=(), cab_s=8.5, zebra=True):
    data = [[P(h, f="AB", s=cab_s, c=colors.white, a=2 if i in der else 0) for i, h in enumerate(cab)]]
    for f in filas: data.append([v if isinstance(v, Flowable) else P(v, a=2 if i in der else 0) for i, v in enumerate(f)])
    t = Table(data, colWidths=[W * x for x in anchos], repeatRows=1)
    st = [("BACKGROUND", (0, 0), (-1, 0), VERDE), ("VALIGN", (0, 0), (-1, -1), "TOP"), ("TOPPADDING", (0, 0), (-1, -1), 3), ("BOTTOMPADDING", (0, 0), (-1, -1), 3),
          ("LEFTPADDING", (0, 0), (-1, -1), 4), ("RIGHTPADDING", (0, 0), (-1, -1), 4), ("LINEBELOW", (0, -1), (-1, -1), 0.6, VERDE)]
    if zebra: st += [("BACKGROUND", (0, r), (-1, r), SUAVE) for r in range(2, len(data), 2)]
    t.setStyle(TableStyle(st + list(extra))); return t
def total_fila(n): return [("LINEABOVE", (0, n), (-1, n), 1, VERDE), ("BACKGROUND", (0, n), (-1, n), colors.white)]
def titulo(t, sub=None):
    r = [Paragraph(t, ParagraphStyle("t", fontName="AB", fontSize=11, leading=14, textColor=OSCURO, keepWithNext=1))]
    if sub: r.append(Paragraph(sub, ParagraphStyle("s", fontName="A", fontSize=8, leading=10, textColor=GRIS, keepWithNext=1)))
    return r + [Spacer(1, 4)]
def cifras(lista, columnas):
    filas, i = [], 0
    while i < len(lista):
        filas.append([[P(n, s=7.5, c=GRIS), P(v, f="AB", s=12.5, c=c or OSCURO, l=16)] for n, v, c in lista[i:i + columnas]]); i += columnas
    t = Table(filas, colWidths=[W / columnas] * columnas)
    t.setStyle(TableStyle([("BOX", (0, 0), (-1, -1), 0.8, BORDE), ("INNERGRID", (0, 0), (-1, -1), 0.8, BORDE), ("BACKGROUND", (0, 1), (-1, -1), SUAVE), ("TOPPADDING", (0, 0), (-1, -1), 4), ("BOTTOMPADDING", (0, 0), (-1, -1), 6)]))
    return t

def documento(salida, titulo_doc, subtitulo, linea, pie, cuerpo):
    class Numerado(cv.Canvas):
        def __init__(self, *a, **k): super().__init__(*a, **k); self._p = []
        def showPage(self): self._p.append(dict(self.__dict__)); self._startPage()
        def save(self):
            for i, st in enumerate(self._p, 1):
                self.__dict__.update(st)
                self.setStrokeColor(BORDE); self.setLineWidth(0.6); self.line(2 * cm, 1.6 * cm, letter[0] - 2 * cm, 1.6 * cm)
                self.setFont("A", 7.5); self.setFillColor(GRIS); self.drawString(2 * cm, 1.15 * cm, pie)
                self.drawRightString(letter[0] - 2 * cm, 1.15 * cm, f"Página {i} de {len(self._p)}")
                if i > 1:
                    self.setFont("AB", 8); self.setFillColor(OSCURO); self.drawString(2 * cm, letter[1] - 1.3 * cm, f"{SOCIEDAD} · {titulo_doc}")
                    self.setFont("A", 8); self.setFillColor(GRIS); self.drawRightString(letter[0] - 2 * cm, letter[1] - 1.3 * cm, subtitulo)
                super().showPage()
            super().save()
    doc = BaseDocTemplate(salida, pagesize=letter, leftMargin=2 * cm, rightMargin=2 * cm, topMargin=1.8 * cm, bottomMargin=2.2 * cm, title=titulo_doc, author=SOCIEDAD, creator="Planilla de Campo 2.0")
    doc.addPageTemplates([PageTemplate("p", [Frame(doc.leftMargin, doc.bottomMargin, doc.width, doc.height, 0, 0, 0, 0)])])
    cab = Table([[Logo(1.6 * cm), [P(SOCIEDAD, f="AB", s=15, c=OSCURO, l=18), P(titulo_doc, f="AB", s=11.5, l=15), P(subtitulo, s=9.5, c=GRIS)]]], colWidths=[2 * cm, W - 2 * cm])
    cab.setStyle(TableStyle([("VALIGN", (0, 0), (-1, -1), "MIDDLE"), ("LEFTPADDING", (0, 0), (-1, -1), 0), ("LINEBELOW", (0, 0), (-1, 0), 1.5, VERDE), ("BOTTOMPADDING", (0, 0), (-1, -1), 8)]))
    doc.build([cab, Spacer(1, 6), P(linea, s=8.5, c=GRIS), Spacer(1, 8)] + cuerpo, canvasmaker=Numerado)

def semanas(desde, hasta):
    d0, d1 = dt.date.fromisoformat(desde), dt.date.fromisoformat(hasta); r = []; ini = d0
    while ini <= d1:
        fin = min(ini + dt.timedelta(days=6 - ini.weekday()), d1); r.append((ini, fin)); ini = fin + dt.timedelta(days=1)
    return r
def etiqueta(s): return f"{s[0].strftime('%d')}–{s[1].strftime('%d/%m')}"
def estado(j, comps):
    if j["comp"] is None: return P("Pendiente", s=8, c=NARANJA)
    c = comps[j["comp"]]; return P(f"Pagada · N.º {c['n']} · {c['pagado'][:5]}", s=8, c=VERDE)

def jerarquia(grupos, hijos, cab0, total):
    f, st = [], []
    for g in grupos:
        st.append(("BACKGROUND", (0, len(f) + 1), (-1, len(f) + 1), FONDO_GRUPO))
        f.append([B(g["nombre"]), B(hrs(g["horas"]), a=2), B(col(g["total"]), a=2), B(g["pct"], a=2)])
        for h in g[hijos]:
            st.append(("BACKGROUND", (0, len(f) + 1), (-1, len(f) + 1), colors.white)); f.append(["&nbsp;&nbsp;&nbsp;&nbsp;" + h["nombre"], hrs(h["horas"]), col(h["total"]), h["pct"]])
    f.append([B("Total"), B(hrs(sum(g["horas"] for g in grupos)), a=2), B(col(total), a=2), B("100 %", a=2)])
    return tabla([cab0, "Horas", "Costo", "% del total"], f, (.52, .14, .18, .16), {1, 2, 3}, st + total_fila(len(f)), zebra=False)

# ── 1. Informe general del periodo (varios trabajadores) ──
def informe_general(d, salida):
    m, js, comps = d["general"], d["jornadas"], {c["n"]: c for c in d["comprobantes"]}
    sems = semanas(d["desde"], d["hasta"]); en = lambda j, s: s[0] <= fecha(j["fecha"]) <= s[1]
    pend = [j for j in js if j["comp"] is None]; nt = len(m["porTrab"])
    E = titulo("Resumen") + [cifras([("Trabajadores", str(nt), None), ("Jornadas (días-peón)", str(m["jornadas"]), None), ("Días con trabajo", str(m["diasConTrabajo"]), None), ("Horas (extra)", f"{hrs(m['horas'])} ({hrs(m['horasExtra'])})", None),
                                   ("Total de mano de obra", col(m["total"]), None), ("Pagado", col(m["pagado"]), None), ("Pendiente de pago", col(m["pendiente"]), NARANJA), ("Promedio por jornada", col(m["total"] / max(1, m["jornadas"])), None)], 4), Spacer(1, 12)]
    f = []
    for s in sems:
        x = [j for j in js if en(j, s)]; p = [j for j in x if j["comp"] is None]
        f.append([f"{etiqueta(s)}", str(len({j['fecha'] for j in x})), str(len(x)), hrs(sum(j["horas"] for j in x)), col(sum(j["total"] for j in x)), col(sum(j["total"] for j in x) - sum(j["total"] for j in p)), col(sum(j["total"] for j in p))])
    f.append([B("Total"), B(m["diasConTrabajo"], a=2), B(m["jornadas"], a=2), B(hrs(m["horas"]), a=2), B(col(m["total"]), a=2), B(col(m["pagado"]), a=2), B(col(m["pendiente"]), a=2)])
    E += [KeepTogether(titulo("Gasto por semana", "Semanas de lunes a domingo (RN-26), recortadas al periodo.") + [tabla(["Semana", "Días", "Jornadas", "Horas", "Total", "Pagado", "Pendiente"], f, (.17, .09, .11, .12, .17, .17, .17), {1, 2, 3, 4, 5, 6}, total_fila(len(f)))]), Spacer(1, 12)]
    f = []
    for r in m["porTrab"]:
        x = [j for j in js if j["nombre"] == r["nombre"]]
        f.append([r["nombre"]] + [col(sum(j["total"] for j in x if en(j, s))) if any(en(j, s) for j in x) else "—" for s in sems] + [B(col(r["total"]), a=2), col(r["pendiente"])])
    f.append([B("Total")] + [B(col(sum(j["total"] for j in js if en(j, s))), a=2) for s in sems] + [B(col(m["total"]), a=2), B(col(m["pendiente"]), a=2)])
    a = (1 - .25 - .13 - .12) / len(sems)
    E += [KeepTogether(titulo("Gasto por trabajador y semana", "Lo que ganó cada trabajador en cada semana; «—» = no trabajó esa semana.") + [tabla(["Trabajador"] + [etiqueta(s) for s in sems] + ["Total", "Pendiente"], f, (.25,) + (a,) * len(sems) + (.13, .12), set(range(1, len(sems) + 3)), total_fila(len(f)), cab_s=8)]), Spacer(1, 12)]
    f = []
    for r in m["porTrab"]:
        x = [j for j in js if j["nombre"] == r["nombre"]]
        f.append([r["nombre"], r["dias"], sum(1 for j in x if j["tipo"] == "dura"), hrs(r["horas"]), hrs(r["extra"]), col(r["total"] / r["dias"]), col(r["total"]), col(r["pagado"]), col(r["pendiente"])])
    f.append([B("Total"), B(m["jornadas"], a=2), B(sum(1 for j in js if j["tipo"] == "dura"), a=2), B(hrs(m["horas"]), a=2), B(hrs(m["horasExtra"]), a=2), B(col(m["total"] / m["jornadas"]), a=2), B(col(m["total"]), a=2), B(col(m["pagado"]), a=2), B(col(m["pendiente"]), a=2)])
    E += [KeepTogether(titulo("Por trabajador") + [tabla(["Trabajador", "Días", "Duras", "Horas", "Extra", "Prom./día", "Total", "Pagado", "Pendiente"], f, (.22, .065, .075, .09, .075, .11, .125, .125, .115), set(range(1, 9)), total_fila(len(f)), cab_s=8)]), Spacer(1, 12)]
    E += titulo("Costo por cultivo y lote", "El total de cada jornada se reparte entre sus labores según las horas (RN-11).") + [jerarquia(m["porCult"], "lotes", "Cultivo / lote", m["total"]), Spacer(1, 12)]
    E += titulo("Costo por grupo de actividades") + [jerarquia(m["porGrupo"], "acts", "Grupo / actividad", m["total"]), Spacer(1, 12)]
    cs = sorted(d["comprobantes"], key=lambda c: c["n"])
    f = [[f"N.º {c['n']}", c["nombre"], f"{c['desde'][:5]} al {c['hasta']}", col(c["total"]), f"{c['pagado'][:5]} {c['hora']}", f"{c['porNombre']} ({c['porUsuario']})"] for c in cs]
    f.append(["", B(f"{len(cs)} pagos"), "", B(col(sum(c["total"] for c in cs)), a=2), "", ""])
    E += titulo("Pagos ejecutados en el periodo", "Cada pago queda guardado y no se puede borrar (RN-40).") + [tabla(["Pago", "Trabajador", "Días pagados", "Total", "Pagado el", "Firmado por"], f, (.07, .24, .17, .11, .15, .26), {3}, total_fila(len(f)))]
    # Anexo: detalle por trabajador
    E += [PageBreak()] + titulo("Anexo: detalle de jornadas por trabajador", "Una fila por día trabajado; se puede quitar con el interruptor «Incluir el detalle de cada jornada».")
    for r in m["porTrab"]:
        x = [j for j in js if j["nombre"] == r["nombre"]]
        f = [[f"{j['dia'][:3]} {j['fecha'][:5]}", f"{'Dura' if j['tipo'] == 'dura' else 'Normal'} · {hrs(j['horas'])}", P(j["desc"], s=8, l=10), col(j["total"]), estado(j, comps)] for j in x]
        f.append(["", B(f"{len(x)} días"), "", B(col(r["total"]), a=2), P(f"Pendiente {col(r['pendiente'])}", s=8, c=NARANJA if r["pendiente"] else VERDE)])
        E += [P(r["nombre"], f="AB", s=9.5, c=OSCURO, l=13), Spacer(1, 2), tabla(["Fecha", "Jornada", "Lo que se hizo", "Total", "Estado"], f, (.1, .13, .45, .11, .21), {3}, total_fila(len(f)), cab_s=8), Spacer(1, 10)]
    documento(salida, "Informe general de planilla", d["periodo"], "Trabajadores: <b>todos</b> · Jornadas: <b>todas</b> (pendientes y pagadas) · Tarifa N.º 1 · Cifras con los totales redondeados de cada jornada (RN-27, RN-39).",
              "Generado por Andrés Araya Agüero (andres) · 31/12/2026 6:10 p. m. · Planilla de Campo 2.0 · Celular de Andrés", E)

# ── 2. Informe de un trabajador (estado de cuenta) ──
def informe_trabajador(d, nombre, salida):
    m = d["juan"]; comps = {c["n"]: c for c in d["comprobantes"]}
    js = [j for j in d["jornadas"] if j["nombre"] == nombre]; mis = sorted([c for c in d["comprobantes"] if c["nombre"] == nombre], key=lambda c: c["n"])
    E = titulo("Resumen") + [cifras([("Días trabajados", str(m["jornadas"]), None), ("Horas (extra)", f"{hrs(m['horas'])} ({hrs(m['horasExtra'])})", None), ("Jornadas duras", str(sum(1 for j in js if j["tipo"] == "dura")), None),
                                   ("Ganado en el periodo", col(m["total"]), None), ("Pagado", col(m["pagado"]), None), ("Se le debe", col(m["pendiente"]), NARANJA)], 3), Spacer(1, 12)]
    E += titulo("Semana por semana", "Cada día trabajado con su monto y cómo se pagó. Sirve para responder un reclamo (RF-83).")
    for s in semanas(d["desde"], d["hasta"]):
        x = [j for j in js if s[0] <= fecha(j["fecha"]) <= s[1]]
        if not x: continue
        f = []
        for j in x:
            c = comps.get(j["comp"])
            est = P(f"<b>Pagada · N.º {c['n']}</b><br/>{c['pagado'][:5]} {c['hora']} · {" ".join(c['porNombre'].split()[:2])}", s=7.5, c=VERDE, l=9.5) if c else P("<b>Pendiente</b>", s=8, c=NARANJA)
            f.append([f"{j['dia'][:3]} {j['fecha'][:5]}", f"{'Dura' if j['tipo'] == 'dura' else 'Normal'} · {hrs(j['horas'])}", P(j["desc"], s=8, l=10), col(j["total"]), est])
        t, p = sum(j["total"] for j in x), sum(j["total"] for j in x if j["comp"] is None)
        f.append(["", B(f"{len(x)} días"), B(f"Pagado {col(t - p)} · pendiente {col(p)}"), B(col(t), a=2), ""])
        E += [KeepTogether([P(f"Semana del {ddmm(s[0])[:5]} al {ddmm(s[1])}", f="AB", s=9.5, c=OSCURO, l=13), Spacer(1, 2), tabla(["Día", "Jornada", "Lo que se hizo", "Monto", "Estado"], f, (.1, .13, .41, .1, .26), {3}, total_fila(len(f)), cab_s=8)]), Spacer(1, 8)]
    f = [[f"N.º {c['n']}", f"{c['desde'][:5]} al {c['hasta']}", str(len(c["ids"])), col(c["total"]), f"{c['pagado']} {c['hora']}", f"{c['porNombre']} ({c['porUsuario']})"] for c in mis]
    f.append(["", B("Total pagado"), "", B(col(sum(c["total"] for c in mis)), a=2), "", ""])
    E += [KeepTogether(titulo("Pagos recibidos") + [tabla(["Pago", "Días pagados", "Días", "Total", "Pagado el", "Firmado por"], f, (.09, .2, .07, .13, .21, .3), {2, 3}, total_fila(len(f)))]), Spacer(1, 12)]
    E += [KeepTogether(titulo("Dónde trabajó") + [jerarquia(m["porCult"], "lotes", "Cultivo / lote", m["total"])])]
    documento(salida, "Estado de cuenta · " + nombre, d["periodo"], f"Trabajador: <b>{nombre}</b> · Jornadas: <b>todas</b> · Los pagos no se borran; si uno se anula, aparece con el sello «Anulado» (RN-40).",
              "Generado por Andrés Araya Agüero (andres) · 31/12/2026 6:12 p. m. · Planilla de Campo 2.0 · Celular de Andrés", E)

# ── 3. Comprobante de pago (para el trabajador) ──
def comprobante(d, n, salida):
    c = next(x for x in d["comprobantes"] if x["n"] == n); js = [j for j in d["jornadas"] if j["id"] in c["ids"]]
    E = [Table([[[P("Trabajador", s=8, c=GRIS), B(c["nombre"], s=13), Spacer(1, 4), P("Días pagados", s=8, c=GRIS), P(f"Del {c['desde']} al {c['hasta']}", s=10)], Sello(f"PAGADO · {c['pagado']}")]],
                 colWidths=[W - 5.6 * cm, 5.6 * cm], style=[("VALIGN", (0, 0), (-1, -1), "MIDDLE"), ("LEFTPADDING", (0, 0), (-1, -1), 0)]), Spacer(1, 10)]
    f = [[f"{j['dia']} {j['fecha']}", f"{'Dura' if j['tipo'] == 'dura' else 'Normal'} · {hrs(j['horas'])}", P(j["desc"], s=8.5, l=10.5), col(j["total"])] for j in js]
    f.append(["", B(f"{len(js)} días · {hrs(sum(j['horas'] for j in js))}"), B("Total pagado", a=2), B(col(c["total"]), s=11, a=2)])
    E += [tabla(["Fecha", "Jornada", "Lo que se hizo", "Monto"], f, (.21, .15, .49, .15), {3}, total_fila(len(f))), Spacer(1, 16)]
    E += [P(f"<b>Pagado por:</b> {c['porNombre']} ({c['porUsuario']}) · {c['pagado']} {c['hora']}", s=10), Spacer(1, 3),
          P("Firmado con la contraseña de su cuenta en Planilla de Campo. Cada jornada se calculó y redondeó por separado; el total es la suma (RN-27). "
            "Este pago queda registrado y no se puede borrar (RN-40).", s=8, c=GRIS)]
    documento(salida, f"Comprobante de pago N.º {n}", f"Días del {c['desde']} al {c['hasta']}", f"Pago N.º {n} · {SOCIEDAD} · el trabajador recibe este comprobante por WhatsApp (imagen o PDF).",
              f"{SOCIEDAD} · Planilla de Campo 2.0 · Celular de {c['porNombre'].split()[0]}", E)

if __name__ == "__main__":
    d = json.load(open(sys.argv[1], encoding="utf-8")); out = sys.argv[2]
    informe_general(d, out + "/1 Informe general - diciembre 2026 (ejemplo).pdf")
    informe_trabajador(d, "Juan Pérez Mora", out + "/2 Estado de cuenta - Juan Pérez - diciembre 2026 (ejemplo).pdf")
    n = next(c["n"] for c in d["comprobantes"] if c["nombre"] == "Juan Pérez Mora" and c["pagado"] == "12/12/2026")
    comprobante(d, n, out + f"/3 Comprobante de pago N.º {n} - Juan Pérez (ejemplo).pdf")
    print("listo", n)
