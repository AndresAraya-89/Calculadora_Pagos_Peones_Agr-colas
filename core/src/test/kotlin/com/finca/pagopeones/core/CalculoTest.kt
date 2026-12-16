package com.finca.pagopeones.core

import java.math.BigDecimal
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Casos obligatorios de la 1.0 (ERS Apéndice A.1) y ejemplos A.4 y A.5. */
class CalculoTest {
    private val t = Tarifa()
    private fun h(s: String) = BigDecimal(s)
    private fun total(tipo: TipoJornada, horas: String, tarifa: Tarifa = t) = Calculo.calcular(tipo, h(horas), tarifa).total

    @Test fun normal8h() {
        val r = Calculo.calcular(TipoJornada.NORMAL, h("8"), t)
        assertEquals(h("9600"), r.subtotal)
        assertEquals(10_000, r.total)
    }

    @Test fun dura8h() {
        val r = Calculo.calcular(TipoJornada.DURA, h("8"), t)
        assertEquals(2_000, r.reconocimiento)
        assertEquals(h("11600"), r.subtotal)
        assertEquals(12_000, r.total)
    }

    @Test fun normal10h() {
        val r = Calculo.calcular(TipoJornada.NORMAL, h("10"), t)
        assertEquals(h("2"), r.horasExtra)
        assertEquals(h("2600"), r.montoExtra)
        assertEquals(h("12200"), r.subtotal)
        assertEquals(12_000, r.total)
    }

    @Test fun dura10hSinReconocimiento() {
        val r = Calculo.calcular(TipoJornada.DURA, h("10"), t)
        assertEquals(0, r.reconocimiento)
        assertEquals(h("13600"), r.subtotal)
        assertEquals(14_000, r.total)
    }

    @Test fun dura10hConReconocimientoEncendido() {
        assertEquals(16_000, total(TipoJornada.DURA, "10", t.copy(reconocimientoDuraConExtras = true)))
    }

    @Test fun subtotal12500Sube() = assertEquals(13_000, Calculo.redondear(h("12500"), t))

    @Test fun normal6h() {
        val r = Calculo.calcular(TipoJornada.NORMAL, h("6"), t)
        assertEquals(h("7200"), r.subtotal)
        assertEquals(7_000, r.total)
    }

    @Test fun mediaHora() {
        // 9.5 h normal: 9 600 + 1.5 × 1 300 = 11 550 → 12 000
        val r = Calculo.calcular(TipoJornada.NORMAL, h("9.5"), t)
        assertEquals(h("11550"), r.subtotal)
        assertEquals(12_000, r.total)
    }

    @Test fun duraMenosDe8hA5() {
        assertEquals(7_000, total(TipoJornada.DURA, "6"))
        assertEquals(9_000, total(TipoJornada.DURA, "6", t.copy(reconocimientoMenosJornada = true)))
    }

    @Test fun redondeoA4() {
        val s = h("12250")
        fun r(u: Int, m: ModoRedondeo) = Calculo.redondear(s, t.copy(unidadRedondeo = u, modoRedondeo = m))
        assertEquals(12_300, r(100, ModoRedondeo.MAS_CERCANO))
        assertEquals(12_300, r(100, ModoRedondeo.ARRIBA))
        assertEquals(12_200, r(100, ModoRedondeo.ABAJO))
        assertEquals(12_500, r(500, ModoRedondeo.MAS_CERCANO))
        assertEquals(12_500, r(500, ModoRedondeo.ARRIBA))
        assertEquals(12_000, r(500, ModoRedondeo.ABAJO))
        assertEquals(12_000, r(1_000, ModoRedondeo.MAS_CERCANO))
        assertEquals(13_000, r(1_000, ModoRedondeo.ARRIBA))
        assertEquals(12_000, r(1_000, ModoRedondeo.ABAJO))
    }

    @Test fun exactoNoCambia() {
        assertEquals(12_000, Calculo.redondear(h("12000"), t.copy(modoRedondeo = ModoRedondeo.ARRIBA)))
    }

    @Test fun sinRedondeoAlColon() {
        val sin = t.copy(redondeoActivo = false, precioHora = 1_201)
        // 0.5 h × 1 201 = 600.5 → 601
        val r = Calculo.calcular(TipoJornada.NORMAL, h("0.5"), sin)
        assertEquals(h("600.5"), r.subtotal)
        assertEquals(601, r.total)
    }

    @Test fun horasValidas() {
        assertNull(Horas.error(h("16")))
        assertNull(Horas.error(h("0.5")))
        assertNotNull(Horas.error(null))
        assertNotNull(Horas.error(h("0")))
        assertNotNull(Horas.error(h("-1")))
        assertNotNull(Horas.error(h("16.5")))
        assertNotNull(Horas.error(h("8.25")))
        assertFailsWith<IllegalArgumentException> { Calculo.calcular(TipoJornada.NORMAL, h("17"), t) }
    }

    @Test fun tarifaPorDefectoSinErrores() {
        assertTrue(t.errores().isEmpty())
        assertEquals(1, t.copy(unidadRedondeo = 250).errores().size)
    }
}
