package com.finca.pagopeones.core

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters

/** Periodos del historial, de los comprobantes y de los informes (RN-26). */
enum class TipoPeriodo(val nombre: String) {
    HOY("Hoy"),
    SEMANA("Semana"),
    MES("Mes"),
    TODO("Todo"),
    RANGO("Rango de fechas"),
}

/**
 * Un periodo con sus fechas, ambas incluidas. [desde] y [hasta] son null solo en «Todo».
 * Los periodos se aplican a la fecha de la jornada, no a cuándo se registró.
 */
data class Periodo(val tipo: TipoPeriodo, val desde: LocalDate?, val hasta: LocalDate?) {

    fun contiene(fecha: LocalDate): Boolean =
        (desde == null || !fecha.isBefore(desde)) && (hasta == null || !fecha.isAfter(hasta))

    /** «Semana · 14/12/2026 al 20/12/2026», «Todo». */
    val texto: String
        get() = when {
            desde == null || hasta == null -> tipo.nombre
            desde == hasta -> "${tipo.nombre} · ${Formato.fecha(desde)}"
            else -> "${tipo.nombre} · ${Formato.fecha(desde)} al ${Formato.fecha(hasta)}"
        }

    companion object {
        fun de(tipo: TipoPeriodo, hoy: LocalDate): Periodo = when (tipo) {
            TipoPeriodo.HOY -> Periodo(tipo, hoy, hoy)
            // De lunes a domingo: a veces se trabaja el domingo (RN-26, RN-42)
            TipoPeriodo.SEMANA -> Periodo(tipo, lunesDe(hoy), lunesDe(hoy).plusDays(6))
            TipoPeriodo.MES -> Periodo(tipo, hoy.withDayOfMonth(1), hoy.with(TemporalAdjusters.lastDayOfMonth()))
            TipoPeriodo.TODO -> Periodo(tipo, null, null)
            TipoPeriodo.RANGO -> Periodo(tipo, hoy, hoy)
        }

        /** Rango elegido a mano; «desde» no puede ser posterior a «hasta». */
        fun rango(desde: LocalDate, hasta: LocalDate): Periodo {
            require(!desde.isAfter(hasta)) { "La fecha «desde» no puede ser posterior a «hasta»." }
            return Periodo(TipoPeriodo.RANGO, desde, hasta)
        }

        fun lunesDe(fecha: LocalDate): LocalDate = fecha.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
    }
}
