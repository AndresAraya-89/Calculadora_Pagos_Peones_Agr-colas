package com.finca.pagopeones.core

import java.math.BigDecimal
import java.time.LocalDate
import java.time.LocalDateTime

/** Quién generó un documento y en qué celular (pie de RP-11). */
data class Emision(val sociedad: String, val generadoPor: String, val fechaHora: LocalDateTime, val celular: String) {
    val pie: String get() = "Generado por $generadoPor · ${Formato.fechaHora(fechaHora)} · Planilla de Campo 2.0 · $celular"
}

/** Un día del comprobante: en uno pagado es la copia guardada al pagar (RN-40). */
data class LineaComprobante(val fecha: LocalDate, val tipo: TipoJornada, val horas: BigDecimal, val descripcion: String, val monto: Long)

/**
 * Comprobante de pago de un trabajador (RF-61): pendiente (todavía no se paga) o de un pago guardado.
 * El total es la suma de los totales ya redondeados de cada jornada (RN-27).
 */
data class Comprobante(val sociedad: String, val trabajador: String, val lineas: List<LineaComprobante>, val pago: DatoPago? = null) {
    val total: Long get() = lineas.sumOf { it.monto }
    val dias: Int get() = lineas.size
    val horas: BigDecimal get() = lineas.fold(BigDecimal.ZERO) { s, l -> s + l.horas }
    val desde: LocalDate? get() = pago?.desde ?: lineas.minOfOrNull { it.fecha }
    val hasta: LocalDate? get() = pago?.hasta ?: lineas.maxOfOrNull { it.fecha }

    val titulo: String get() = if (pago == null) "Comprobante de pago" else "Comprobante de pago N.º ${pago.numero}"

    /** «Pendiente de pago», «Pagado N.º 7 el 12/12/2026» o «Anulado». */
    val estado: String
        get() = when {
            pago == null -> "Pendiente de pago"
            !pago.vigente -> "Pago N.º ${pago.numero} anulado el ${Formato.fecha(pago.anuladoEn!!.toLocalDate())}"
            else -> "Pagado N.º ${pago.numero} el ${Formato.fecha(pago.pagadoEn.toLocalDate())}"
        }

    val sello: String
        get() = when {
            pago == null -> "PENDIENTE"
            !pago.vigente -> "ANULADO"
            else -> "PAGADO · ${Formato.fecha(pago.pagadoEn.toLocalDate())}"
        }

    val diasTexto: String
        get() = if (desde == null) "Sin días" else if (desde == hasta) "El ${Formato.fecha(desde!!)}" else "Del ${Formato.fecha(desde!!)} al ${Formato.fecha(hasta!!)}"

    /** «Pagado por: Andrés Araya Agüero (andres) · 15/12/2026 4:06 p. m.» (RN-35). */
    val firma: String? get() = pago?.let { "Pagado por: ${it.firma} · ${Formato.fechaHora(it.pagadoEn)}" }

    /** Para compartir por WhatsApp como texto (RF-62). */
    fun texto(): String = buildString {
        appendLine("$sociedad · $titulo")
        appendLine("Trabajador: $trabajador")
        appendLine("Días: ${diasTexto.removePrefix("Del ").removePrefix("El ")}")
        appendLine("Estado: $estado")
        appendLine()
        lineas.forEach { l ->
            appendLine("• ${Plantillas.dia(l.fecha)} · ${l.tipo.nombre} ${Formato.horas(l.horas)} · ${Formato.colones(l.monto)}")
            appendLine("  ${l.descripcion}")
        }
        appendLine()
        appendLine("Total: $dias ${if (dias == 1) "día" else "días"} · ${Formato.horas(horas)} · ${Formato.colones(total)}")
        firma?.let { appendLine(it) }
        if (pago != null && !pago.vigente) appendLine("Anulado por ${pago.anuladoPor} · motivo: ${pago.motivo ?: "—"}")
    }.trimEnd()
}

/** Las tres plantillas fijas de PDF (RF-84) y el informe breve en texto (RF-45). */
object Plantillas {

    /** «Lun 07/12» */
    fun diaCorto(f: LocalDate): String = Formato.nombreDia(f.dayOfWeek).take(3).replaceFirstChar { it.uppercase() } + " " + Formato.fecha(f).substring(0, 5)

    /** «Lunes 07/12/2026» */
    fun dia(f: LocalDate): String = Formato.fechaConDia(f).replaceFirstChar { it.uppercase() }

    private fun jornadaCorta(tipo: TipoJornada, horas: BigDecimal) = "${tipo.nombre} · ${Formato.horas(horas)}"

    private fun estadoCelda(j: DatoJornada, conFirma: Boolean = false): Celda {
        val p = j.pago ?: return b("Pendiente", Tono.NARANJA)
        val texto = if (conFirma) "Pagada · N.º ${p.numero}\n${Formato.fechaHora(p.pagadoEn)} · ${p.porNombre.split(" ").take(2).joinToString(" ")}"
        else "Pagada · N.º ${p.numero} · ${Formato.fecha(p.pagadoEn.toLocalDate()).substring(0, 5)}"
        return c(texto, tono = Tono.VERDE)
    }

    private fun jerarquia(cabecera: String, grupos: List<Desglose>, total: Long): Bloque.Tabla {
        val filas = mutableListOf<FilaTabla>()
        grupos.forEach { g ->
            filas += fila(b(g.nombre), b(Formato.horas(g.horas)), b(Formato.colones(g.total)), b(ResumenPlanilla.porcentaje(g.total, total)), estilo = EstiloFila.GRUPO)
            g.hijos.forEach { h ->
                filas += fila(c("    ${h.nombre}"), c(Formato.horas(h.horas)), c(Formato.colones(h.total)), c(ResumenPlanilla.porcentaje(h.total, total)), estilo = EstiloFila.HIJO)
            }
        }
        filas += fila(b("Total"), b(Formato.horas(grupos.fold(BigDecimal.ZERO) { s, g -> s + g.horas })), b(Formato.colones(total)), b("100 %"), estilo = EstiloFila.TOTAL)
        return Bloque.Tabla(listOf(Columna(cabecera, .52f), Columna("Horas", .14f, true), Columna("Costo", .18f, true), Columna("% del total", .16f, true)), filas, zebra = false)
    }

    private fun rango(desde: LocalDate, hasta: LocalDate) = if (desde == hasta) Formato.fecha(desde) else "${Formato.fecha(desde)} al ${Formato.fecha(hasta)}"

    // ───────── 1. Informe general de planilla (RF-79) ─────────

    fun informeGeneral(
        jornadas: List<DatoJornada>, labores: List<DatoLabor>, pagos: List<DatoPago>,
        desde: LocalDate, hasta: LocalDate, filtros: String, tarifas: String, anexo: Boolean, e: Emision,
    ): DocumentoPdf {
        val r = ResumenPlanilla(jornadas, labores)
        val bl = mutableListOf<Bloque>()
        bl += Bloque.Titulo("Resumen")
        bl += Bloque.Cifras(listOf(
            Cifra("Trabajadores", r.porTrabajador.size.toString()),
            Cifra("Jornadas (días-peón)", jornadas.size.toString()),
            Cifra("Días con trabajo", r.diasConTrabajo.toString()),
            Cifra("Horas (extra)", "${Formato.horas(r.horas)} (${Formato.horas(r.horasExtra)})"),
            Cifra("Total de mano de obra", Formato.colones(r.total)),
            Cifra("Pagado", Formato.colones(r.pagado)),
            Cifra("Pendiente de pago", Formato.colones(r.pendiente), alerta = r.pendiente > 0),
            Cifra("Promedio por jornada", Formato.colones(r.promedioJornada)),
        ), 4)
        if (jornadas.isEmpty()) {
            bl += Bloque.Parrafo("No hay jornadas con estos filtros.")
        } else {
            val sems = ResumenPlanilla.semanas(desde, hasta)
            if (sems.size > 1) {
                val filas = sems.map { s ->
                    val x = jornadas.filter { s.contiene(it.fecha) }
                    val p = x.filter { !it.pagada }.sumOf { it.total }
                    fila(c(s.corta), c(x.map { it.fecha }.distinct().size), c(x.size), c(Formato.horas(x.fold(BigDecimal.ZERO) { a, j -> a + j.horas })),
                        c(Formato.colones(x.sumOf { it.total })), c(Formato.colones(x.sumOf { it.total } - p)), c(Formato.colones(p)))
                } + fila(b("Total"), b(r.diasConTrabajo), b(jornadas.size), b(Formato.horas(r.horas)), b(Formato.colones(r.total)), b(Formato.colones(r.pagado)),
                    b(Formato.colones(r.pendiente)), estilo = EstiloFila.TOTAL)
                bl += Bloque.Titulo("Gasto por semana", "Semanas de lunes a domingo, recortadas al periodo.")
                bl += Bloque.Tabla(listOf(Columna("Semana", .17f), Columna("Días", .09f, true), Columna("Jornadas", .11f, true), Columna("Horas", .12f, true),
                    Columna("Total", .17f, true), Columna("Pagado", .17f, true), Columna("Pendiente", .17f, true)), filas)
                if (sems.size <= 6) {
                    val a = (1f - .25f - .13f - .12f) / sems.size
                    val filasTs = r.porTrabajador.map { t ->
                        val x = jornadas.filter { it.trabajadorId == t.trabajadorId }
                        FilaTabla(listOf(c(t.nombre)) + sems.map { s -> x.filter { s.contiene(it.fecha) }.let { y -> c(if (y.isEmpty()) "—" else Formato.colones(y.sumOf { it.total })) } } +
                            listOf(b(Formato.colones(t.total)), c(Formato.colones(t.pendiente))))
                    } + FilaTabla(listOf(b("Total")) + sems.map { s -> b(Formato.colones(jornadas.filter { s.contiene(it.fecha) }.sumOf { it.total })) } +
                        listOf(b(Formato.colones(r.total)), b(Formato.colones(r.pendiente))), EstiloFila.TOTAL)
                    bl += Bloque.Titulo("Gasto por trabajador y semana", "Lo que ganó cada trabajador en cada semana; «—» = no trabajó esa semana.")
                    bl += Bloque.Tabla(listOf(Columna("Trabajador", .25f)) + sems.map { Columna(it.corta, a, true) } +
                        listOf(Columna("Total", .13f, true), Columna("Pendiente", .12f, true)), filasTs)
                }
            }
            val filasT = r.porTrabajador.map { t ->
                fila(c(t.nombre), c(t.dias), c(t.duras), c(Formato.horas(t.horas)), c(Formato.horas(t.extra)), c(Formato.colones(t.promedioDia)),
                    c(Formato.colones(t.total)), c(Formato.colones(t.pagado)), c(Formato.colones(t.pendiente), tono = if (t.pendiente > 0) Tono.NARANJA else Tono.NORMAL))
            } + fila(b("Total"), b(jornadas.size), b(r.duras), b(Formato.horas(r.horas)), b(Formato.horas(r.horasExtra)), b(Formato.colones(r.promedioJornada)),
                b(Formato.colones(r.total)), b(Formato.colones(r.pagado)), b(Formato.colones(r.pendiente)), estilo = EstiloFila.TOTAL)
            bl += Bloque.Titulo("Por trabajador")
            bl += Bloque.Tabla(listOf(Columna("Trabajador", .22f), Columna("Días", .065f, true), Columna("Duras", .075f, true), Columna("Horas", .09f, true),
                Columna("Extra", .075f, true), Columna("Prom./día", .11f, true), Columna("Total", .125f, true), Columna("Pagado", .125f, true),
                Columna("Pendiente", .115f, true)), filasT)
            bl += Bloque.Titulo("Costo por cultivo y lote", "El total de cada jornada se reparte entre sus labores según las horas.")
            bl += jerarquia("Cultivo / lote", r.porCultivo, r.total)
            bl += Bloque.Titulo("Costo por grupo de actividades")
            bl += jerarquia("Grupo / actividad", r.porGrupo, r.total)
        }
        if (pagos.isNotEmpty()) {
            val ordenados = pagos.sortedBy { it.numero }
            val filas = ordenados.map { p ->
                fila(c("N.º ${p.numero}"), c(p.trabajador), c(rango(p.desde, p.hasta)),
                    c(Formato.colones(p.total), tono = if (p.vigente) Tono.NORMAL else Tono.GRIS),
                    c(Formato.fechaHora(p.pagadoEn)), c(if (p.vigente) p.firma else "${p.firma}\nANULADO el ${Formato.fecha(p.anuladoEn!!.toLocalDate())}",
                        tono = if (p.vigente) Tono.NORMAL else Tono.NARANJA))
            } + fila(c(""), b("${ordenados.count { it.vigente }} pagos vigentes"), c(""), b(Formato.colones(ordenados.filter { it.vigente }.sumOf { it.total })), c(""), c(""),
                estilo = EstiloFila.TOTAL)
            bl += Bloque.Titulo("Pagos ejecutados en el periodo", "Cada pago queda guardado y no se puede borrar; si se anuló, aparece marcado.")
            bl += Bloque.Tabla(listOf(Columna("Pago", .08f), Columna("Trabajador", .23f), Columna("Días pagados", .18f), Columna("Total", .11f, true),
                Columna("Pagado el", .16f), Columna("Firmado por", .24f)), filas)
        }
        if (anexo && jornadas.isNotEmpty()) {
            bl += Bloque.SaltoPagina
            bl += Bloque.Titulo("Anexo: detalle de jornadas por trabajador", "Una fila por día trabajado.")
            r.porTrabajador.forEach { t ->
                val x = jornadas.filter { it.trabajadorId == t.trabajadorId }.sortedBy { it.fecha }
                bl += Bloque.Subtitulo(t.nombre)
                bl += Bloque.Tabla(listOf(Columna("Fecha", .1f), Columna("Jornada", .13f), Columna("Lo que se hizo", .45f), Columna("Total", .11f, true), Columna("Estado", .21f)),
                    x.map { j -> fila(c(diaCorto(j.fecha)), c(jornadaCorta(j.tipo, j.horas)), c(j.descripcion), c(Formato.colones(j.total)), estadoCelda(j)) } +
                        fila(c(""), b("${x.size} ${if (x.size == 1) "día" else "días"}"), c(""), b(Formato.colones(t.total)),
                            c("Pendiente ${Formato.colones(t.pendiente)}", tono = if (t.pendiente > 0) Tono.NARANJA else Tono.VERDE), estilo = EstiloFila.TOTAL))
            }
        }
        return DocumentoPdf(e.sociedad, "Informe general de planilla", rango(desde, hasta), "$filtros · $tarifas · Cifras con los totales redondeados de cada jornada.",
            e.pie, "Informe general - $desde al $hasta.pdf", bl)
    }

    // ───────── 2. Estado de cuenta de un trabajador (RF-83) ─────────

    fun estadoDeCuenta(
        trabajador: String, jornadas: List<DatoJornada>, labores: List<DatoLabor>, pagos: List<DatoPago>,
        desde: LocalDate, hasta: LocalDate, e: Emision,
    ): DocumentoPdf {
        val r = ResumenPlanilla(jornadas, labores)
        val bl = mutableListOf<Bloque>()
        bl += Bloque.Titulo("Resumen")
        bl += Bloque.Cifras(listOf(
            Cifra("Días trabajados", jornadas.size.toString()),
            Cifra("Horas (extra)", "${Formato.horas(r.horas)} (${Formato.horas(r.horasExtra)})"),
            Cifra("Jornadas duras", r.duras.toString()),
            Cifra("Ganado en el periodo", Formato.colones(r.total)),
            Cifra("Pagado", Formato.colones(r.pagado)),
            Cifra("Se le debe", Formato.colones(r.pendiente), alerta = r.pendiente > 0),
        ), 3)
        if (jornadas.isEmpty()) bl += Bloque.Parrafo("No hay jornadas en este periodo.")
        else bl += Bloque.Titulo("Semana por semana", "Cada día trabajado con su monto y cómo se pagó. Sirve para responder un reclamo.")
        semanasDe(jornadas, desde, hasta).forEach { (s, x) ->
            val t = x.sumOf { it.total }
            val p = x.filter { !it.pagada }.sumOf { it.total }
            bl += Bloque.Subtitulo(s.larga)
            bl += Bloque.Tabla(listOf(Columna("Día", .1f), Columna("Jornada", .13f), Columna("Lo que se hizo", .41f), Columna("Monto", .1f, true), Columna("Estado", .26f)),
                x.map { j -> fila(c(diaCorto(j.fecha)), c(jornadaCorta(j.tipo, j.horas)), c(j.descripcion), c(Formato.colones(j.total)), estadoCelda(j, conFirma = true)) } +
                    fila(c(""), b("${x.size} ${if (x.size == 1) "día" else "días"}"), b("Pagado ${Formato.colones(t - p)} · pendiente ${Formato.colones(p)}"),
                        b(Formato.colones(t)), c(""), estilo = EstiloFila.TOTAL))
        }
        if (pagos.isNotEmpty()) {
            val ordenados = pagos.sortedBy { it.numero }
            bl += Bloque.Titulo("Pagos recibidos")
            bl += Bloque.Tabla(listOf(Columna("Pago", .09f), Columna("Días pagados", .2f), Columna("Días", .07f, true), Columna("Total", .13f, true),
                Columna("Pagado el", .21f), Columna("Firmado por", .3f)),
                ordenados.map { p ->
                    fila(c("N.º ${p.numero}"), c(rango(p.desde, p.hasta)), c(p.dias), c(Formato.colones(p.total), tono = if (p.vigente) Tono.NORMAL else Tono.GRIS),
                        c(Formato.fechaHora(p.pagadoEn)), c(if (p.vigente) p.firma else "${p.firma}\nANULADO el ${Formato.fecha(p.anuladoEn!!.toLocalDate())}",
                            tono = if (p.vigente) Tono.NORMAL else Tono.NARANJA))
                } + fila(c(""), b("Total pagado"), c(""), b(Formato.colones(ordenados.filter { it.vigente }.sumOf { it.total })), c(""), c(""), estilo = EstiloFila.TOTAL))
        }
        if (jornadas.isNotEmpty()) {
            bl += Bloque.Titulo("Dónde trabajó")
            bl += jerarquia("Cultivo / lote", r.porCultivo, r.total)
        }
        return DocumentoPdf(e.sociedad, "Estado de cuenta · $trabajador", rango(desde, hasta),
            "Trabajador: $trabajador · Los pagos no se borran; si uno se anula, aparece marcado.", e.pie,
            "Estado de cuenta - $trabajador - $desde al $hasta.pdf", bl)
    }

    /** Semanas (lunes a domingo) que tienen jornadas, con sus jornadas en orden de fecha (RF-83). */
    fun semanasDe(jornadas: List<DatoJornada>, desde: LocalDate, hasta: LocalDate): List<Pair<Semana, List<DatoJornada>>> =
        ResumenPlanilla.semanas(desde, hasta).mapNotNull { s -> jornadas.filter { s.contiene(it.fecha) }.sortedBy { it.fecha }.takeIf { it.isNotEmpty() }?.let { s to it } }

    // ───────── 3. Comprobante de pago (RF-61, RF-81) ─────────

    fun comprobante(comp: Comprobante, e: Emision): DocumentoPdf {
        val bl = mutableListOf<Bloque>()
        val p = comp.pago
        bl += Bloque.Destinatario(comp.trabajador, comp.diasTexto, comp.sello,
            when { p == null -> Tono.NARANJA; !p.vigente -> Tono.NARANJA; else -> Tono.VERDE })
        bl += Bloque.Tabla(listOf(Columna("Fecha", .21f), Columna("Jornada", .15f), Columna("Lo que se hizo", .49f), Columna("Monto", .15f, true)),
            comp.lineas.map { l -> fila(c(dia(l.fecha)), c(jornadaCorta(l.tipo, l.horas)), c(l.descripcion), c(Formato.colones(l.monto))) } +
                fila(c(""), b("${comp.dias} ${if (comp.dias == 1) "día" else "días"} · ${Formato.horas(comp.horas)}"),
                    b(if (p == null) "Total a pagar" else "Total pagado"), b(Formato.colones(comp.total)), estilo = EstiloFila.TOTAL))
        comp.firma?.let { bl += Bloque.Parrafo(it, negrita = true) }
        if (p != null && !p.vigente) bl += Bloque.Parrafo("Anulado el ${Formato.fechaHora(p.anuladoEn!!)} por ${p.anuladoPor}. Motivo: ${p.motivo ?: "—"}.", negrita = true)
        bl += Bloque.Parrafo(
            (if (p == null) "Pendiente de pago. " else "Firmado con la contraseña de su cuenta en Planilla de Campo. ") +
                "Cada jornada se calculó y redondeó por separado; el total es la suma." +
                (if (p == null) "" else " Este pago queda registrado y no se puede borrar."), pequeno = true)
        val linea = if (p == null) "Comprobante emitido el ${Formato.fechaHora(e.fechaHora)} · todavía no se ha pagado."
        else "Pago N.º ${p.numero} · ${comp.sociedad} · el trabajador recibe este comprobante por WhatsApp (imagen o PDF)."
        val archivo = if (p == null) "Comprobante pendiente - ${comp.trabajador}.pdf" else "Comprobante de pago N.º ${p.numero} - ${comp.trabajador}.pdf"
        return DocumentoPdf(comp.sociedad, comp.titulo, comp.diasTexto, linea, "${comp.sociedad} · Planilla de Campo 2.0 · ${e.celular}", archivo, bl)
    }

    // ───────── Informe breve en texto (RF-45) ─────────

    fun textoBreve(sociedad: String, jornadas: List<DatoJornada>, desde: LocalDate, hasta: LocalDate): String {
        val r = ResumenPlanilla(jornadas, emptyList())
        return buildString {
            appendLine("$sociedad · Informe de planilla")
            appendLine("${rango(desde, hasta)} · ${jornadas.size} ${if (jornadas.size == 1) "jornada" else "jornadas"}")
            appendLine("Total ${Formato.colones(r.total)} · Pagado ${Formato.colones(r.pagado)} · Pendiente ${Formato.colones(r.pendiente)}")
            r.porTrabajador.forEach { t ->
                appendLine("• ${t.nombre}: ${t.dias} ${if (t.dias == 1) "día" else "días"} · ${Formato.colones(t.total)}" +
                    if (t.pendiente > 0) " · debe ${Formato.colones(t.pendiente)}" else " · al día")
            }
        }.trimEnd()
    }
}
