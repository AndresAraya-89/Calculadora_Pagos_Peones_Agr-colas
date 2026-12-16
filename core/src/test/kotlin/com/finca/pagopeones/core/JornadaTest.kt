package com.finca.pagopeones.core

import java.math.BigDecimal
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** Labores, reparto y descripción del día (ERS Apéndice A.2, A.3, A.6 y A.8). */
class JornadaTest {
    private val t = Tarifa()
    private fun h(s: String) = BigDecimal(s)

    // Lotes y actividades de ejemplo (los id son locales)
    private fun camote1(act: Long, nombre: String, horas: String) = Labor(1, "Camote 1", act, nombre, h(horas))
    private fun name1(act: Long, nombre: String, horas: String) = Labor(2, "Ñame 1", act, nombre, h(horas))

    @Test fun ejemploRealA6() {
        val labores = listOf(
            camote1(10, "Abonar", "2"),
            camote1(11, "Aplicar insecticida", "4"),
            name1(12, "Cargar y acomodar sacos", "4"),
        )
        val j = Jornada.calcular(TipoJornada.NORMAL, h("10"), labores, t)
        assertEquals(h("12200"), j.resultado.subtotal)
        assertEquals(12_000, j.resultado.total)
        assertEquals(listOf(2_400L, 4_800L, 4_800L), j.montos)
        assertEquals(
            "Camote 1: abonar (2 h) y aplicar insecticida (4 h). Ñame 1: cargar y acomodar sacos (4 h).",
            j.descripcion,
        )
    }

    @Test fun duraConDosLaboresA2() {
        val labores = listOf(camote1(20, "Limpiar con machete", "4"), name1(21, "Sembrar semilla", "6"))
        val j = Jornada.calcular(TipoJornada.DURA, h("10"), labores, t)
        assertEquals(14_000, j.resultado.total)
        assertEquals(listOf(5_600L, 8_400L), j.montos)
    }

    @Test fun repartoConDiferenciaA3() {
        val labores = listOf(
            name1(30, "Limpiar con guadaña", "3"),
            name1(10, "Abonar", "3"),
            camote1(20, "Limpiar con machete", "3"),
        )
        val j = Jornada.calcular(TipoJornada.NORMAL, h("9"), labores, t)
        assertEquals(h("10900"), j.resultado.subtotal)
        assertEquals(11_000, j.resultado.total)
        assertEquals(listOf(3_666L, 3_667L, 3_667L), j.montos)
        assertEquals("Ñame 1: limpiar con guadaña (3 h) y abonar (3 h). Camote 1: limpiar con machete (3 h).", j.descripcion)
    }

    @Test fun repartoConMediasHorasA8() {
        // Luis, 12/12/2026: 9.5 h, ₡12 000; 5 h en Tiquisque y 4.5 h en Ayote
        assertEquals(listOf(6_316L, 5_684L), Jornada.repartir(12_000, listOf(h("5"), h("4.5"))))
    }

    @Test fun repartoSiempreSumaElTotal() {
        for (total in listOf(7_000L, 10_000L, 11_000L, 12_000L, 13_000L)) {
            for (partes in listOf(listOf("1", "1", "1"), listOf("0.5", "3", "6.5"), listOf("2.5", "2.5", "2.5", "2.5"), listOf("7"))) {
                assertEquals(total, Jornada.repartir(total, partes.map(::h)).sum())
            }
        }
    }

    @Test fun descripcionConTresActividades() {
        val labores = listOf(
            camote1(1, "Abonar", "1"), camote1(2, "Regar", "2.5"), camote1(3, "Aplicar foliar", "0.5"),
        )
        assertEquals("Camote 1: abonar (1 h), regar (2.5 h) y aplicar foliar (0.5 h).", Jornada.descripcion(labores))
    }

    @Test fun laborRepetidaSumaHorasRN20() {
        var l = listOf(camote1(10, "Abonar", "2"))
        l = Jornada.agregar(l, name1(10, "Abonar", "1"))
        l = Jornada.agregar(l, camote1(10, "Abonar", "1.5"))
        assertEquals(2, l.size)
        assertEquals(h("3.5"), l[0].horas)
    }

    @Test fun cuadreYHorasSugeridas() {
        val l = listOf(camote1(10, "Abonar", "6"))
        assertEquals("Asignadas 6 de 10 h · faltan 4 h", Jornada.cuadre(l, h("10")).texto)
        assertEquals(h("4"), Jornada.horasSugeridas(l, h("10")))
        assertEquals("Asignadas 6 de 6 h · completo", Jornada.cuadre(l, h("6")).texto)
        assertEquals(BigDecimal.ONE, Jornada.horasSugeridas(l, h("6")))
        assertEquals("Asignadas 6 de 5 h · sobran 1 h", Jornada.cuadre(l, h("5")).texto)
    }

    @Test fun noSeGuardaSiNoCuadra() {
        val l = listOf(camote1(10, "Abonar", "6"))
        assertFalse(Jornada.errores(h("8"), l).isEmpty())
        assertTrue(Jornada.errores(h("6"), l).isEmpty())
        assertFalse(Jornada.errores(h("8"), emptyList()).isEmpty())
        assertFailsWith<IllegalArgumentException> { Jornada.calcular(TipoJornada.NORMAL, h("8"), l, t) }
    }
}
