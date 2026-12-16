package com.finca.pagopeones.data

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import androidx.core.content.FileProvider
import java.io.File

/**
 * Archivos para compartir (PDF e imágenes) en la carpeta temporal «compartir» de la caché, entregados con
 * FileProvider: sin permisos de almacenamiento (RT-06, RT-10). No se guardan: se borran al abrir la app
 * y al armar otros nuevos.
 */
object Archivos {
    private const val CARPETA = "compartir"

    fun limpiar(contexto: Context) { File(contexto.cacheDir, CARPETA).deleteRecursively() }

    fun carpeta(contexto: Context): File = File(contexto.cacheDir, CARPETA).apply { mkdirs() }

    /** Nombre de archivo sin caracteres que Android o WhatsApp no aceptan. */
    fun nombreSeguro(nombre: String): String = nombre.replace(Regex("""[\\/:*?"<>|]"""), "-")

    private fun uri(contexto: Context, archivo: File): Uri = FileProvider.getUriForFile(contexto, "${contexto.packageName}.archivos", archivo)

    fun compartirPdf(contexto: Context, archivo: File) {
        val u = uri(contexto, archivo)
        val envio = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, u)
            clipData = ClipData.newRawUri(archivo.name, u)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        contexto.startActivity(Intent.createChooser(envio, "Compartir PDF").addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION))
    }

    /** Una imagen con ACTION_SEND; varias («1 de 2», «2 de 2») con ACTION_SEND_MULTIPLE (RP-09). */
    fun compartirImagenes(contexto: Context, archivos: List<File>) {
        val uris = archivos.map { uri(contexto, it) }
        val envio = if (uris.size == 1) Intent(Intent.ACTION_SEND).apply { putExtra(Intent.EXTRA_STREAM, uris[0]) }
        else Intent(Intent.ACTION_SEND_MULTIPLE).apply { putParcelableArrayListExtra(Intent.EXTRA_STREAM, ArrayList(uris)) }
        envio.type = "image/png"
        envio.clipData = ClipData.newRawUri(archivos[0].name, uris[0]).apply { uris.drop(1).forEach { addItem(ClipData.Item(it)) } }
        envio.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        contexto.startActivity(Intent.createChooser(envio, "Compartir imagen").addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION))
    }

    fun compartirTexto(contexto: Context, texto: String) {
        val envio = Intent(Intent.ACTION_SEND).apply { type = "text/plain"; putExtra(Intent.EXTRA_TEXT, texto) }
        contexto.startActivity(Intent.createChooser(envio, "Compartir"))
    }

    /** Abre WhatsApp con el número del trabajador (prefijo 506) y el texto listo para enviar (RF-43). */
    fun enviarPorWhatsApp(contexto: Context, telefono: String, texto: String) {
        val u = Uri.parse("https://wa.me/506$telefono?text=" + Uri.encode(texto))
        try {
            contexto.startActivity(Intent(Intent.ACTION_VIEW, u).setPackage("com.whatsapp"))
        } catch (_: ActivityNotFoundException) {
            contexto.startActivity(Intent(Intent.ACTION_VIEW, u))
        }
    }

    fun guardarPng(contexto: Context, imagen: Bitmap, nombre: String): File {
        val f = File(carpeta(contexto), nombreSeguro(nombre))
        f.outputStream().use { imagen.compress(Bitmap.CompressFormat.PNG, 100, it) }
        return f
    }

    /** Páginas del PDF como imágenes, para la vista previa (PdfRenderer, RF-80). */
    fun paginasPdf(archivo: File, ancho: Int = 1080): List<Bitmap> =
        ParcelFileDescriptor.open(archivo, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
            PdfRenderer(pfd).use { r ->
                (0 until r.pageCount).map { i ->
                    r.openPage(i).use { p ->
                        val alto = ancho * p.height / p.width
                        Bitmap.createBitmap(ancho, alto, Bitmap.Config.ARGB_8888).also { bmp ->
                            bmp.eraseColor(Color.WHITE)
                            p.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        }
                    }
                }
            }
        }
}

/** El logo del sol sobre los lomillos dibujado en un Canvas de Android (PDF e imagen). */
object LogoCanvas {
    private const val VERDE = 0xFF17633A.toInt()
    private const val VERDE_LOGO = 0xFF8FD19E.toInt()

    fun dibujar(c: Canvas, x: Float, y: Float, lado: Float, fondo: Int = VERDE) {
        val e = lado / 108f
        c.save()
        c.translate(x, y)
        c.scale(e, e)
        c.drawRoundRect(RectF(0f, 0f, 108f, 108f), 24f, 24f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = fondo })
        c.translate(54f, 54f); c.scale(0.66f, 0.66f); c.translate(-54f, -60.5f)
        val blanco = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
        c.drawPath(Path().apply { moveTo(30f, 62f); arcTo(RectF(30f, 38f, 78f, 86f), 180f, 180f); close() }, blanco)
        val rayo = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE; strokeWidth = 5f; strokeCap = Paint.Cap.ROUND; style = Paint.Style.STROKE }
        listOf(floatArrayOf(54f, 32f, 54f, 23f), floatArrayOf(33f, 41f, 27f, 35f), floatArrayOf(75f, 41f, 81f, 35f), floatArrayOf(25f, 54f, 17f, 52f), floatArrayOf(83f, 54f, 91f, 52f))
            .forEach { (a, b, cc, d) -> c.drawLine(a, b, cc, d, rayo) }
        val lomo = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = VERDE_LOGO; strokeWidth = 6f; strokeCap = Paint.Cap.ROUND; style = Paint.Style.STROKE }
        listOf(floatArrayOf(12f, 72f, 96f), floatArrayOf(17f, 84f, 91f), floatArrayOf(24f, 96f, 84f)).forEach { (x1, yy, x2) ->
            c.drawPath(Path().apply { moveTo(x1, yy); quadTo(54f, yy - 9f, x2, yy) }, lomo)
        }
        c.restore()
    }
}
