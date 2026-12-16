package com.finca.pagopeones.core

import java.math.BigDecimal
import java.text.Normalizer
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

/**
 * Formatos del proyecto: montos «₡12 000» (miles con espacio, sin decimales en colones),
 * horas con punto decimal («9.5 h») y fechas en pantalla dd/mm/aaaa.
 */
object Formato {
    private val FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy")

    /** "12 000" */
    fun miles(valor: Long): String {
        val signo = if (valor < 0) "−" else ""
        return signo + Math.abs(valor).toString().reversed().chunked(3).joinToString(" ").reversed()
    }

    /** "₡12 000" */
    fun colones(valor: Long): String = "₡" + miles(valor)

    /** Subtotal exacto: "₡12 200" o "₡12 200.50" si tiene céntimos (RN-21). */
    fun colones(valor: BigDecimal): String {
        val v = valor.limpio()
        val entero = v.setScale(0, java.math.RoundingMode.DOWN).longValueExact()
        if (v.scale() <= 0) return colones(entero)
        val fraccion = v.setScale(2, java.math.RoundingMode.HALF_UP).abs().toPlainString().substringAfter('.')
        return colones(entero) + "." + fraccion
    }

    /** "8", "9.5" */
    fun numeroHoras(h: BigDecimal): String = h.limpio().toPlainString()

    /** "8 h", "9.5 h" */
    fun horas(h: BigDecimal): String = numeroHoras(h) + " h"

    /** "07/12/2026" */
    fun fecha(f: LocalDate): String = f.format(FECHA)

    /** "lunes 07/12/2026" */
    fun fechaConDia(f: LocalDate): String = "${nombreDia(f.dayOfWeek)} ${fecha(f)}"

    /** "15/12/2026 4:06 p. m." */
    fun fechaHora(f: LocalDateTime): String {
        val h = f.hour % 12
        val sufijo = if (f.hour < 12) "a. m." else "p. m."
        return "${fecha(f.toLocalDate())} ${if (h == 0) 12 else h}:${"%02d".format(f.minute)} $sufijo"
    }

    fun nombreDia(d: DayOfWeek): String = when (d) {
        DayOfWeek.MONDAY -> "lunes"
        DayOfWeek.TUESDAY -> "martes"
        DayOfWeek.WEDNESDAY -> "miércoles"
        DayOfWeek.THURSDAY -> "jueves"
        DayOfWeek.FRIDAY -> "viernes"
        DayOfWeek.SATURDAY -> "sábado"
        DayOfWeek.SUNDAY -> "domingo"
    }

    /** Lee horas escritas por el usuario («9.5» o «9,5»). null si no es un número. */
    fun leerHoras(texto: String): BigDecimal? =
        texto.trim().replace(',', '.').takeIf { Regex("""^\d{1,2}(\.\d{1,2})?$""").matches(it) }?.let { BigDecimal(it).limpio() }

    /** Lee un monto entero en colones («1200», «1 200», «₡1 200»). null si no es válido. */
    fun leerColones(texto: String): Long? =
        texto.replace("₡", "").replace(" ", "").replace(" ", "").trim().takeIf { Regex("""^\d{1,9}$""").matches(it) }?.toLong()

    /** Sin tildes y en minúscula, para comparar nombres (RN-28). */
    fun sinTildes(texto: String): String =
        Normalizer.normalize(texto, Normalizer.Form.NFD).replace(Regex("\\p{M}+"), "").lowercase()
}

/** Búsqueda de trabajadores por nombre (RN-28). */
object Busqueda {
    /**
     * Cada palabra escrita debe ser el inicio de alguna palabra del nombre completo,
     * sin importar tildes, mayúsculas ni el orden. Un texto vacío no coincide con nadie.
     */
    fun coincide(buscado: String, nombreCompleto: String): Boolean {
        val palabras = Formato.sinTildes(buscado).split(Regex("\\s+")).filter { it.isNotEmpty() }
        if (palabras.isEmpty()) return false
        val delNombre = Formato.sinTildes(nombreCompleto).split(Regex("[\\s-]+")).filter { it.isNotEmpty() }
        return palabras.all { p -> delNombre.any { it.startsWith(p) } }
    }
}
