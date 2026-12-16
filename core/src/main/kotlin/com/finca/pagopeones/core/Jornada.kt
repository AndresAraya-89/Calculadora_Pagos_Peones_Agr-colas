package com.finca.pagopeones.core

import java.math.BigDecimal
import java.math.RoundingMode

/** Una labor del día: un lote, una actividad y sus horas. Los id son los de la base de datos local. */
data class Labor(
    val loteId: Long,
    val loteNombre: String,
    val actividadId: Long,
    val actividadNombre: String,
    val horas: BigDecimal,
)

/** Cómo van las horas asignadas a las labores frente a las horas del día (RN-09). */
data class Cuadre(val asignadas: BigDecimal, val horasDia: BigDecimal) {
    val diferencia: BigDecimal get() = horasDia - asignadas
    val cuadra: Boolean get() = diferencia.signum() == 0

    /** «Asignadas 6 de 10 h · faltan 4 h», «… · sobran 1 h» o «… · completo». */
    val texto: String
        get() {
            val base = "Asignadas ${Formato.numeroHoras(asignadas)} de ${Formato.horas(horasDia)}"
            return when (diferencia.signum()) {
                0 -> "$base · completo"
                1 -> "$base · faltan ${Formato.horas(diferencia)}"
                else -> "$base · sobran ${Formato.horas(diferencia.negate())}"
            }
        }
}

/** Resultado completo de una jornada lista para guardar. */
data class JornadaCalculada(
    val resultado: ResultadoJornada,
    /** Monto de cada labor, en el mismo orden (RN-11); suman exactamente el total. */
    val montos: List<Long>,
    val descripcion: String,
)

/** Reglas de las labores de una jornada: RN-09, RN-11, RN-20, RN-23 y RN-24. */
object Jornada {

    fun cuadre(labores: List<Labor>, horasDia: BigDecimal): Cuadre =
        Cuadre(labores.fold(BigDecimal.ZERO) { s, l -> s + l.horas }, horasDia)

    /** RN-20: si ya existe el mismo lote con la misma actividad, se le suman las horas. */
    fun agregar(labores: List<Labor>, nueva: Labor): List<Labor> {
        val i = labores.indexOfFirst { it.loteId == nueva.loteId && it.actividadId == nueva.actividadId }
        if (i < 0) return labores + nueva
        return labores.toMutableList().also { it[i] = it[i].copy(horas = it[i].horas + nueva.horas) }
    }

    /** RN-24: las horas que faltan para completar el día (mínimo 0.5 h); si ya no faltan, 1 h. */
    fun horasSugeridas(labores: List<Labor>, horasDia: BigDecimal): BigDecimal {
        val faltan = cuadre(labores, horasDia).diferencia
        return if (faltan.signum() > 0) faltan.max(Horas.MEDIA).limpio() else BigDecimal.ONE
    }

    /** Problemas que impiden guardar la jornada; vacía si se puede guardar. */
    fun errores(horasDia: BigDecimal?, labores: List<Labor>): List<String> = buildList {
        Horas.error(horasDia)?.let { add("Horas del día: $it") }
        if (labores.isEmpty()) add("Agregue al menos una labor.")
        labores.forEach { l ->
            if (l.horas.signum() <= 0 || !Horas.enMedias(l.horas)) add("${l.loteNombre} · ${l.actividadNombre}: las horas van en medias horas y mayores que 0.")
        }
        if (horasDia != null && labores.isNotEmpty() && !cuadre(labores, horasDia).cuadra) {
            add("Las horas de las labores deben sumar las horas del día (${cuadre(labores, horasDia).texto}).")
        }
    }

    fun calcular(tipo: TipoJornada, horasDia: BigDecimal, labores: List<Labor>, t: Tarifa): JornadaCalculada {
        val errores = errores(horasDia, labores)
        require(errores.isEmpty()) { errores.joinToString(" ") }
        val resultado = Calculo.calcular(tipo, horasDia, t)
        return JornadaCalculada(resultado, repartir(resultado.total, labores.map { it.horas }), descripcion(labores))
    }

    /**
     * RN-11: monto de la labor = total × horas de la labor ÷ horas del día, redondeado al colón; la diferencia
     * de redondeo se suma a la labor con más horas (la primera, si empatan).
     */
    fun repartir(total: Long, horas: List<BigDecimal>): List<Long> {
        require(horas.isNotEmpty())
        val dia = horas.fold(BigDecimal.ZERO) { s, h -> s + h }
        val montos = horas.map { BigDecimal(total).multiply(it).divide(dia, 0, RoundingMode.HALF_UP).longValueExact() }.toMutableList()
        val diferencia = total - montos.sum()
        if (diferencia != 0L) {
            val mayor = horas.indices.maxWith(compareBy<Int> { horas[it] }.thenByDescending { it })
            montos[mayor] += diferencia
        }
        return montos
    }

    /**
     * RN-23: «Camote 1: abonar (2 h) y aplicar insecticida (4 h). Ñame 1: cargar y acomodar sacos (4 h).»
     * Lotes en el orden en que aparecieron, actividades en minúscula, la última unida con «y».
     */
    fun descripcion(labores: List<Labor>): String =
        labores.groupBy { it.loteId }.values.joinToString(" ") { delLote ->
            val partes = delLote.map { "${it.actividadNombre.trim().lowercase()} (${Formato.horas(it.horas)})" }
            val lista = if (partes.size == 1) partes[0] else partes.dropLast(1).joinToString(", ") + " y " + partes.last()
            "${delLote[0].loteNombre.trim()}: $lista."
        }
}
