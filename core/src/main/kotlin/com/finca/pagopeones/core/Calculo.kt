package com.finca.pagopeones.core

import java.math.BigDecimal
import java.math.RoundingMode

/** Tipo de la jornada, para todo el día (RN-08). El código es el que se guarda en la base de datos. */
enum class TipoJornada(val codigo: String, val nombre: String) {
    NORMAL("normal", "Normal"),
    DURA("dura", "Dura");

    companion object {
        fun deCodigo(codigo: String): TipoJornada = entries.first { it.codigo == codigo }
    }
}

/** Cómo se redondea el total a pagar (RN-07). */
enum class ModoRedondeo(val codigo: String, val nombre: String) {
    MAS_CERCANO("mas_cercano", "Al más cercano"),
    ARRIBA("arriba", "Siempre hacia arriba"),
    ABAJO("abajo", "Siempre hacia abajo");

    companion object {
        fun deCodigo(codigo: String): ModoRedondeo = entries.first { it.codigo == codigo }
    }
}

/**
 * Precios con que se calcula una jornada (RN-01, RN-02). Una tarifa usada no cambia nunca (RN-13):
 * cambiar precios crea una tarifa nueva. Los valores por defecto son los de la versión 1.0.
 */
data class Tarifa(
    val horasBase: BigDecimal = BigDecimal(8),
    val precioHora: Long = 1_200,
    val reconocimientoDura: Long = 2_000,
    val extraNormal: Long = 1_300,
    val extraDura: Long = 2_000,
    val reconocimientoDuraConExtras: Boolean = false,
    val reconocimientoMenosJornada: Boolean = false,
    val redondeoActivo: Boolean = true,
    val unidadRedondeo: Int = 1_000,
    val modoRedondeo: ModoRedondeo = ModoRedondeo.MAS_CERCANO,
) {
    /** Problemas de la tarifa, en el lenguaje de la finca; vacía si se puede guardar. */
    fun errores(): List<String> = buildList {
        if (Horas.error(horasBase) != null) add("Las horas de la jornada base deben ser de 0.5 a 16, en medias horas.")
        if (precioHora <= 0) add("El precio por hora debe ser mayor que 0.")
        if (reconocimientoDura < 0) add("El reconocimiento por jornada dura no puede ser negativo.")
        if (extraNormal <= 0) add("La hora extra en jornada normal debe ser mayor que 0.")
        if (extraDura <= 0) add("La hora extra en jornada dura debe ser mayor que 0.")
        if (unidadRedondeo !in UNIDADES) add("El redondeo debe ser a ₡100, ₡500 o ₡1 000.")
    }

    companion object {
        val UNIDADES = listOf(100, 500, 1_000)
    }
}

/** Lo que se calculó de una jornada (tabla resultados_jornada). */
data class ResultadoJornada(
    /** Horas pagadas a precio normal (la jornada base, o todas si trabajó menos). */
    val horasBase: BigDecimal,
    val horasExtra: BigDecimal,
    val montoHoras: BigDecimal,
    val montoExtra: BigDecimal,
    val reconocimiento: Long,
    /** Exacto: puede tener céntimos con un precio impar por media hora (RN-21). */
    val subtotal: BigDecimal,
    /** Lo que se paga, en colones enteros, ya redondeado (RN-07). */
    val total: Long,
)

/** Reglas de las horas (RN-06): mayores que 0, a lo sumo 16 y en medias horas. */
object Horas {
    val MAXIMO: BigDecimal = BigDecimal(16)
    val MEDIA: BigDecimal = BigDecimal("0.5")

    fun enMedias(h: BigDecimal): Boolean = h.multiply(BigDecimal(2)).stripTrailingZeros().scale() <= 0

    /** null si las horas sirven; si no, el mensaje para el usuario. */
    fun error(h: BigDecimal?): String? = when {
        h == null -> "Escriba las horas."
        h.signum() <= 0 -> "Las horas deben ser mayores que 0."
        h > MAXIMO -> "Las horas no pueden pasar de 16."
        !enMedias(h) -> "Las horas van en medias horas (por ejemplo 9.5)."
        else -> null
    }
}

/** Las cinco reglas de pago de la finca (RN-01 a RN-05), sobre el total de horas del día (RN-10). */
object Calculo {

    fun calcular(tipo: TipoJornada, horas: BigDecimal, t: Tarifa): ResultadoJornada {
        Horas.error(horas)?.let { throw IllegalArgumentException(it) }
        val base = t.horasBase
        val precio = BigDecimal(t.precioHora)
        val (horasBase, horasExtra, reconocimiento) = when {
            // Regla 5: menos de la jornada base
            horas < base -> Triple(horas, BigDecimal.ZERO,
                if (tipo == TipoJornada.DURA && t.reconocimientoMenosJornada) t.reconocimientoDura else 0L)
            // Reglas 1 y 2: exactamente la jornada base
            horas.compareTo(base) == 0 -> Triple(base, BigDecimal.ZERO,
                if (tipo == TipoJornada.DURA) t.reconocimientoDura else 0L)
            // Reglas 3 y 4: con horas extra (RN-03, RN-04)
            else -> Triple(base, horas - base,
                if (tipo == TipoJornada.DURA && t.reconocimientoDuraConExtras) t.reconocimientoDura else 0L)
        }
        val precioExtra = BigDecimal(if (tipo == TipoJornada.NORMAL) t.extraNormal else t.extraDura)
        val montoHoras = horasBase.multiply(precio)
        val montoExtra = horasExtra.multiply(precioExtra)
        val subtotal = montoHoras + montoExtra + BigDecimal(reconocimiento)
        return ResultadoJornada(
            horasBase = horasBase.limpio(),
            horasExtra = horasExtra.limpio(),
            montoHoras = montoHoras.limpio(),
            montoExtra = montoExtra.limpio(),
            reconocimiento = reconocimiento,
            subtotal = subtotal.limpio(),
            total = redondear(subtotal, t),
        )
    }

    /**
     * RN-07. Con unidad u y resto r: «más cercano» baja si r < u/2 y sube si r ≥ u/2; «arriba» sube siempre;
     * «abajo» baja siempre; si r = 0 no cambia. Sin redondeo, se paga el subtotal al colón.
     */
    fun redondear(subtotal: BigDecimal, t: Tarifa): Long {
        if (!t.redondeoActivo) return subtotal.setScale(0, RoundingMode.HALF_UP).longValueExact()
        val u = BigDecimal(t.unidadRedondeo)
        val resto = subtotal.remainder(u)
        if (resto.signum() == 0) return subtotal.setScale(0, RoundingMode.UNNECESSARY).longValueExact()
        val piso = subtotal - resto
        val techo = piso + u
        val elegido = when (t.modoRedondeo) {
            ModoRedondeo.ARRIBA -> techo
            ModoRedondeo.ABAJO -> piso
            ModoRedondeo.MAS_CERCANO -> if (resto < u.divide(BigDecimal(2))) piso else techo
        }
        return elegido.setScale(0, RoundingMode.UNNECESSARY).longValueExact()
    }
}

/** Sin ceros sobrantes y sin notación científica: 8.0 → 8; 9600 → 9600. */
fun BigDecimal.limpio(): BigDecimal = stripTrailingZeros().let { if (it.scale() < 0) it.setScale(0) else it }
