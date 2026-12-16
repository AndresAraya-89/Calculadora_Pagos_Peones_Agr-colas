package com.finca.pagopeones.data

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import com.finca.pagopeones.core.Bloque
import com.finca.pagopeones.core.DocumentoPdf
import com.finca.pagopeones.core.EstiloFila
import com.finca.pagopeones.core.Tono
import java.io.File

/**
 * Dibuja un [DocumentoPdf] (las plantillas de core) con PdfDocument de Android, sin bibliotecas (RT-10),
 * con el diseño de RP-11: carta vertical, márgenes de 2 cm, encabezado con logo, tablas con encabezado
 * verde y filas alternas, montos a la derecha, pie con «Página X de Y». Las tablas largas pasan a la
 * página siguiente repitiendo su encabezado (RF-84).
 */
object PdfPlanilla {
    private const val ANCHO = 612f
    private const val ALTO = 792f
    private const val MARGEN = 56.7f          // 2 cm
    private const val UTIL = ANCHO - 2 * MARGEN
    private const val ARRIBA_SIGUIENTES = 62f
    private const val ABAJO = ALTO - 64f

    private const val VERDE = 0xFF17633A.toInt()
    private const val OSCURO = 0xFF0E4A27.toInt()
    private const val SUAVE = 0xFFEEF6F0.toInt()
    private const val GRIS = 0xFF4A5F52.toInt()
    private const val BORDE = 0xFFC4E2CE.toInt()
    private const val NARANJA = 0xFF7A3A05.toInt()
    private const val FONDO_GRUPO = 0xFFDDEFE3.toInt()
    private const val NEGRO = 0xFF000000.toInt()
    private const val BLANCO = 0xFFFFFFFF.toInt()

    fun crear(contexto: Context, doc: DocumentoPdf): File {
        val archivo = File(Archivos.carpeta(contexto), Archivos.nombreSeguro(doc.nombreArchivo))
        val paginas = Maqueta(doc).armar()
        val pdf = PdfDocument()
        try {
            paginas.forEachIndexed { i, ops ->
                val p = pdf.startPage(PdfDocument.PageInfo.Builder(ANCHO.toInt(), ALTO.toInt(), i + 1).create())
                marco(p.canvas, doc, i + 1, paginas.size)
                ops.forEach { it(p.canvas) }
                pdf.finishPage(p)
            }
            archivo.outputStream().use { pdf.writeTo(it) }
        } finally {
            pdf.close()
        }
        return archivo
    }

    private fun pincel(tam: Float, color: Int = NEGRO, negrita: Boolean = false, derecha: Boolean = false, centro: Boolean = false) = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = tam
        this.color = color
        typeface = Typeface.create(Typeface.SANS_SERIF, if (negrita) Typeface.BOLD else Typeface.NORMAL)
        textAlign = when { derecha -> Paint.Align.RIGHT; centro -> Paint.Align.CENTER; else -> Paint.Align.LEFT }
    }

    private fun relleno(color: Int) = Paint().apply { this.color = color; style = Paint.Style.FILL }
    private fun trazo(color: Int, ancho: Float) = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color; style = Paint.Style.STROKE; strokeWidth = ancho }

    private fun tono(t: Tono) = when (t) { Tono.NORMAL -> NEGRO; Tono.GRIS -> GRIS; Tono.VERDE -> VERDE; Tono.NARANJA -> NARANJA }

    /** Parte un texto en renglones que caben en [ancho] (respeta los saltos de línea). */
    fun renglones(texto: String, p: Paint, ancho: Float): List<String> = texto.split("\n").flatMap { parrafo ->
        val r = mutableListOf<String>()
        var actual = ""
        parrafo.split(" ").forEach { palabra ->
            val prueba = if (actual.isEmpty()) palabra else "$actual $palabra"
            if (p.measureText(prueba) <= ancho || actual.isEmpty()) actual = prueba else { r += actual; actual = palabra }
        }
        r += actual
        r
    }

    /** Encabezado corto en las páginas 2 en adelante y pie en todas. */
    private fun marco(c: Canvas, doc: DocumentoPdf, n: Int, total: Int) {
        if (n > 1) {
            c.drawText("${doc.sociedad} · ${doc.titulo}", MARGEN, 37f, pincel(8f, OSCURO, negrita = true))
            c.drawText(doc.subtitulo, ANCHO - MARGEN, 37f, pincel(8f, GRIS, derecha = true))
        }
        c.drawLine(MARGEN, ALTO - 45f, ANCHO - MARGEN, ALTO - 45f, trazo(BORDE, 0.6f))
        val pie = pincel(7.5f, GRIS)
        val numero = "Página $n de $total"
        val espacio = UTIL - pie.measureText(numero) - 12f
        var texto = doc.pie
        while (pie.measureText(texto) > espacio && texto.length > 10) texto = texto.dropLast(2)
        c.drawText(if (texto == doc.pie) texto else "$texto…", MARGEN, ALTO - 33f, pie)
        c.drawText(numero, ANCHO - MARGEN, ALTO - 33f, pincel(7.5f, GRIS, derecha = true))
    }

    /** Acomoda los bloques en páginas antes de dibujar, para saber el total de páginas. */
    private class Maqueta(private val doc: DocumentoPdf) {
        private val paginas = mutableListOf<MutableList<(Canvas) -> Unit>>(mutableListOf())
        private var y = 0f

        private fun op(f: (Canvas) -> Unit) { paginas.last().add(f) }
        private fun nuevaPagina() { paginas.add(mutableListOf()); y = ARRIBA_SIGUIENTES }
        private fun asegurar(alto: Float) { if (y + alto > ABAJO) nuevaPagina() }

        fun armar(): List<List<(Canvas) -> Unit>> {
            encabezado()
            doc.bloques.forEachIndexed { i, b ->
                val siguiente = doc.bloques.getOrNull(i + 1)
                when (b) {
                    is Bloque.Titulo -> titulo(b, siguiente)
                    is Bloque.Subtitulo -> subtitulo(b.texto)
                    is Bloque.Cifras -> cifras(b)
                    is Bloque.Tabla -> tabla(b)
                    is Bloque.Parrafo -> parrafo(b)
                    is Bloque.Destinatario -> destinatario(b)
                    Bloque.SaltoPagina -> if (paginas.last().isNotEmpty()) nuevaPagina()
                }
            }
            return paginas
        }

        private fun encabezado() {
            y = MARGEN - 8f
            val y0 = y
            op { LogoCanvas.dibujar(it, MARGEN, y0, 45f) }
            op { it.drawText(doc.sociedad, MARGEN + 57f, y0 + 14f, pincel(15f, OSCURO, negrita = true)) }
            op { it.drawText(doc.titulo, MARGEN + 57f, y0 + 30f, pincel(11.5f, NEGRO, negrita = true)) }
            op { it.drawText(doc.subtitulo, MARGEN + 57f, y0 + 44f, pincel(9.5f, GRIS)) }
            y += 53f
            val yl = y
            op { it.drawLine(MARGEN, yl, ANCHO - MARGEN, yl, trazo(VERDE, 1.5f)) }
            y += 14f
            val p = pincel(8.5f, GRIS)
            renglones(doc.linea, p, UTIL).forEach { r -> val yy = y; op { it.drawText(r, MARGEN, yy, p) }; y += 11f }
            y += 8f
        }

        private fun titulo(t: Bloque.Titulo, siguiente: Bloque?) {
            // Se mantiene con lo que sigue: título + encabezado de tabla + un par de filas
            val despues = when (siguiente) { is Bloque.Tabla -> 60f; is Bloque.Cifras -> 80f; is Bloque.Subtitulo -> 70f; else -> 20f }
            asegurar(18f + (if (t.sub != null) 11f else 0f) + despues)
            y += 6f
            val y1 = y + 11f
            op { it.drawText(t.texto, MARGEN, y1, pincel(11f, OSCURO, negrita = true)) }
            y += 15f
            t.sub?.let { s -> val y2 = y + 8f; op { it.drawText(s, MARGEN, y2, pincel(8f, GRIS)) }; y += 11f }
            y += 5f
        }

        private fun subtitulo(texto: String) {
            asegurar(60f)
            y += 4f
            val y1 = y + 10f
            op { it.drawText(texto, MARGEN, y1, pincel(9.5f, OSCURO, negrita = true)) }
            y += 16f
        }

        private fun cifras(b: Bloque.Cifras) {
            val ancho = UTIL / b.columnas
            b.cifras.chunked(b.columnas).forEach { filaCifras ->
                asegurar(36f)
                val y0 = y
                filaCifras.forEachIndexed { i, cf ->
                    val x = MARGEN + i * ancho
                    op {
                        it.drawRect(x, y0, x + ancho, y0 + 34f, relleno(SUAVE))
                        it.drawRect(x, y0, x + ancho, y0 + 34f, trazo(BORDE, 0.8f))
                        it.drawText(cf.nombre, x + 5f, y0 + 11f, pincel(7.5f, GRIS))
                        it.drawText(cf.valor, x + 5f, y0 + 27f, pincel(12.5f, if (cf.alerta) NARANJA else OSCURO, negrita = true))
                    }
                }
                y += 34f
            }
            y += 12f
        }

        private fun tabla(t: Bloque.Tabla) {
            val anchos = t.columnas.map { it.ancho * UTIL }
            val xs = anchos.runningFold(MARGEN) { a, w -> a + w }
            val pad = 4f
            val tamCab = if (t.columnas.size > 6) 8f else 8.5f
            val tamFila = 8.5f
            val altoRenglon = tamFila * 1.25f

            fun cabecera() {
                val p = pincel(tamCab, BLANCO, negrita = true)
                val lineas = t.columnas.mapIndexed { i, col -> renglones(col.titulo, p, anchos[i] - 2 * pad) }
                val alto = lineas.maxOf { it.size } * tamCab * 1.25f + 2 * 3f
                val y0 = y
                op { it.drawRect(MARGEN, y0, MARGEN + UTIL, y0 + alto, relleno(VERDE)) }
                t.columnas.forEachIndexed { i, col ->
                    lineas[i].forEachIndexed { k, r ->
                        val x = if (col.derecha) xs[i] + anchos[i] - pad else xs[i] + pad
                        val yy = y0 + 3f + tamCab + k * tamCab * 1.25f - 1f
                        op { it.drawText(r, x, yy, pincel(tamCab, BLANCO, negrita = true, derecha = col.derecha)) }
                    }
                }
                y += alto
            }

            asegurar(60f)
            cabecera()
            t.filas.forEachIndexed { n, f ->
                val pinceles = f.celdas.map { pincel(tamFila, tono(it.tono), negrita = it.negrita) }
                val lineas = f.celdas.mapIndexed { i, cel -> renglones(cel.texto, pinceles[i], anchos.getOrElse(i) { 40f } - 2 * pad) }
                val alto = lineas.maxOf { it.size } * altoRenglon + 2 * 3f
                if (y + alto > ABAJO) { nuevaPagina(); cabecera() }
                val y0 = y
                val fondo = when {
                    f.estilo == EstiloFila.GRUPO -> FONDO_GRUPO
                    f.estilo == EstiloFila.TOTAL || f.estilo == EstiloFila.HIJO -> BLANCO
                    t.zebra && n % 2 == 1 -> SUAVE
                    else -> BLANCO
                }
                if (fondo != BLANCO) op { it.drawRect(MARGEN, y0, MARGEN + UTIL, y0 + alto, relleno(fondo)) }
                if (f.estilo == EstiloFila.TOTAL) op { it.drawLine(MARGEN, y0, MARGEN + UTIL, y0, trazo(VERDE, 1f)) }
                f.celdas.forEachIndexed { i, cel ->
                    val col = t.columnas.getOrNull(i) ?: return@forEachIndexed
                    lineas[i].forEachIndexed { k, r ->
                        val x = if (col.derecha) xs[i] + anchos[i] - pad else xs[i] + pad
                        val yy = y0 + 3f + tamFila + k * altoRenglon - 1f
                        val p = pincel(tamFila, tono(cel.tono), negrita = cel.negrita, derecha = col.derecha)
                        op { it.drawText(r, x, yy, p) }
                    }
                }
                y += alto
            }
            val yf = y
            op { it.drawLine(MARGEN, yf, MARGEN + UTIL, yf, trazo(VERDE, 0.6f)) }
            y += 14f
        }

        private fun parrafo(b: Bloque.Parrafo) {
            val tam = if (b.pequeno) 8f else 10f
            val p = pincel(tam, if (b.pequeno) GRIS else NEGRO, negrita = b.negrita)
            y += 2f
            renglones(b.texto, p, UTIL).forEach { r ->
                asegurar(tam * 1.3f)
                val yy = y + tam
                op { it.drawText(r, MARGEN, yy, p) }
                y += tam * 1.3f
            }
            y += 4f
        }

        private fun destinatario(d: Bloque.Destinatario) {
            asegurar(70f)
            val y0 = y
            op {
                it.drawText("Trabajador", MARGEN, y0 + 9f, pincel(8f, GRIS))
                it.drawText(d.trabajador, MARGEN, y0 + 25f, pincel(13f, NEGRO, negrita = true))
                it.drawText("Días", MARGEN, y0 + 41f, pincel(8f, GRIS))
                it.drawText(d.dias, MARGEN, y0 + 55f, pincel(10f))
                // Sello inclinado
                val color = tono(d.selloTono)
                val w = 150f
                val h = 30f
                val cx = ANCHO - MARGEN - w / 2
                val cy = y0 + 30f
                it.save()
                it.rotate(-6f, cx, cy)
                it.drawRoundRect(RectF(cx - w / 2, cy - h / 2, cx + w / 2, cy + h / 2), 5f, 5f, trazo(color, 2f))
                it.drawText(d.sello, cx, cy + 4.5f, pincel(if (d.sello.length > 16) 11f else 13f, color, negrita = true, centro = true))
                it.restore()
            }
            y += 72f
        }
    }
}
