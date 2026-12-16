package com.finca.pagopeones.data

import com.finca.pagopeones.core.Labor
import com.finca.pagopeones.core.Periodo
import com.finca.pagopeones.core.Tarifa
import com.finca.pagopeones.core.TipoJornada
import com.finca.pagopeones.core.TipoPeriodo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test
import java.math.BigDecimal
import java.time.LocalDate
import java.time.LocalDateTime

/** Esquema de la ERS (Apéndice C), disparadores y el repositorio [Planilla], con SQLite real en la JVM. */
class PlanillaTest {
    private var reloj = LocalDateTime.of(2026, 12, 15, 16, 0)
    private lateinit var bd: JdbcBd
    private lateinit var p: Planilla
    private var andres = 0L

    @Before fun preparar() {
        bd = JdbcBd.nueva()
        p = Planilla(bd) { reloj }
        p.cargarDatosIniciales("Samsung A15")
        andres = p.administrador().id
    }

    private fun h(s: String) = BigDecimal(s)
    private fun lote(nombre: String) = p.lotes().first { it.nombre == nombre }
    private fun actividad(nombre: String) = p.actividades().first { it.nombre == nombre }
    private fun labor(lote: String, act: String, horas: String) =
        lote(lote).let { l -> actividad(act).let { a -> Labor(l.id, l.nombre, a.id, a.nombre, h(horas)) } }

    private fun cultivo(nombre: String) = p.cultivos().first { it.nombre == nombre }.id

    private fun crearLotes() {
        p.guardarLote(Lote(cultivoId = cultivo("Camote"), nombre = "Camote 1"), andres)
        p.guardarLote(Lote(cultivoId = cultivo("Ñame"), nombre = "Ñame 1", fechaSiembra = LocalDate.of(2026, 3, 15)), andres)
    }

    private fun juan() = p.guardarTrabajador(Trabajador(nombre = "Juan", apellidos = "Pérez Mora"), andres)

    @Test fun esquemaCompletoYDatosIniciales() {
        assertEquals(17, Esquema.TABLAS.size)
        assertEquals(3, p.usuarios().size)
        assertEquals(4, p.cultivos().size)
        assertEquals(8, p.grupos().size)
        assertEquals(32, p.actividades().size)
        assertEquals(20, p.actividades().count { it.general })
        val t = p.tarifaVigente()
        assertEquals(1, t.numero)
        assertEquals(Tarifa(), t.tarifa)
        assertEquals("Hermanos Araya", p.dispositivo().sociedad)
        assertTrue(p.usuarios().none { it.activada })
        assertEquals(0L, bd.entero("SELECT COUNT(*) FROM lotes"))
    }

    @Test fun actividadesSegunElCultivo() {
        val camote = p.actividadesDe(cultivo("Camote")).map { it.nombre }
        assertTrue("Regar" in camote && "Cortar semilla" in camote && "Abonar" in camote)
        assertFalse("Pelar semilla" in camote)   // propia del ñame
        assertEquals(20 + 3, camote.size)        // generales + picar semilla, cortar semilla y regar
        // Ordenadas por grupo (RN-38)
        assertEquals("Preparación de terreno", p.actividadesDe(cultivo("Ayote")).first().grupoNombre)
    }

    @Test fun configuracionInicialPresencial() {
        assertEquals(Planilla.PasoConfiguracion.ADMINISTRADOR, p.pasoConfiguracion())
        val temporal = p.contrasenaTemporal(andres, null)
        val ingreso = p.iniciarSesion("ANDRES", temporal) as Ingreso.Correcto
        assertTrue(ingreso.usuario.debeCambiarClave)
        assertNotNull(p.cambiarClave(andres, temporal, null))          // igual a la temporal
        assertNull(p.cambiarClave(andres, "finca2026", null))
        assertEquals(Planilla.PasoConfiguracion.CODIGO, p.pasoConfiguracion())
        val codigo = p.nuevoCodigoRecuperacion()
        assertEquals(Planilla.PasoConfiguracion.DUENO, p.pasoConfiguracion())
        val ivan = p.usuarios().first { it.usuario == "ivan" }.id
        p.elegirDueno(ivan, "Celular de Iván", "Hermanos Araya")
        assertEquals(Planilla.PasoConfiguracion.CLAVE_DUENO, p.pasoConfiguracion())
        val tIvan = p.contrasenaTemporal(ivan, andres)
        assertNull(p.cambiarClave(ivan, "ivan12345", null))
        assertEquals(Planilla.PasoConfiguracion.LISTA, p.pasoConfiguracion())
        assertTrue(p.iniciarSesion("ivan", "ivan12345") is Ingreso.Correcto)
        assertTrue(p.iniciarSesion("ivan", tIvan) is Ingreso.Incorrecto)
        // Edward queda sin activar en este celular (RN-37)
        assertEquals(Ingreso.SinActivar, p.iniciarSesion("edward", "loquesea1"))
        // Recuperación del administrador con el código del celular (RF-72)
        assertNull(p.recuperarAdministrador("mal-codigo", "nueva2026"))
        assertNotNull(p.recuperarAdministrador(codigo.replace("-", " "), "nueva2026"))
        assertTrue(p.iniciarSesion("andres", "nueva2026") is Ingreso.Correcto)
        assertFalse(p.codigoCorrecto(codigo))   // el código usado deja de servir
    }

    @Test fun bloqueoTrasCincoFallos() {
        p.contrasenaTemporal(andres, null)
        repeat(4) { assertTrue(p.iniciarSesion("andres", "mala") is Ingreso.Incorrecto) }
        assertTrue(p.iniciarSesion("andres", "mala") is Ingreso.Bloqueado)
        reloj = reloj.plusMinutes(6)
        assertTrue(p.iniciarSesion("andres", "mala") is Ingreso.Incorrecto)
    }

    @Test fun jornadaRealDel7DeDiciembre() {
        crearLotes()
        val juan = juan()
        val labores = listOf(
            labor("Camote 1", "Abonar", "2"),
            labor("Camote 1", "Aplicar insecticida", "4"),
            labor("Ñame 1", "Cargar y acomodar sacos", "4"),
        )
        val id = p.guardarJornada(null, juan, LocalDate.of(2026, 12, 7), TipoJornada.NORMAL, h("10"), labores, " Llovió en la tarde ", andres)
        val j = p.jornada(id)!!
        assertEquals(12_000, j.resumen.total)
        assertEquals("Camote 1: abonar (2 h) y aplicar insecticida (4 h). Ñame 1: cargar y acomodar sacos (4 h).", j.resumen.descripcion)
        assertEquals("Llovió en la tarde", j.resumen.nota)
        assertEquals(listOf(2_400L, 4_800L, 4_800L), j.labores.map { it.monto })
        assertEquals(h("12200"), j.resultado.subtotal)
        assertEquals(h("2"), j.resultado.horasExtra)
        assertFalse(j.resumen.pagada)
        assertEquals("Andrés Araya Agüero", j.registradaPor)
        // Una jornada por trabajador y día (RN-12)
        try {
            p.guardarJornada(null, juan, LocalDate.of(2026, 12, 7), TipoJornada.DURA, h("8"), listOf(labor("Ñame 1", "Abonar", "8")), null, andres)
            fail("Debió rechazar la segunda jornada del mismo día")
        } catch (e: IllegalArgumentException) {
            assertTrue(e.message!!.contains("ya tiene una jornada"))
        }
        // Periodos
        assertEquals(1, p.jornadas(Periodo.de(TipoPeriodo.MES, reloj.toLocalDate())).size)
        assertEquals(0, p.jornadas(Periodo.de(TipoPeriodo.SEMANA, reloj.toLocalDate())).size)
        assertEquals(1, p.jornadas(Periodo.de(TipoPeriodo.TODO, reloj.toLocalDate()), juan).size)
    }

    @Test fun corregirConLaTarifaOriginal() {
        crearLotes()
        val juan = juan()
        val id = p.guardarJornada(null, juan, LocalDate.of(2026, 12, 14), TipoJornada.NORMAL, h("8"), listOf(labor("Ñame 1", "Abonar", "8")), null, andres)
        // Suben los precios: la jornada ya guardada conserva la tarifa N.º 1 (RN-13, RF-20)
        p.crearTarifa(Tarifa(precioHora = 1_500), "Aumento", andres)
        assertEquals(2, p.tarifaVigente().numero)
        p.guardarJornada(id, juan, LocalDate.of(2026, 12, 14), TipoJornada.DURA, h("8"), listOf(labor("Ñame 1", "Abonar", "8")), null, andres)
        val j = p.jornada(id)!!
        assertEquals(1, j.tarifa.numero)
        assertEquals(12_000, j.resumen.total)   // 8 × 1 200 + 2 000 = 11 600 → 12 000
        assertNotNull(j.modificadaEn)
        // Una jornada nueva usa la tarifa vigente: 8 × 1 500 = 12 000
        val otra = p.guardarJornada(null, juan, LocalDate.of(2026, 12, 15), TipoJornada.NORMAL, h("8"), listOf(labor("Ñame 1", "Abonar", "8")), null, andres)
        assertEquals(2, p.jornada(otra)!!.tarifa.numero)
    }

    @Test fun reglasQueRechazaLaBaseDeDatos() {
        crearLotes()
        val juan = juan()
        // Fecha futura (RN-17)
        try {
            p.guardarJornada(null, juan, reloj.toLocalDate().plusDays(1), TipoJornada.NORMAL, h("8"), listOf(labor("Ñame 1", "Abonar", "8")), null, andres)
            fail()
        } catch (_: IllegalArgumentException) {}
        // Actividad propia del ñame en un lote de camote: la rechaza el disparador (RN-14)
        val jId = p.guardarJornada(null, juan, LocalDate.of(2026, 12, 10), TipoJornada.NORMAL, h("8"), listOf(labor("Camote 1", "Abonar", "8")), null, andres)
        try {
            bd.insertar("INSERT INTO labores (jornada_id, lote_id, actividad_id, horas, monto) VALUES (?, ?, ?, '1', 0)",
                jId, lote("Camote 1").id, actividad("Pelar semilla").id)
            fail("El disparador debió rechazar la labor")
        } catch (e: Exception) {
            assertTrue(e.message!!.contains("actividad no asociada"))
        }
        // La bitácora no se borra
        try {
            bd.ejecutar("DELETE FROM bitacora"); fail()
        } catch (e: Exception) {
            assertTrue(e.message!!.contains("no se borra"))
        }
    }

    @Test fun jornadaPagadaNoSeCorrigeNiSeElimina() {
        crearLotes()
        val juan = juan()
        val id = p.guardarJornada(null, juan, LocalDate.of(2026, 11, 30), TipoJornada.DURA, h("8"), listOf(labor("Ñame 1", "Abonar", "8")), null, andres)
        val pago = p.ejecutarPago(juan, listOf(id), andres)
        assertEquals(1L, p.jornada(id)!!.resumen.pagoNumero)
        try { p.eliminarJornada(id, andres); fail() } catch (e: IllegalArgumentException) { assertTrue(e.message!!.contains("se anula el pago")) }
        try {
            p.guardarJornada(id, juan, LocalDate.of(2026, 11, 30), TipoJornada.NORMAL, h("8"), listOf(labor("Ñame 1", "Abonar", "8")), null, andres)
            fail()
        } catch (e: Exception) {
            assertTrue(e.message!!.contains("pagada"))
        }
        // Un pago no se borra ni se modifica (RN-40)
        try { bd.ejecutar("DELETE FROM comprobantes"); fail() } catch (e: Exception) { assertTrue(e.message!!.contains("se anula")) }
        try { bd.ejecutar("UPDATE comprobantes SET total = 1"); fail() } catch (e: Exception) { assertTrue(e.message!!.contains("solo se puede anular")) }
        // Se anula el pago: la jornada vuelve a pendiente y se puede eliminar; la copia del pago se conserva
        p.anularPago(pago, "Se pagó a otro trabajador", andres)
        assertFalse(p.jornada(id)!!.resumen.pagada)
        try { p.anularPago(pago, "otra vez", andres); fail() } catch (_: IllegalArgumentException) {}
        p.eliminarJornada(id, andres)
        assertNull(p.jornada(id))
        val comp = p.comprobanteDePago(pago)!!
        assertEquals(1, comp.lineas.size)
        assertEquals(12_000, comp.total)
        assertEquals("ANULADO", comp.sello)
        assertEquals("Se pagó a otro trabajador", comp.pago!!.motivo)
    }

    @Test fun pagoDeUnaSemanaA7() {
        crearLotes()
        p.guardarLote(Lote(cultivoId = cultivo("Ñame"), nombre = "Ñame 2"), andres)
        val carlos = p.guardarTrabajador(Trabajador(nombre = "Carlos", apellidos = "Rodríguez Solís"), andres)
        val viejo = p.guardarJornada(null, carlos, LocalDate.of(2026, 11, 27), TipoJornada.NORMAL, h("8"), listOf(labor("Ñame 1", "Limpiar con guadaña", "8")), null, andres)
        val lunes = p.guardarJornada(null, carlos, LocalDate.of(2026, 12, 7), TipoJornada.NORMAL, h("8"),
            listOf(labor("Ñame 2", "Sembrar semilla", "6"), labor("Ñame 2", "Limpiar con guadaña", "2")), null, andres)
        val sabado = p.guardarJornada(null, carlos, LocalDate.of(2026, 12, 12), TipoJornada.NORMAL, h("8"), listOf(labor("Ñame 1", "Limpiar con guadaña", "8")), null, andres)
        val semana = Periodo.rango(LocalDate.of(2026, 12, 7), LocalDate.of(2026, 12, 13))
        val pendiente = p.comprobantePendiente(carlos, semana)
        assertEquals(20_000, pendiente.total)
        assertEquals("Hermanos Araya", pendiente.sociedad)
        assertEquals(20_000, p.deudas("carlos rodri", semana).single().total)
        // Ejecuta Iván (firma con su cuenta, RN-35)
        val ivan = p.usuarios().first { it.usuario == "ivan" }.id
        val pago = p.ejecutarPago(carlos, listOf(lunes, sabado), ivan)
        val dato = p.pago(pago)!!
        assertEquals(1L, dato.numero)
        assertEquals("Iván Araya (ivan)", dato.firma)
        assertEquals(LocalDate.of(2026, 12, 7), dato.desde)
        assertEquals(LocalDate.of(2026, 12, 12), dato.hasta)
        assertEquals(h("16"), dato.horas)
        assertEquals(0L, p.deudas("carlos", semana).single().total)
        // La jornada del 27/11 sigue pendiente en «Todo»
        val todo = Periodo.de(TipoPeriodo.TODO, reloj.toLocalDate())
        assertEquals(listOf(viejo), p.pendientes(carlos, todo).map { it.id })
        // Una jornada no puede estar en dos pagos vigentes (disparador pago_doble)
        try { p.ejecutarPago(carlos, listOf(lunes), andres); fail() } catch (e: IllegalArgumentException) { assertTrue(e.message!!.contains("ya está pagada")) }
        // Cambiar la sociedad no altera el comprobante ya pagado (RF-67)
        p.cambiarSociedad("Agrícola Araya", andres)
        assertEquals("Hermanos Araya", p.comprobanteDePago(pago)!!.sociedad)
        assertEquals("Agrícola Araya", p.comprobantePendiente(carlos, todo).sociedad)
        // Pagos realizados y datos de informes
        assertEquals(1, p.pagos(todo).size)
        assertEquals(1, p.pagos(Periodo.rango(LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 8)), porDiasPagados = true).size)
        assertEquals(0, p.pagos(Periodo.rango(LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 8))).size)   // se pagó el 15/12
        val datos = p.datosJornadas(todo, carlos)
        assertEquals(3, datos.size)
        assertEquals(2, datos.count { it.pagada })
        assertEquals(1L, datos.first { it.id == lunes }.pago!!.numero)
        val labores = p.datosLabores(todo)
        assertEquals(30_000, labores.sumOf { it.monto })
        assertEquals("Tarifa N.º 1", p.tarifasUsadas(datos.map { it.id }))
        // Bitácora
        val acciones = p.bitacora(todo).map { it.accion }
        assertTrue(acciones.any { it.startsWith("ejecutó el pago N.º 1 (₡20 000) a Carlos Rodríguez Solís") })
        assertEquals(1, p.bitacora(todo, ivan).size)
    }

    @Test fun trabajadoresYLotes() {
        val juan = juan()
        p.guardarTrabajador(Trabajador(nombre = "Álvaro", apellidos = "Solís", telefono = "88887777"), andres)
        assertEquals(listOf("Álvaro", "Juan"), p.trabajadores().map { it.nombre })
        assertFalse(p.erroresTrabajador(Trabajador(nombre = "juan", apellidos = "perez mora")).isEmpty())
        assertFalse(p.erroresTrabajador(Trabajador(nombre = "Ana", apellidos = "Mora", telefono = "8888-777")).isEmpty())
        p.cambiarEstadoTrabajador(juan, false, andres)
        assertEquals(1, p.trabajadores().size)
        assertEquals(2, p.trabajadores(incluirInactivos = true).size)

        val name = cultivo("Ñame")
        assertEquals("Ñame 1", p.nombreSugeridoLote(name))
        crearLotes()
        assertEquals("Ñame 2", p.nombreSugeridoLote(name))
        assertFalse(p.erroresLote(Lote(cultivoId = name, nombre = "ñame 1")).isEmpty())
        val l = lote("Ñame 1")
        p.guardarLote(l.copy(activo = false), andres)
        assertEquals(listOf("Camote 1"), p.lotes(soloUtiles = true).map { it.nombre })
    }

    @Test fun nuevaActividadPropia() {
        val camote = cultivo("Camote")
        val id = p.crearActividad("deshijar", p.grupos().first { it.nombre == "Manejo del cultivo" }.id, false, listOf(camote), andres)
        assertTrue(p.actividadesDe(camote).any { it.id == id && it.nombre == "Deshijar" })
        assertFalse(p.actividadesDe(cultivo("Ayote")).any { it.id == id })
        try { p.crearActividad("Abonar", 1, true, emptyList(), andres); fail() } catch (_: IllegalArgumentException) {}
    }
}
