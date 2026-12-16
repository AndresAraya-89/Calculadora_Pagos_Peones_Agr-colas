package com.finca.pagopeones.core

import java.math.BigDecimal
import java.math.RoundingMode
import java.time.LocalDate
import java.time.LocalDateTime

// ───────────────────────── Datos que la app lee de SQLite ─────────────────────────

/** Un pago (comprobante) tal como quedó guardado; nunca cambia salvo para anularlo (RN-40). */
data class DatoPago(
    val id: Long,
    val numero: Long,
    val trabajadorId: Long,
    val trabajador: String,
    val desde: LocalDate,
    val hasta: LocalDate,
    val dias: Int,
    val horas: BigDecimal,
    val total: Long,
    val sociedad: String,
    val pagadoEn: LocalDateTime,
    val porNombre: String,
    val porUsuario: String,
    val anuladoEn: LocalDateTime? = null,
    val anuladoPor: String? = null,
    val motivo: String? = null,
) {
    val vigente: Boolean get() = anuladoEn == null
    /** «Andrés Araya Agüero (andres)» (RN-35). */
    val firma: String get() = "$porNombre ($porUsuario)"
}

/** Una jornada con su estado de pago: [pago] es el pago vigente que la incluye, o null si está pendiente. */
data class DatoJornada(
    val id: Long,
    val fecha: LocalDate,
    val trabajadorId: Long,
    val trabajador: String,
    val tipo: TipoJornada,
    val horas: BigDecimal,
    val horasExtra: BigDecimal,
    val descripcion: String,
    val total: Long,
    val pago: DatoPago? = null,
) {
    val pagada: Boolean get() = pago != null
}

/** Una labor con su monto repartido (RN-11), para los costos por cultivo, lote y actividad. */
data class DatoLabor(
    val jornadaId: Long,
    val cultivo: String,
    val lote: String,
    val grupo: String,
    val grupoOrden: Int,
    val actividad: String,
    val horas: BigDecimal,
    val monto: Long,
)

/** Estado de pago que se quiere ver (RF-65, RF-79). */
enum class FiltroPago(val nombre: String) { TODAS("Todas"), PENDIENTES("Pendientes"), PAGADAS("Pagadas") }

fun List<DatoJornada>.segun(f: FiltroPago): List<DatoJornada> = when (f) {
    FiltroPago.TODAS -> this
    FiltroPago.PENDIENTES -> filter { !it.pagada }
    FiltroPago.PAGADAS -> filter { it.pagada }
}

// ───────────────────────── Resumen de planilla (RF-18, RN-27, RN-39) ─────────────────────────

data class TotalTrabajador(
    val trabajadorId: Long,
    val nombre: String,
    val dias: Int,
    val duras: Int,
    val horas: BigDecimal,
    val extra: BigDecimal,
    val total: Long,
    val pagado: Long,
) {
    val pendiente: Long get() = total - pagado
    val promedioDia: Long get() = if (dias == 0) 0 else Math.round(total.toDouble() / dias)
}

/** Un renglón con sus hijos: cultivo → lotes, grupo → actividades. */
data class Desglose(val nombre: String, val horas: BigDecimal, val total: Long, val hijos: List<Desglose> = emptyList())

data class Semana(val desde: LocalDate, val hasta: LocalDate) {
    fun contiene(f: LocalDate) = !f.isBefore(desde) && !f.isAfter(hasta)
    /** «07–13/12» */
    val corta: String get() = "%02d–%02d/%02d".format(desde.dayOfMonth, hasta.dayOfMonth, hasta.monthValue)
    /** «Semana del 07/12 al 13/12/2026» */
    val larga: String get() = "Semana del ${Formato.fecha(desde).substring(0, 5)} al ${Formato.fecha(hasta)}"
}

/**
 * Cifras de un conjunto de jornadas. Los montos son los totales ya redondeados de cada jornada (RN-27);
 * los costos por cultivo, lote y actividad usan el monto repartido de cada labor, así que cada
 * desglose suma exactamente el total (RN-39).
 */
class ResumenPlanilla(val jornadas: List<DatoJornada>, labores: List<DatoLabor>) {
    private val ids = jornadas.map { it.id }.toSet()
    val labores: List<DatoLabor> = labores.filter { it.jornadaId in ids }

    val total: Long = jornadas.sumOf { it.total }
    val pagado: Long = jornadas.filter { it.pagada }.sumOf { it.total }
    val pendiente: Long get() = total - pagado
    val horas: BigDecimal = jornadas.fold(BigDecimal.ZERO) { s, j -> s + j.horas }
    val horasExtra: BigDecimal = jornadas.fold(BigDecimal.ZERO) { s, j -> s + j.horasExtra }
    val diasConTrabajo: Int = jornadas.map { it.fecha }.distinct().size
    val duras: Int = jornadas.count { it.tipo == TipoJornada.DURA }
    val promedioJornada: Long = if (jornadas.isEmpty()) 0 else Math.round(total.toDouble() / jornadas.size)

    val porTrabajador: List<TotalTrabajador> = jornadas.groupBy { it.trabajadorId }.map { (id, js) ->
        TotalTrabajador(id, js[0].trabajador, js.size, js.count { it.tipo == TipoJornada.DURA },
            js.fold(BigDecimal.ZERO) { s, j -> s + j.horas }, js.fold(BigDecimal.ZERO) { s, j -> s + j.horasExtra },
            js.sumOf { it.total }, js.filter { it.pagada }.sumOf { it.total })
    }.sortedBy { Formato.sinTildes(it.nombre) }

    val porCultivo: List<Desglose> = this.labores.groupBy { it.cultivo }.map { (c, ls) ->
        Desglose(c, ls.horas(), ls.sumOf { it.monto }, ls.groupBy { it.lote }.map { (l, x) -> Desglose(l, x.horas(), x.sumOf { it.monto }) }
            .sortedByDescending { it.total })
    }.sortedByDescending { it.total }

    val porGrupo: List<Desglose> = this.labores.groupBy { it.grupoOrden to it.grupo }.toSortedMap(compareBy { it.first }).map { (g, ls) ->
        Desglose(g.second, ls.horas(), ls.sumOf { it.monto }, ls.groupBy { it.actividad }.map { (a, x) -> Desglose(a, x.horas(), x.sumOf { it.monto }) }
            .sortedByDescending { it.total })
    }

    private fun List<DatoLabor>.horas() = fold(BigDecimal.ZERO) { s, l -> s + l.horas }

    companion object {
        /** Semanas de lunes a domingo (RN-26), recortadas al periodo. */
        fun semanas(desde: LocalDate, hasta: LocalDate): List<Semana> {
            val r = mutableListOf<Semana>()
            var ini = desde
            while (!ini.isAfter(hasta)) {
                val fin = minOf(Periodo.lunesDe(ini).plusDays(6), hasta)
                r += Semana(ini, fin)
                ini = fin.plusDays(1)
            }
            return r
        }

        fun porcentaje(parte: Long, total: Long): String =
            if (total == 0L) "0 %" else BigDecimal(parte * 100).divide(BigDecimal(total), 1, RoundingMode.HALF_UP).limpio().toPlainString() + " %"
    }
}
