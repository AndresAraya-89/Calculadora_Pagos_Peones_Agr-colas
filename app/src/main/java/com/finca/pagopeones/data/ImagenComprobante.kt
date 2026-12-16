package com.finca.pagopeones.data

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import com.finca.pagopeones.core.Comprobante
import com.finca.pagopeones.core.Formato
import com.finca.pagopeones.core.LineaComprobante
import com.finca.pagopeones.core.Plantillas

/**
 * Comprobante como imagen (RP-09): 1080 px de ancho, fondo blanco y encabezado verde, letra grande para
 * leerlo en el celular del trabajador sin hacer zoom. Más de 14 días se reparten en varias imágenes.
 */
object ImagenComprobante {
    const val ANCHO = 1080
    const val POR_IMAGEN = 14
    private const val M = 56f
    private const val VERDE = 0xFF17633A.toInt()
    private const val OSCURO = 0xFF0E4A27.toInt()
    private const val SUAVE = 0xFFEEF6F0.toInt()
    private const val GRIS = 0xFF4A5F52.toInt()
    private const val BORDE = 0xFFC4E2CE.toInt()
    private const val NARANJA = 0xFF7A3A05.toInt()

    fun crear(comp: Comprobante, celular: String): List<Bitmap> {
        val grupos = if (comp.lineas.isEmpty()) listOf(emptyList()) else comp.lineas.chunked(POR_IMAGEN)
        return grupos.mapIndexed { i, ls ->
            val alto = dibujar(null, comp, ls, i + 1, grupos.size, celular)
            Bitmap.createBitmap(ANCHO, alto.toInt(), Bitmap.Config.ARGB_8888).also { bmp ->
                val c = Canvas(bmp)
                c.drawColor(Color.WHITE)
                dibujar(c, comp, ls, i + 1, grupos.size, celular)
            }
        }
    }

    private fun p(tam: Float, color: Int = Color.BLACK, negrita: Boolean = false, derecha: Boolean = false, centro: Boolean = false) =
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = tam
            this.color = color
            typeface = Typeface.create(Typeface.SANS_SERIF, if (negrita) Typeface.BOLD else Typeface.NORMAL)
            textAlign = when { derecha -> Paint.Align.RIGHT; centro -> Paint.Align.CENTER; else -> Paint.Align.LEFT }
        }

    /** Dibuja (o solo mide, si [c] es null) una imagen y devuelve su alto. */
    private fun dibujar(c: Canvas?, comp: Comprobante, lineas: List<LineaComprobante>, n: Int, de: Int, celular: String): Float {
        val ancho = ANCHO.toFloat()
        val util = ancho - 2 * M
        var y: Float
        // Encabezado verde
        c?.drawRect(0f, 0f, ancho, 210f, Paint().apply { color = VERDE })
        c?.let { LogoCanvas.dibujar(it, M, 42f, 126f, fondo = OSCURO) }
        c?.drawText(comp.sociedad, M + 150f, 100f, p(54f, Color.WHITE, negrita = true))
        c?.drawText(comp.titulo + if (de > 1) " · $n de $de" else "", M + 150f, 156f, p(38f, Color.WHITE))
        y = 270f
        // Trabajador, días y sello
        c?.drawText("Trabajador", M, y, p(32f, GRIS))
        y += 60f
        val nombre = p(54f, negrita = true)
        PdfPlanilla.renglones(comp.trabajador, nombre, util - 380f).forEach { r -> c?.drawText(r, M, y, nombre); y += 64f }
        y += 6f
        c?.drawText("Días", M, y, p(32f, GRIS))
        y += 50f
        c?.drawText(comp.diasTexto, M, y, p(40f))
        c?.let {
            val color = if (comp.pago?.vigente == true) VERDE else NARANJA
            val cx = ancho - M - 175f
            val cy = 360f
            it.save()
            it.rotate(-6f, cx, cy)
            it.drawRoundRect(RectF(cx - 175f, cy - 50f, cx + 175f, cy + 50f), 14f, 14f,
                Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color; style = Paint.Style.STROKE; strokeWidth = 6f })
            it.drawText(comp.sello, cx, cy + 15f, p(if (comp.sello.length > 12) 36f else 46f, color, negrita = true, centro = true))
            it.restore()
        }
        y += 40f
        // Una fila por día
        val linea = Paint().apply { color = BORDE; strokeWidth = 2f }
        lineas.forEachIndexed { i, l ->
            val y0 = y - 12f
            val desc = PdfPlanilla.renglones(l.descripcion, p(34f, GRIS), util)
            val alto = 60f + 48f + desc.size * 42f + 12f
            if (i % 2 == 1) c?.drawRect(0f, y0, ancho, y0 + alto, Paint().apply { color = SUAVE })
            c?.drawLine(M, y0, ancho - M, y0, linea)
            y += 46f
            c?.drawText(Plantillas.dia(l.fecha), M, y, p(40f, negrita = true))
            c?.drawText(Formato.colones(l.monto), ancho - M, y, p(44f, negrita = true, derecha = true))
            y += 48f
            c?.drawText("${l.tipo.nombre} · ${Formato.horas(l.horas)}", M, y, p(34f, OSCURO))
            desc.forEach { r -> y += 42f; c?.drawText(r, M, y, p(34f, GRIS)) }
            y += 26f
        }
        c?.drawLine(M, y - 12f, ancho - M, y - 12f, linea)
        y += 20f
        if (n < de) {
            c?.drawText("Continúa en la imagen ${n + 1} de $de", M, y + 30f, p(36f, GRIS))
            y += 70f
        } else {
            // Total destacado
            c?.drawRoundRect(RectF(M, y, ancho - M, y + 170f), 28f, 28f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = VERDE })
            c?.drawText("${comp.dias} ${if (comp.dias == 1) "día" else "días"} · ${Formato.horas(comp.horas)}", M + 36f, y + 62f, p(36f, Color.WHITE))
            c?.drawText(if (comp.pago == null) "Total a pagar" else "Total pagado", M + 36f, y + 128f, p(42f, Color.WHITE, negrita = true))
            c?.drawText(Formato.colones(comp.total), ancho - M - 36f, y + 128f, p(70f, Color.WHITE, negrita = true, derecha = true))
            y += 230f
            val texto = comp.firma ?: "Pendiente de pago · emitido el ${Formato.fechaHora(java.time.LocalDateTime.now())}"
            val firma = p(36f, if (comp.pago == null) NARANJA else Color.BLACK, negrita = true)
            PdfPlanilla.renglones(texto, firma, util).forEach { r -> c?.drawText(r, M, y, firma); y += 46f }
            comp.pago?.takeIf { !it.vigente }?.let { pg ->
                val an = p(34f, NARANJA, negrita = true)
                PdfPlanilla.renglones("Anulado el ${Formato.fechaHora(pg.anuladoEn!!)} por ${pg.anuladoPor}. Motivo: ${pg.motivo ?: "—"}", an, util)
                    .forEach { r -> c?.drawText(r, M, y, an); y += 44f }
            }
        }
        y += 20f
        c?.drawText("Planilla de Campo · $celular", M, y + 20f, p(28f, GRIS))
        return y + 60f
    }
}
