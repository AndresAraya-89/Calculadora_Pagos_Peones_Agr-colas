package com.finca.pagopeones.ui

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.finca.pagopeones.EditorJornada
import com.finca.pagopeones.Pantalla
import com.finca.pagopeones.PlanillaViewModel
import com.finca.pagopeones.core.Busqueda
import com.finca.pagopeones.core.FiltroPago
import com.finca.pagopeones.core.Formato
import com.finca.pagopeones.core.Horas
import com.finca.pagopeones.core.Labor
import com.finca.pagopeones.core.ModoRedondeo
import com.finca.pagopeones.core.Periodo
import com.finca.pagopeones.core.Tarifa
import com.finca.pagopeones.core.TipoJornada
import com.finca.pagopeones.core.TipoPeriodo
import com.finca.pagopeones.data.Actividad
import com.finca.pagopeones.data.Archivos
import com.finca.pagopeones.data.JornadaDetalle
import com.finca.pagopeones.data.JornadaResumen
import com.finca.pagopeones.data.Lote
import java.math.BigDecimal

/** Mensaje de la acción anterior («Jornada N.º 15 guardada»); se muestra una vez. */
@Composable
fun MensajePendiente(vm: PlanillaViewModel) {
    val m = vm.mensaje ?: return
    Aviso(m, advertencia = false)
    LaunchedEffect(m) { kotlinx.coroutines.delay(6_000); if (vm.mensaje == m) vm.mensaje = null }
}

// ───────────────────────── Inicio (RF-01, RF-02) ─────────────────────────

@Composable
fun PantallaInicio(vm: PlanillaViewModel) {
    val u = vm.sesion ?: return
    val p = vm.planilla
    val hoy = vm.hoy()
    val deHoy = remember(vm.version) { p.jornadas(Periodo.de(TipoPeriodo.HOY, hoy)) }
    val ultimas = remember(vm.version) { p.ultimasJornadas(3) }
    val sociedad = remember(vm.version) { p.dispositivo().sociedad }
    PantallaBase("Hola, ${u.nombre}", null, "Planilla de Campo · $sociedad",
        abajo = { BotonPrincipal("Nueva jornada", vm::nuevaJornada) }) {
        MensajePendiente(vm)
        Tarjeta {
            Text("Hoy, ${Formato.fechaConDia(hoy)}", fontSize = 15.sp, color = TintaSuave)
            Text("${deHoy.size} ${if (deHoy.size == 1) "jornada" else "jornadas"} · ${Formato.colones(deHoy.sumOf { it.total })}",
                fontSize = 22.sp, fontWeight = FontWeight.Bold, color = VerdeOscuro)
        }
        val accesos = listOf(
            "Jornadas" to Pantalla.JORNADAS, "Pagos" to Pantalla.PAGOS,
            "Informes" to Pantalla.INFORMES, "Trabajadores" to Pantalla.TRABAJADORES,
            "Cultivos y lotes" to Pantalla.CULTIVOS, "Tarifas" to Pantalla.TARIFAS,
            "Administración" to Pantalla.ADMINISTRACION, "Ayuda" to Pantalla.AYUDA,
            "Mi cuenta" to Pantalla.MI_CUENTA,
        )
        accesos.chunked(2).forEach { fila ->
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                fila.forEach { (texto, destino) -> BotonSecundario(texto, { vm.ir(destino) }, Modifier.weight(1f)) }
                if (fila.size == 1) Column(Modifier.weight(1f)) {}
            }
        }
        Titulo("Últimas jornadas")
        if (ultimas.isEmpty()) TextoSuave("Todavía no hay jornadas. Toque «Nueva jornada» para registrar la primera.")
        ultimas.forEach { j -> FilaJornada(j) { vm.abrirJornada(j.id) } }
    }
}

@Composable
fun FilaJornada(j: JornadaResumen, onClick: () -> Unit) {
    Tarjeta(onClick = onClick, color = Blanco, borde = true) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(j.trabajador, fontSize = 16.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(Formato.colones(j.total), fontSize = 17.sp, fontWeight = FontWeight.Bold, color = Verde)
        }
        TextoSuave("N.º ${j.id} · ${Formato.fechaConDia(j.fecha)} · ${j.tipo.nombre} · ${Formato.horas(j.horas)}")
        Text(j.descripcion, fontSize = 14.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
        if (j.pagada) Etiqueta("Pagada · N.º ${j.pagoNumero}") else Etiqueta("Pendiente", Ambar, AmbarClaro)
    }
}

// ───────────────────────── Nueva jornada / corrección (Módulo 2) ─────────────────────────

/** Para elegir una labor: primero el lote (si no se sabe) y luego la actividad. */
private data class Seleccion(val lote: Lote?)

@Composable
fun PantallaEditarJornada(vm: PlanillaViewModel) {
    val e = vm.editor ?: return
    val p = vm.planilla
    val hoy = vm.hoy()
    val lotes = remember(vm.version) { p.lotes(soloUtiles = true) }
    var verTrabajadores by remember { mutableStateOf(false) }
    var verFecha by remember { mutableStateOf(false) }
    var seleccion by remember { mutableStateOf<Seleccion?>(null) }
    var error by remember { mutableStateOf<String?>(null) }

    val resultado = e.resultado
    val montos = e.montos
    val errores = e.errores
    PantallaBase(
        if (e.id == null) "Nueva jornada" else "Corregir jornada N.º ${e.id}", vm::atras,
        if (e.id == null) null else "Se recalcula con su tarifa original N.º ${e.tarifa.numero}",
        abajo = {
            FranjaTotal("Total a pagar", Formato.colones(resultado.total), notaRedondeo(e.tarifa.tarifa))
            if (errores.isNotEmpty()) TextoSuave(errores.first())
            error?.let { Aviso(it) }
            BotonPrincipal(if (e.id == null) "Guardar jornada" else "Guardar corrección", { error = vm.guardarJornada() }, enabled = errores.isEmpty())
        },
    ) {
        // Fecha (RF-03)
        Tarjeta {
            val esHoy = e.fecha == hoy
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    TextoSuave("Fecha")
                    Text(if (esHoy) "Hoy, ${Formato.fechaConDia(e.fecha)}" else "${Formato.fechaConDia(e.fecha).replaceFirstChar { it.uppercase() }} (día anterior)",
                        fontSize = 17.sp, fontWeight = FontWeight.Bold, color = if (esHoy) Tinta else Ambar)
                }
                TextButton(onClick = { verFecha = true }) { Text("Cambiar fecha", fontSize = 15.sp) }
            }
        }
        // Trabajador (RF-04)
        Tarjeta(onClick = { verTrabajadores = true }) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    TextoSuave("Trabajador")
                    Text(e.trabajador?.nombreCompleto ?: "Elegir trabajador", fontSize = 17.sp, fontWeight = FontWeight.Bold,
                        color = if (e.trabajador == null) Verde else Tinta)
                }
                if (e.trabajador != null) Text("Cambiar", color = Verde, fontWeight = FontWeight.SemiBold)
            }
        }
        // Tipo (RF-05)
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            TipoJornada.entries.forEach { t -> BotonOpcion(t.nombre, e.tipo == t, { e.tipo = t }, Modifier.weight(1f)) }
        }
        // Horas del día (RF-56)
        Tarjeta {
            TextoSuave("Horas del día")
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Contador(Formato.horas(e.horas), { e.cambiarHorasDia(Horas.MEDIA.negate()) }, { e.cambiarHorasDia(Horas.MEDIA) }, grande = true,
                    puedeMenos = e.horas > Horas.MEDIA, puedeMas = e.horas < Horas.MAXIMO)
                val base = e.tarifa.tarifa.horasBase
                BotonOpcion(Formato.horas(base), e.horas.compareTo(base) == 0, { e.horas = base })
            }
            val c = e.cuadre
            Text(c.texto, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = if (c.cuadra && e.labores.isNotEmpty()) Verde else Ambar)
        }
        // Labores agrupadas por lote (RF-57)
        Titulo("Labores")
        if (lotes.isEmpty()) {
            Aviso("Todavía no hay lotes. Cree los lotes de la finca (Ñame 1, Camote 1…) en Cultivos y lotes.")
            BotonSecundario("Ir a Cultivos y lotes", { vm.ir(Pantalla.CULTIVOS) })
        }
        val indices = e.labores.indices.groupBy { e.labores[it].loteId }
        indices.forEach { (loteId, ids) ->
            val horasLote = ids.fold(BigDecimal.ZERO) { s, i -> s + e.labores[i].horas }
            val montoLote = montos?.let { m -> ids.sumOf { m[it] } }
            Tarjeta(borde = true, color = Blanco) {
                Text("${e.labores[ids[0]].loteNombre} · ${Formato.horas(horasLote)}" + (montoLote?.let { " · ${Formato.colones(it)}" } ?: ""),
                    fontSize = 17.sp, fontWeight = FontWeight.Bold, color = VerdeOscuro)
                ids.forEach { i ->
                    val l = e.labores[i]
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(l.actividadNombre, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                            montos?.let { TextoSuave(Formato.colones(it[i])) }
                        }
                        Contador(Formato.horas(l.horas), { e.cambiarHorasLabor(i, Horas.MEDIA.negate()) }, { e.cambiarHorasLabor(i, Horas.MEDIA) },
                            puedeMenos = l.horas > Horas.MEDIA)
                        IconButton(onClick = { e.quitar(i) }) { Icon(Icons.Filled.Close, contentDescription = "Quitar ${l.actividadNombre}", tint = Rojo) }
                    }
                }
                TextButton(onClick = { seleccion = Seleccion(lotes.firstOrNull { it.id == loteId } ?: p.lotes().first { it.id == loteId }) }) {
                    Text("+ Actividad en ${e.labores[ids[0]].loteNombre}", fontSize = 15.sp)
                }
            }
        }
        if (lotes.isNotEmpty()) BotonSecundario(if (e.labores.isEmpty()) "+ Agregar lote y actividad" else "+ Agregar otro lote", { seleccion = Seleccion(null) })
        // Descripción automática (RF-58)
        if (e.labores.isNotEmpty()) {
            Tarjeta {
                TextoSuave("Descripción del día (se arma sola)")
                Text(com.finca.pagopeones.core.Jornada.descripcion(e.labores), fontSize = 15.sp)
            }
        }
        // Desglose en vivo (RF-12)
        Tarjeta {
            val t = e.tarifa.tarifa
            val precioExtra = if (e.tipo == TipoJornada.NORMAL) t.extraNormal else t.extraDura
            FilaDato("Horas base: ${Formato.horas(resultado.horasBase)} × ${Formato.colones(t.precioHora)}", Formato.colones(resultado.montoHoras))
            if (resultado.horasExtra.signum() > 0) FilaDato("Horas extra: ${Formato.horas(resultado.horasExtra)} × ${Formato.colones(precioExtra)}", Formato.colones(resultado.montoExtra))
            if (e.tipo == TipoJornada.DURA) FilaDato("Reconocimiento jornada dura", Formato.colones(resultado.reconocimiento))
            Separador()
            FilaDato("Subtotal", Formato.colones(resultado.subtotal), fuerte = true)
        }
        // Nota (RF-14)
        Campo(e.nota, { if (it.length <= 200) e.nota = it }, "Nota adicional (opcional)", lineas = 2, ayuda = "${e.nota.length}/200 · Ej. «Llovió en la tarde»")
    }

    if (verFecha) DialogoFecha(e.fecha, hoy, { vm.elegirFecha(it) }, { verFecha = false })
    if (verTrabajadores) DialogoTrabajador(vm, onCerrar = { verTrabajadores = false })
    seleccion?.let { s -> DialogoLabor(vm, e, s.lote, lotes, onCerrar = { seleccion = null }) }
    vm.conflicto?.let { id ->
        DialogoConfirmar(
            "Ya tiene una jornada ese día",
            "${e.trabajador?.nombreCompleto} ya tiene una jornada el ${Formato.fecha(e.fecha)} (N.º $id). Un trabajador tiene una sola jornada por día. ¿Desea abrirla para agregarle labores?",
            "Abrir la jornada", vm::abrirConflicto, vm::descartarConflicto,
        )
    }
}

private fun notaRedondeo(t: Tarifa): String = if (!t.redondeoActivo) "Sin redondeo: se paga al colón" else when (t.modoRedondeo) {
    ModoRedondeo.MAS_CERCANO -> "Total redondeado al más cercano a ${Formato.colones(t.unidadRedondeo.toLong())}"
    ModoRedondeo.ARRIBA -> "Total redondeado hacia arriba a ${Formato.colones(t.unidadRedondeo.toLong())}"
    ModoRedondeo.ABAJO -> "Total redondeado hacia abajo a ${Formato.colones(t.unidadRedondeo.toLong())}"
}

/** Lista de trabajadores activos con búsqueda (RF-04, RN-28). */
@Composable
private fun DialogoTrabajador(vm: PlanillaViewModel, onCerrar: () -> Unit) {
    val todos = remember(vm.version) { vm.planilla.trabajadores() }
    var buscado by remember { mutableStateOf("") }
    val lista = if (buscado.isBlank()) todos else todos.filter { Busqueda.coincide(buscado, it.nombreCompleto) }
    DialogoLista(
        "Trabajador", lista, { it.nombreCompleto }, { vm.elegirTrabajador(it); onCerrar() }, onCerrar,
        encabezado = {
            if (todos.isEmpty()) Aviso("No hay trabajadores activos.")
            else Campo(buscado, { buscado = it }, "Buscar por nombre")
        },
        pie = { BotonSecundario("+ Registrar trabajador", { onCerrar(); vm.editarTrabajador(null) }) },
    )
}

/** Elegir el lote (agrupado por cultivo) y la actividad (por grupo, RF-78), con «+ Nueva actividad». */
@Composable
private fun DialogoLabor(vm: PlanillaViewModel, e: EditorJornada, loteInicial: Lote?, lotes: List<Lote>, onCerrar: () -> Unit) {
    var lote by remember { mutableStateOf(loteInicial) }
    var nueva by remember { mutableStateOf(false) }
    val l = lote
    if (l == null) {
        DialogoLista("¿En qué lote?", lotes, { it.nombre }, { lote = it }, onCerrar, subtexto = { it.cultivoNombre })
        return
    }
    if (nueva) {
        DialogoNuevaActividad(vm, l.cultivoId, l.cultivoNombre, onCreada = { a ->
            e.agregar(Labor(l.id, l.nombre, a.id, a.nombre, e.horasSugeridas()))
            onCerrar()
        }, onCerrar = { nueva = false })
        return
    }
    val yaEnLote = e.labores.filter { it.loteId == l.id }.map { it.actividadId }.toSet()
    val actividades = remember(vm.version, l.cultivoId) { vm.planilla.actividadesDe(l.cultivoId) }.filter { it.id !in yaEnLote }
    DialogoLista(
        "Actividad en ${l.nombre}", actividades, { it.nombre },
        { a -> e.agregar(Labor(l.id, l.nombre, a.id, a.nombre, e.horasSugeridas())); onCerrar() }, onCerrar,
        subtexto = { a -> a.grupoNombre },
        encabezado = { TextoSuave("Se agrega con ${Formato.horas(e.horasSugeridas())}; después puede cambiar las horas.") },
        pie = { BotonSecundario("+ Nueva actividad", { nueva = true }) },
    )
}

/** Crear una actividad en el momento (RF-78): nombre, grupo y si es general o solo de este cultivo. */
@Composable
fun DialogoNuevaActividad(vm: PlanillaViewModel, cultivoId: Long?, cultivoNombre: String?, onCreada: (Actividad) -> Unit, onCerrar: () -> Unit) {
    val grupos = remember { vm.planilla.grupos() }
    val cultivos = remember { vm.planilla.cultivos() }
    var nombre by remember { mutableStateOf("") }
    var grupo by remember { mutableStateOf(grupos.first().id) }
    var general by remember { mutableStateOf(cultivoId == null) }
    var marcados by remember { mutableStateOf(listOfNotNull(cultivoId).toSet()) }
    var error by remember { mutableStateOf<String?>(null) }
    AlertDialog(
        onDismissRequest = onCerrar,
        title = { Text("Nueva actividad") },
        text = {
            Column(Modifier.heightIn(max = 520.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Campo(nombre, { nombre = it; error = null }, "Nombre (ej. Deshijar)")
                TextoSuave("Grupo")
                grupos.forEach { g ->
                    Row(verticalAlignment = Alignment.CenterVertically) { RadioButton(grupo == g.id, { grupo = g.id }); Text(g.nombre) }
                }
                TextoSuave("¿Para qué cultivos?")
                Row(verticalAlignment = Alignment.CenterVertically) { RadioButton(general, { general = true }); Text("Todos (general)") }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(!general, { general = false }); Text(if (cultivoNombre != null) "Solo algunos (ej. solo $cultivoNombre)" else "Solo algunos")
                }
                if (!general) cultivos.forEach { c ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(c.id in marcados, { marcados = if (it) marcados + c.id else marcados - c.id }); Text(c.nombre)
                    }
                }
                error?.let { Aviso(it) }
            }
        },
        confirmButton = {
            Button(onClick = {
                val (id, err) = vm.crearActividad(nombre, grupo, general, marcados.toList())
                error = err
                if (id != null) onCreada(vm.planilla.actividades().first { it.id == id })
            }, enabled = nombre.isNotBlank()) { Text("Crear") }
        },
        dismissButton = { TextButton(onClick = onCerrar) { Text("No, volver") } },
    )
}

// ───────────────────────── Historial (Módulo 3) ─────────────────────────

@Composable
fun PantallaJornadas(vm: PlanillaViewModel) {
    val p = vm.planilla
    val hoy = vm.hoy()
    val trabajadores = remember(vm.version) { p.trabajadores(incluirInactivos = true) }
    val todas = remember(vm.version, vm.periodo, vm.trabajadorFiltro) { p.jornadas(vm.periodo, vm.trabajadorFiltro) }
    val lista = when (vm.filtroEstado) {
        FiltroPago.TODAS -> todas
        FiltroPago.PENDIENTES -> todas.filter { !it.pagada }
        FiltroPago.PAGADAS -> todas.filter { it.pagada }
    }
    var buscado by remember { mutableStateOf("") }
    val deudas = remember(vm.version, buscado, vm.periodo) { if (buscado.isBlank()) emptyList() else p.deudas(buscado, vm.periodo) }
    PantallaBase("Jornadas", vm::atras, abajo = { BotonPrincipal("Nueva jornada", vm::nuevaJornada) }) {
        MensajePendiente(vm)
        // «¿Cuánto se le debe a…?» (RF-64, RN-28)
        Campo(buscado, { buscado = it }, "¿Cuánto se le debe a…?", ayuda = if (buscado.isBlank()) "Escriba el nombre; se busca en el periodo elegido" else null)
        deudas.forEach { d ->
            Tarjeta(onClick = { buscado = ""; vm.abrirComprobantePendiente(d.trabajador.id, vm.periodo) }) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(d.trabajador.nombreCompleto, fontSize = 16.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    Text(Formato.colones(d.total), fontSize = 17.sp, fontWeight = FontWeight.Bold, color = if (d.total > 0) Ambar else Verde)
                }
                TextoSuave(if (d.dias == 0) "Al día en este periodo" + (if (!d.trabajador.activo) " · inactivo" else "")
                    else "${d.dias} ${if (d.dias == 1) "día pendiente" else "días pendientes"} · ${Formato.horas(d.horas)} · toque para ver el comprobante")
            }
        }
        if (buscado.isNotBlank() && deudas.isEmpty()) TextoSuave("No hay trabajadores con ese nombre.")
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            SelectorPeriodo(vm.periodo, hoy, { vm.periodo = it }, Modifier.weight(1f))
            SelectorTrabajador(trabajadores, vm.trabajadorFiltro, { vm.trabajadorFiltro = it }, Modifier.weight(1f))
        }
        TextoSuave(vm.periodo.texto)
        // Estado de pago (RF-65)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            FiltroPago.entries.forEach { f -> BotonOpcion(f.nombre, vm.filtroEstado == f, { vm.filtroEstado = f }, Modifier.weight(1f)) }
        }
        val pendiente = todas.filter { !it.pagada }.sumOf { it.total }
        Tarjeta {
            Text("${lista.size} ${if (lista.size == 1) "jornada" else "jornadas"} · ${Formato.horas(lista.fold(BigDecimal.ZERO) { s, j -> s + j.horas })}",
                fontSize = 15.sp, color = TintaSuave)
            FilaDato("Total", Formato.colones(lista.sumOf { it.total }), fuerte = true)
            FilaDato("Pendiente de pago", Formato.colones(pendiente))
        }
        val t = vm.trabajadorFiltro
        if (t != null && pendiente > 0) BotonSecundario("Comprobante de lo pendiente", { vm.abrirComprobantePendiente(t, vm.periodo) })
        if (lista.isEmpty()) TextoSuave("No hay jornadas en este periodo.")
        lista.forEach { j -> FilaJornada(j) { vm.abrirJornada(j.id) } }
    }
}

// ───────────────────────── Detalle de una jornada ─────────────────────────

@Composable
fun PantallaJornada(vm: PlanillaViewModel) {
    val id = vm.jornadaId ?: return
    val j = remember(vm.version, id) { vm.planilla.jornada(id) }
    val contexto = LocalContext.current
    var eliminar by remember { mutableStateOf(false) }
    if (j == null) {
        PantallaBase("Jornada", vm::atras) { TextoSuave("La jornada ya no existe.") }
        return
    }
    val r = j.resumen
    PantallaBase("Jornada N.º ${r.id}", vm::atras, r.trabajador,
        abajo = {
            val texto = textoJornada(j, vm.planilla.dispositivo().sociedad)
            val telefono = remember(vm.version, r.trabajadorId) { vm.planilla.trabajador(r.trabajadorId)?.telefono }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                BotonPrincipal("Compartir", { compartirTexto(contexto, texto) }, modifier = Modifier.weight(1f))
                if (telefono != null) BotonPrincipal("WhatsApp", { Archivos.enviarPorWhatsApp(contexto, telefono, texto) }, modifier = Modifier.weight(1f))
            }
            if (r.pagada) BotonSecundario("Ver comprobante N.º ${r.pagoNumero}", { vm.abrirPagoNumero(r.pagoNumero!!) })
            else BotonSecundario("Comprobante de lo pendiente de ${r.trabajador.substringBefore(' ')}", {
                vm.abrirComprobantePendiente(r.trabajadorId, Periodo.de(TipoPeriodo.SEMANA, r.fecha))
            })
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                BotonSecundario("Corregir", { vm.corregirJornada(r.id) }, Modifier.weight(1f), enabled = !r.pagada)
                BotonSecundario("Eliminar", { eliminar = true }, Modifier.weight(1f), enabled = !r.pagada, color = Rojo)
            }
        }) {
        MensajePendiente(vm)
        if (r.pagada) Aviso("Pagada con el comprobante N.º ${r.pagoNumero}. Para corregirla o eliminarla, primero se anula el pago.", advertencia = false)
        Tarjeta {
            Text(Formato.fechaConDia(r.fecha).replaceFirstChar { it.uppercase() }, fontSize = 17.sp, fontWeight = FontWeight.Bold)
            TextoSuave("${r.tipo.nombre} · ${Formato.horas(r.horas)} · tarifa N.º ${j.tarifa.numero}")
            Text(r.descripcion, fontSize = 15.sp)
            r.nota?.let { Text("Nota: $it", fontSize = 15.sp, color = TintaSuave) }
        }
        Titulo("Labores")
        j.labores.groupBy { it.labor.loteId }.values.forEach { del ->
            Tarjeta(color = Blanco, borde = true) {
                Text("${del[0].labor.loteNombre} (${del[0].cultivoNombre}) · ${Formato.horas(del.fold(BigDecimal.ZERO) { s, l -> s + l.labor.horas })} · ${Formato.colones(del.sumOf { it.monto })}",
                    fontSize = 16.sp, fontWeight = FontWeight.Bold, color = VerdeOscuro)
                del.forEach { FilaDato("${it.labor.actividadNombre} · ${Formato.horas(it.labor.horas)}", Formato.colones(it.monto)) }
            }
        }
        Titulo("Cálculo")
        Tarjeta {
            val t = j.tarifa.tarifa
            val precioExtra = if (r.tipo == TipoJornada.NORMAL) t.extraNormal else t.extraDura
            FilaDato("Horas base: ${Formato.horas(j.resultado.horasBase)} × ${Formato.colones(t.precioHora)}", Formato.colones(j.resultado.montoHoras))
            if (j.resultado.horasExtra.signum() > 0) FilaDato("Horas extra: ${Formato.horas(j.resultado.horasExtra)} × ${Formato.colones(precioExtra)}", Formato.colones(j.resultado.montoExtra))
            if (j.resultado.reconocimiento > 0) FilaDato("Reconocimiento jornada dura", Formato.colones(j.resultado.reconocimiento))
            FilaDato("Subtotal", Formato.colones(j.resultado.subtotal))
            Separador()
            FilaDato("Total a pagar", Formato.colones(r.total), fuerte = true)
        }
        TextoSuave("Registrada por ${j.registradaPor} · ${Formato.fechaHora(j.registradaEn)}")
        j.modificadaEn?.let { TextoSuave("Corregida por ${j.modificadaPor} · ${Formato.fechaHora(it)}") }
    }
    if (eliminar) DialogoContrasena(
        "Eliminar la jornada N.º ${r.id}",
        "Se elimina la jornada de ${r.trabajador} del ${Formato.fecha(r.fecha)} (${Formato.colones(r.total)}). Queda anotado en la bitácora. Confirme con su contraseña.",
        "Eliminar",
        onConfirmar = { clave -> vm.confirmarClave(clave) ?: vm.eliminarJornada(r.id).also { if (it == null) eliminar = false } },
        onCerrar = { eliminar = false },
    )
}

/** Resumen para WhatsApp u otra app (RF-62 en texto). */
fun textoJornada(j: JornadaDetalle, sociedad: String): String = buildString {
    val r = j.resumen
    appendLine("$sociedad · Jornada N.º ${r.id}")
    appendLine(r.trabajador)
    appendLine("${Formato.fechaConDia(r.fecha).replaceFirstChar { it.uppercase() }} · ${r.tipo.nombre} · ${Formato.horas(r.horas)}")
    appendLine(r.descripcion)
    r.nota?.let { appendLine("Nota: $it") }
    append("Total a pagar: ${Formato.colones(r.total)}")
}

/** Menú de compartir de Android (ACTION_SEND), sin librerías ni permisos. */
fun compartirTexto(contexto: Context, texto: String) {
    val envio = Intent(Intent.ACTION_SEND).apply { type = "text/plain"; putExtra(Intent.EXTRA_TEXT, texto) }
    contexto.startActivity(Intent.createChooser(envio, "Compartir"))
}
