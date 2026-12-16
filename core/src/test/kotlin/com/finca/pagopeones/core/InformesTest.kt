package com.finca.pagopeones.core

import java.math.BigDecimal
import java.time.LocalDate
import java.time.LocalDateTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue

/** Resumen de planilla, plantillas de PDF y comprobante (ERS Apéndice A.7 a A.9). */
class InformesTest {
    private fun d(dia: Int, mes: Int = 12) = LocalDate.of(2026, mes, dia)
    private fun h(s: String) = BigDecimal(s)

    private val pago1 = DatoPago(1, 1, 2, "Juan Pérez Mora", d(30, 11), d(30, 11), 1, h("8"), 12_000, "Hermanos Araya",
        LocalDateTime.of(2026, 12, 5, 17, 30), "Andrés Araya Agüero", "andres")

    /** Las 8 jornadas del prototipo (A.8). */
    private val jornadas = listOf(
        DatoJornada(1, d(27, 11), 1, "Carlos Rodríguez Solís", TipoJornada.NORMAL, h("8"), h("0"), "Ñame 1: limpiar con guadaña (8 h).", 10_000),
        DatoJornada(2, d(30, 11), 2, "Juan Pérez Mora", TipoJornada.DURA, h("8"), h("0"), "Ñame 1: cosechar (8 h).", 12_000, pago1),
        DatoJornada(3, d(7), 1, "Carlos Rodríguez Solís", TipoJornada.NORMAL, h("8"), h("0"), "Ñame 2: sembrar semilla (6 h) y limpiar con guadaña (2 h).", 10_000),
        DatoJornada(4, d(11), 2, "Juan Pérez Mora", TipoJornada.DURA, h("8"), h("0"), "Ñame 1: cosechar (8 h).", 12_000),
        DatoJornada(5, d(12), 1, "Carlos Rodríguez Solís", TipoJornada.NORMAL, h("8"), h("0"), "Ñame 1: limpiar con guadaña (8 h).", 10_000),
        DatoJornada(6, d(10), 3, "Luis Vargas Quesada", TipoJornada.NORMAL, h("10"), h("2"), "Camote 1: abonar (10 h).", 12_000),
        DatoJornada(7, d(12), 3, "Luis Vargas Quesada", TipoJornada.NORMAL, h("9.5"), h("1.5"), "Tiquisque 1: limpiar con machete (5 h). Ayote 1: cosechar (4.5 h).", 12_000),
        DatoJornada(8, d(9), 4, "Marvin Jiménez Rojas", TipoJornada.NORMAL, h("6"), h("0"), "Camote 1: cargar y acomodar sacos (6 h).", 7_000),
    )
    private val labores = listOf(
        DatoLabor(1, "Ñame", "Ñame 1", "Control de maleza", 4, "Limpiar con guadaña", h("8"), 10_000),
        DatoLabor(2, "Ñame", "Ñame 1", "Cosecha", 6, "Cosechar", h("8"), 12_000),
        DatoLabor(3, "Ñame", "Ñame 2", "Siembra", 3, "Sembrar semilla", h("6"), 7_500),
        DatoLabor(3, "Ñame", "Ñame 2", "Control de maleza", 4, "Limpiar con guadaña", h("2"), 2_500),
        DatoLabor(4, "Ñame", "Ñame 1", "Cosecha", 6, "Cosechar", h("8"), 12_000),
        DatoLabor(5, "Ñame", "Ñame 1", "Control de maleza", 4, "Limpiar con guadaña", h("8"), 10_000),
        DatoLabor(6, "Camote", "Camote 1", "Manejo del cultivo", 5, "Abonar", h("10"), 12_000),
        DatoLabor(7, "Tiquisque", "Tiquisque 1", "Control de maleza", 4, "Limpiar con machete", h("5"), 6_316),
        DatoLabor(7, "Ayote", "Ayote 1", "Cosecha", 6, "Cosechar", h("4.5"), 5_684),
        DatoLabor(8, "Camote", "Camote 1", "Cosecha", 6, "Cargar y acomodar sacos", h("6"), 7_000),
    )
    private val emision = Emision("Hermanos Araya", "Andrés Araya Agüero (andres)", LocalDateTime.of(2026, 12, 15, 18, 10), "Celular de Andrés")

    @Test fun resumenDelPrototipoA8() {
        val r = ResumenPlanilla(jornadas, labores)
        assertEquals(85_000, r.total)
        assertEquals(12_000, r.pagado)
        assertEquals(73_000, r.pendiente)
        assertEquals(h("65.5"), r.horas)
        val porNombre = r.porTrabajador.associateBy { it.nombre }
        assertEquals(30_000, porNombre.getValue("Carlos Rodríguez Solís").total)
        assertEquals(12_000, porNombre.getValue("Juan Pérez Mora").pendiente)
        assertEquals(listOf("Carlos Rodríguez Solís", "Juan Pérez Mora", "Luis Vargas Quesada", "Marvin Jiménez Rojas"), r.porTrabajador.map { it.nombre })
        // Por cultivo: Ñame ₡54 000 (con las jornadas de este ejemplo), Camote ₡19 000, Tiquisque ₡6 316, Ayote ₡5 684; suma el total
        assertEquals(r.total, r.porCultivo.sumOf { it.total })
        assertEquals(6_316, r.porCultivo.first { it.nombre == "Tiquisque" }.total)
        assertEquals(r.total, r.porGrupo.sumOf { it.total })
        assertEquals(listOf("Siembra", "Control de maleza", "Manejo del cultivo", "Cosecha"), r.porGrupo.map { it.nombre })   // orden de RN-38
        r.porCultivo.forEach { c -> assertEquals(c.total, c.hijos.sumOf { it.total }) }
    }

    @Test fun semanasDeLunesADomingo() {
        val s = ResumenPlanilla.semanas(d(1), d(31))
        assertEquals(5, s.size)
        assertEquals(Semana(d(1), d(6)), s[0])
        assertEquals(Semana(d(7), d(13)), s[1])
        assertEquals(Semana(d(28), d(31)), s[4])
        assertEquals("07–13/12", s[1].corta)
        assertEquals("Semana del 07/12 al 13/12/2026", s[1].larga)
        assertEquals("35.3 %", ResumenPlanilla.porcentaje(30_000, 85_000))
    }

    @Test fun informeGeneral() {
        val doc = Plantillas.informeGeneral(jornadas, labores, listOf(pago1), d(27, 11), d(12), "Trabajadores: todos · Jornadas: todas", "Tarifa N.º 1", true, emision)
        assertEquals("Informe general de planilla", doc.titulo)
        assertEquals("27/11/2026 al 12/12/2026", doc.subtitulo)
        val titulos = doc.bloques.filterIsInstance<Bloque.Titulo>().map { it.texto }
        assertTrue("Gasto por semana" in titulos && "Gasto por trabajador y semana" in titulos && "Pagos ejecutados en el periodo" in titulos)
        assertTrue(doc.bloques.contains(Bloque.SaltoPagina))
        // El anexo tiene una tabla por trabajador
        assertEquals(4, doc.bloques.filterIsInstance<Bloque.Subtitulo>().size)
        assertTrue(doc.pie.startsWith("Generado por Andrés Araya Agüero (andres) · 15/12/2026 6:10 p. m."))
        // Sin anexo y con una sola semana: no hay tablas por semana ni salto de página
        val corto = Plantillas.informeGeneral(jornadas.filter { it.fecha >= d(7) && it.fecha <= d(13) }, labores, emptyList(), d(7), d(13), "", "", false, emision)
        assertFalse(corto.bloques.filterIsInstance<Bloque.Titulo>().any { it.texto == "Gasto por semana" })
        assertFalse(corto.bloques.contains(Bloque.SaltoPagina))
    }

    @Test fun estadoDeCuentaA9() {
        val juan = jornadas.filter { it.trabajadorId == 2L }
        val doc = Plantillas.estadoDeCuenta("Juan Pérez Mora", juan, labores, listOf(pago1), d(30, 11), d(13), emision)
        val semanas = doc.bloques.filterIsInstance<Bloque.Subtitulo>().map { it.texto }
        assertEquals(listOf("Semana del 30/11 al 06/12/2026", "Semana del 07/12 al 13/12/2026"), semanas)
        val primera = doc.bloques.filterIsInstance<Bloque.Tabla>().first { t -> t.filas.any { f -> f.celdas[0].texto == "Lun 30/11" } }
        val estado = primera.filas[0].celdas[4]
        assertEquals(Tono.VERDE, estado.tono)
        assertTrue(estado.texto.startsWith("Pagada · N.º 1\n05/12/2026 5:30 p. m. · Andrés Araya"))
        val cifras = doc.bloques.filterIsInstance<Bloque.Cifras>().first().cifras.associate { it.nombre to it.valor }
        assertEquals("₡12 000", cifras["Se le debe"])
    }

    @Test fun comprobanteA7() {
        val comp = Comprobante("Hermanos Araya", "Carlos Rodríguez Solís", listOf(
            LineaComprobante(d(7), TipoJornada.NORMAL, h("8"), "Ñame 2: sembrar semilla (6 h) y limpiar con guadaña (2 h).", 10_000),
            LineaComprobante(d(12), TipoJornada.NORMAL, h("8"), "Ñame 1: limpiar con guadaña (8 h).", 10_000),
        ))
        assertEquals(20_000, comp.total)
        assertEquals(h("16"), comp.horas)
        assertEquals("Pendiente de pago", comp.estado)
        assertEquals("Del 07/12/2026 al 12/12/2026", comp.diasTexto)
        val pagado = comp.copy(pago = DatoPago(2, 2, 1, "Carlos Rodríguez Solís", d(7), d(12), 2, h("16"), 20_000, "Hermanos Araya",
            LocalDateTime.of(2026, 12, 12, 16, 5), "Iván Araya", "ivan"))
        assertEquals("Comprobante de pago N.º 2", pagado.titulo)
        assertEquals("Pagado N.º 2 el 12/12/2026", pagado.estado)
        assertEquals("Pagado por: Iván Araya (ivan) · 12/12/2026 4:05 p. m.", pagado.firma)
        val texto = pagado.texto()
        assertTrue(texto.startsWith("Hermanos Araya · Comprobante de pago N.º 2"))
        assertTrue("• Lunes 07/12/2026 · Normal 8 h · ₡10 000" in texto)
        assertTrue("Total: 2 días · 16 h · ₡20 000" in texto)
        val doc = Plantillas.comprobante(pagado, emision)
        assertIs<Bloque.Destinatario>(doc.bloques[0])
        assertEquals("PAGADO · 12/12/2026", (doc.bloques[0] as Bloque.Destinatario).sello)
        val anulado = pagado.copy(pago = pagado.pago!!.copy(anuladoEn = LocalDateTime.of(2026, 12, 13, 9, 0), anuladoPor = "Andrés Araya Agüero", motivo = "Error de días"))
        assertEquals("ANULADO", anulado.sello)
    }

    @Test fun textoBreveRF45() {
        val t = Plantillas.textoBreve("Hermanos Araya", jornadas, d(27, 11), d(12))
        assertTrue(t.startsWith("Hermanos Araya · Informe de planilla\n27/11/2026 al 12/12/2026 · 8 jornadas\nTotal ₡85 000 · Pagado ₡12 000 · Pendiente ₡73 000"))
        assertTrue("• Juan Pérez Mora: 2 días · ₡24 000 · debe ₡12 000" in t)
    }

    @Test fun filtroDePago() {
        assertEquals(1, jornadas.segun(FiltroPago.PAGADAS).size)
        assertEquals(7, jornadas.segun(FiltroPago.PENDIENTES).size)
    }
}
