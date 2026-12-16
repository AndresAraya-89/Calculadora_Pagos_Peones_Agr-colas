package com.finca.pagopeones.core

import java.math.BigDecimal
import java.time.LocalDate
import java.time.LocalDateTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Formato, periodos, búsqueda, contraseñas y datos iniciales. */
class VariosTest {

    @Test fun formatoColonesYHoras() {
        assertEquals("₡12 000", Formato.colones(12_000))
        assertEquals("₡1 437 000", Formato.colones(1_437_000))
        assertEquals("₡600", Formato.colones(600))
        assertEquals("₡12 200", Formato.colones(BigDecimal("12200.00")))
        assertEquals("₡600.50", Formato.colones(BigDecimal("600.5")))
        assertEquals("9.5 h", Formato.horas(BigDecimal("9.50")))
        assertEquals("8 h", Formato.horas(BigDecimal("8.0")))
        assertEquals("07/12/2026", Formato.fecha(LocalDate.of(2026, 12, 7)))
        assertEquals("lunes 07/12/2026", Formato.fechaConDia(LocalDate.of(2026, 12, 7)))
        assertEquals("15/12/2026 4:06 p. m.", Formato.fechaHora(LocalDateTime.of(2026, 12, 15, 16, 6)))
        assertEquals("15/12/2026 12:30 a. m.", Formato.fechaHora(LocalDateTime.of(2026, 12, 15, 0, 30)))
    }

    @Test fun leerTextos() {
        assertEquals(BigDecimal("9.5"), Formato.leerHoras("9,5"))
        assertEquals(BigDecimal("8"), Formato.leerHoras(" 8.0 "))
        assertNull(Formato.leerHoras("ocho"))
        assertEquals(1_200L, Formato.leerColones("₡1 200"))
        assertNull(Formato.leerColones("12.5"))
    }

    @Test fun periodos() {
        val martes = LocalDate.of(2026, 12, 15)
        val semana = Periodo.de(TipoPeriodo.SEMANA, martes)
        assertEquals(LocalDate.of(2026, 12, 14), semana.desde)
        assertEquals(LocalDate.of(2026, 12, 20), semana.hasta)
        assertTrue(semana.contiene(LocalDate.of(2026, 12, 20)))   // el domingo se incluye
        assertFalse(semana.contiene(LocalDate.of(2026, 12, 21)))
        val mes = Periodo.de(TipoPeriodo.MES, martes)
        assertEquals(LocalDate.of(2026, 12, 31), mes.hasta)
        assertTrue(Periodo.de(TipoPeriodo.TODO, martes).contiene(LocalDate.of(2001, 1, 1)))
        val rango = Periodo.rango(LocalDate.of(2026, 12, 1), LocalDate.of(2027, 1, 30))
        assertTrue(rango.contiene(LocalDate.of(2027, 1, 30)))
        assertEquals("Semana · 14/12/2026 al 20/12/2026", semana.texto)
        val domingo = LocalDate.of(2026, 12, 20)
        assertEquals(LocalDate.of(2026, 12, 14), Periodo.lunesDe(domingo))
    }

    @Test fun busquedaRN28() {
        val nombre = "Carlos Rodríguez Solís"
        assertTrue(Busqueda.coincide("carlos rodri", nombre))
        assertTrue(Busqueda.coincide("Rodríguez Carlos", nombre))
        assertTrue(Busqueda.coincide("solis", nombre))
        assertFalse(Busqueda.coincide("arlos", nombre))
        assertFalse(Busqueda.coincide("  ", nombre))
    }

    @Test fun contrasenas() {
        assertNotNull(Seguridad.errorClave("corta1"))
        assertNotNull(Seguridad.errorClave("sinnumeros"))
        assertNotNull(Seguridad.errorClave("12345678"))
        assertNull(Seguridad.errorClave("finca2026"))
        val c = Seguridad.proteger("finca2026")
        assertTrue(Seguridad.coincide("finca2026", c))
        assertFalse(Seguridad.coincide("finca2027", c))
        assertNotEquals(c, Seguridad.proteger("finca2026"))   // otra sal, otra huella
    }

    @Test fun bloqueoTrasCincoFallos() {
        val ahora = LocalDateTime.of(2026, 12, 15, 8, 0)
        var e = EstadoAcceso(Seguridad.proteger("finca2026"))
        repeat(4) { i ->
            val (a, nuevo) = Seguridad.verificar(e, "mala", ahora)
            assertEquals(Acceso.Incorrecto(4 - i), a)
            e = nuevo
        }
        val (a5, e5) = Seguridad.verificar(e, "mala", ahora)
        assertIs<Acceso.Bloqueado>(a5)
        // Bloqueada, ni la buena entra
        assertIs<Acceso.Bloqueado>(Seguridad.verificar(e5, "finca2026", ahora.plusMinutes(4)).first)
        assertEquals(Acceso.Correcto, Seguridad.verificar(e5, "finca2026", ahora.plusMinutes(5)).first)
        assertEquals(Acceso.SinActivar, Seguridad.verificar(EstadoAcceso(null), "x", ahora).first)
    }

    @Test fun temporalYCodigo() {
        repeat(50) {
            val t = Seguridad.temporal()
            assertEquals(10, t.length)
            assertTrue(t.none { it in "0O1lI" })
            assertTrue(t.any { it.isDigit() } && t.any { it.isLetter() })
        }
        val c = Seguridad.codigoRecuperacion()
        assertEquals(14, c.length)
        assertEquals(12, Seguridad.normalizarCodigo(c).length)
    }

    @Test fun uuidsFijosDelApendiceC() {
        val cuentas = Catalogo.CUENTAS.associate { it.usuario to it.uuid }
        assertEquals("3b78d61a-de8a-5ecd-a684-79020b08234b", cuentas["andres"])
        assertEquals("45196577-2fbc-59c3-9fc1-07bb9b3accfa", cuentas["ivan"])
        assertEquals("5027d4b2-be02-51c9-8b6f-4f8a54d51775", cuentas["edward"])
        val grupos = Catalogo.GRUPOS.associate { it.nombre to it.uuid }
        assertEquals("6537a5f6-a80a-507d-93bb-bb07f9f5aa9a", grupos["Preparación de terreno"])
        assertEquals("7757e590-0b02-5f5a-99e8-f4fe99012d1a", grupos["Supervisión"])
        val act = Catalogo.ACTIVIDADES.associate { it.nombre to it.uuid }
        assertEquals("77c29b59-e25e-5e0c-bdbc-7adb2d265aad", act["Mecanizar"])
        assertEquals("1c8a2270-9edb-5a89-ae33-72eb2a2af3fe", act["Limpiar con guadaña"])
        assertEquals("044d3a98-c81d-53b3-8370-0c3b5474b279", act["Supervisar venta"])
    }

    @Test fun actividadesIniciales() {
        assertEquals(32, Catalogo.ACTIVIDADES.size)
        assertEquals(20, Catalogo.ACTIVIDADES.count { it.general })
        assertEquals(8, Catalogo.GRUPOS.size)
        val cultivos = Catalogo.CULTIVOS.map { it.nombre }.toSet()
        assertTrue(Catalogo.ACTIVIDADES.all { a -> a.cultivos.all { it in cultivos } && Catalogo.GRUPOS.any { it.nombre == a.grupo } })
        assertEquals(32, Catalogo.ACTIVIDADES.map { it.uuid }.toSet().size)
    }
}
