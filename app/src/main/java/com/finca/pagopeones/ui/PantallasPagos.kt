package com.finca.pagopeones.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.finca.pagopeones.PlanillaViewModel
import com.finca.pagopeones.VistaComprobante
import com.finca.pagopeones.core.Comprobante
import com.finca.pagopeones.core.Formato
import com.finca.pagopeones.core.Plantillas
import com.finca.pagopeones.core.ResumenPlanilla
import com.finca.pagopeones.data.Archivos
import com.finca.pagopeones.data.ImagenComprobante
import com.finca.pagopeones.data.PdfPlanilla

// ───────────────────────── Comprobante de pago (RF-61 a RF-66, RF-81) ─────────────────────────

@Composable
fun PantallaComprobante(vm: PlanillaViewModel) {
    val vista = vm.comprobante ?: return
    val p = vm.planilla
    val contexto = LocalContext.current
    val hoy = vm.hoy()
    val comp: Comprobante? = remember(vm.version, vista) {
        when (vista) {
            is VistaComprobante.Pendiente -> p.comprobantePendiente(vista.trabajadorId, vista.periodo)
            is VistaComprobante.Pagado -> p.comprobanteDePago(vista.pagoId)
        }
    }
    if (comp == null) {
        PantallaBase("Comprobante", vm::atras) { TextoSuave("El pago ya no existe.") }
        return
    }
    val celular = remember(vm.version) { p.dispositivo().nombre }
    val imagenes = remember(comp, celular) { ImagenComprobante.crear(comp, celular) }
    val trabajadorId = when (vista) {
        is VistaComprobante.Pendiente -> vista.trabajadorId
        is VistaComprobante.Pagado -> comp.pago!!.trabajadorId
    }
    val telefono = remember(vm.version, trabajadorId) { p.trabajador(trabajadorId)?.telefono }
    val pago = comp.pago
    var pagar by remember { mutableStateOf(false) }
    var anular by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    PantallaBase(comp.titulo, vm::atras, comp.trabajador,
        abajo = {
            error?.let { Aviso(it) }
            if (pago == null && comp.dias > 0) {
                BotonPrincipal("Ejecutar pago de ${Formato.colones(comp.total)}", { pagar = true })
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                BotonSecundario("Imagen", {
                    error = null
                    try {
                        Archivos.limpiar(contexto)
                        val base = Archivos.nombreSeguro(comp.titulo + " - " + comp.trabajador)
                        val archivos = imagenes.mapIndexed { i, img ->
                            Archivos.guardarPng(contexto, img, base + (if (imagenes.size > 1) " (${i + 1} de ${imagenes.size})" else "") + ".png")
                        }
                        Archivos.compartirImagenes(contexto, archivos)
                    } catch (e: Exception) { error = "No se pudo compartir la imagen: ${e.message}" }
                }, Modifier.weight(1f), enabled = comp.dias > 0)
                BotonSecundario("PDF", {
                    error = null
                    try {
                        Archivos.limpiar(contexto)
                        Archivos.compartirPdf(contexto, PdfPlanilla.crear(contexto, Plantillas.comprobante(comp, vm.emision())))
                    } catch (e: Exception) { error = "No se pudo armar el PDF: ${e.message}" }
                }, Modifier.weight(1f), enabled = comp.dias > 0)
                BotonSecundario("Texto", { Archivos.compartirTexto(contexto, comp.texto()) }, Modifier.weight(1f), enabled = comp.dias > 0)
            }
            if (telefono != null && comp.dias > 0) BotonSecundario("Enviar texto por WhatsApp a ${comp.trabajador.substringBefore(' ')}",
                { Archivos.enviarPorWhatsApp(contexto, telefono, comp.texto()) })
            if (pago != null && pago.vigente) BotonSecundario("Anular pago", { anular = true }, color = Rojo)
        }) {
        MensajePendiente(vm)
        if (vista is VistaComprobante.Pendiente) {
            SelectorPeriodo(vista.periodo, hoy, { vm.cambiarPeriodoComprobante(it) })
            TextoSuave(vista.periodo.texto)
            val pagadas = remember(vm.version, vista) { p.jornadas(vista.periodo, vista.trabajadorId).filter { it.pagada } }
            if (pagadas.isNotEmpty()) {
                val numeros = pagadas.mapNotNull { it.pagoNumero }.distinct().joinToString(", ") { "N.º $it" }
                Aviso("${pagadas.size} ${if (pagadas.size == 1) "jornada de este periodo ya está pagada" else "jornadas de este periodo ya están pagadas"} ($numeros); " +
                    "este comprobante solo incluye lo pendiente.", advertencia = false)
            }
            if (comp.dias == 0) Aviso("${comp.trabajador} no tiene jornadas pendientes en este periodo. Cambie el periodo si busca días anteriores.")
        } else if (pago != null) {
            if (pago.vigente) Aviso("${comp.estado}. Firmado por ${pago.firma}. Este pago no se puede borrar ni modificar, solo anular.", advertencia = false)
            else Aviso("Pago anulado el ${Formato.fechaHora(pago.anuladoEn!!)} por ${pago.anuladoPor}. Motivo: ${pago.motivo ?: "—"}. Sus jornadas volvieron a pendientes.")
        }
        // Vista previa: la misma imagen que se envía (RP-09)
        imagenes.forEach { img ->
            Image(img.asImageBitmap(), contentDescription = "Vista previa del comprobante", contentScale = ContentScale.FillWidth,
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)))
        }
        BotonSecundario("Estado de cuenta de ${comp.trabajador.substringBefore(' ')}", { vm.abrirEstadoCuenta(trabajadorId) })
    }

    if (pagar) DialogoContrasena(
        "Ejecutar pago",
        "Ejecutar pago de ${Formato.colones(comp.total)} a ${comp.trabajador} (${comp.dias} ${if (comp.dias == 1) "día" else "días"}, ${comp.diasTexto.lowercase()}).\n" +
            "Firmado por: ${vm.sesion?.nombreCompleto} (${vm.sesion?.usuario}).\nEscriba su contraseña para firmar.",
        "Firmar y pagar",
        onConfirmar = { clave -> vm.confirmarClave(clave) ?: vm.ejecutarPago().also { if (it == null) pagar = false } },
        onCerrar = { pagar = false },
    )
    if (anular && pago != null) DialogoAnular(vm, pago.numero, comp.total, onCerrar = { anular = false })
}

/** Anular un pago (RF-66): pide el motivo y la contraseña; el pago no se borra. */
@Composable
private fun DialogoAnular(vm: PlanillaViewModel, numero: Long, total: Long, onCerrar: () -> Unit) {
    var motivo by remember { mutableStateOf("") }
    var clave by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    AlertDialog(
        onDismissRequest = onCerrar,
        title = { Text("Anular el pago N.º $numero") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("El pago de ${Formato.colones(total)} queda anulado (no se borra) y sus jornadas vuelven a estar pendientes. Queda en la bitácora.")
                Campo(motivo, { motivo = it; error = null }, "Motivo (ej. se pagó de más)")
                CampoClave(clave, { clave = it; error = null }, "Su contraseña", error)
            }
        },
        confirmButton = {
            Button(onClick = {
                error = if (motivo.isBlank()) "Escriba el motivo." else vm.confirmarClave(clave) ?: vm.anularPago(motivo)
                if (error == null) onCerrar()
            }, enabled = clave.isNotEmpty() && motivo.isNotBlank()) { Text("Anular pago") }
        },
        dismissButton = { TextButton(onClick = onCerrar) { Text("No, volver") } },
    )
}

// ───────────────────────── Pagos realizados (RF-82) ─────────────────────────

@Composable
fun PantallaPagos(vm: PlanillaViewModel) {
    val p = vm.planilla
    val hoy = vm.hoy()
    val trabajadores = remember(vm.version) { p.trabajadores(incluirInactivos = true) }
    val pagos = remember(vm.version, vm.periodoPagos, vm.trabajadorPagos, vm.porDiasPagados) {
        p.pagos(vm.periodoPagos, vm.trabajadorPagos, vm.porDiasPagados)
    }
    PantallaBase("Pagos realizados", vm::atras, "Constancia de cada pago, con quién lo firmó") {
        MensajePendiente(vm)
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            SelectorPeriodo(vm.periodoPagos, hoy, { vm.periodoPagos = it }, Modifier.weight(1f))
            SelectorTrabajador(trabajadores, vm.trabajadorPagos, { vm.trabajadorPagos = it }, Modifier.weight(1f))
        }
        TextoSuave(vm.periodoPagos.texto)
        Interruptor("Buscar por los días pagados (no por la fecha del pago)", vm.porDiasPagados) { vm.porDiasPagados = it }
        val vigentes = pagos.filter { it.vigente }
        Tarjeta {
            Text("${vigentes.size} ${if (vigentes.size == 1) "pago" else "pagos"}" + if (pagos.size > vigentes.size) " · ${pagos.size - vigentes.size} anulado(s)" else "",
                fontSize = 15.sp, color = TintaSuave)
            FilaDato("Total pagado", Formato.colones(vigentes.sumOf { it.total }), fuerte = true)
        }
        vm.trabajadorPagos?.let { t -> BotonSecundario("Estado de cuenta semana por semana", { vm.abrirEstadoCuenta(t) }) }
        if (pagos.isEmpty()) TextoSuave("No hay pagos en este periodo.")
        pagos.forEach { g ->
            Tarjeta(onClick = { vm.abrirPago(g.id) }, color = Blanco, borde = true) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("N.º ${g.numero} · ${g.trabajador}", fontSize = 16.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    Text(Formato.colones(g.total), fontSize = 17.sp, fontWeight = FontWeight.Bold, color = if (g.vigente) Verde else TintaSuave)
                }
                TextoSuave("${g.dias} ${if (g.dias == 1) "día" else "días"}: " +
                    if (g.desde == g.hasta) Formato.fecha(g.desde) else "${Formato.fecha(g.desde)} al ${Formato.fecha(g.hasta)}")
                TextoSuave("Pagado el ${Formato.fechaHora(g.pagadoEn)} por ${g.firma}")
                if (!g.vigente) Etiqueta("Anulado · ${g.motivo ?: ""}", Rojo, AmbarClaro)
            }
        }
    }
}

// ───────────────────────── Estado de cuenta (RF-83) ─────────────────────────

@Composable
fun PantallaEstadoCuenta(vm: PlanillaViewModel) {
    val p = vm.planilla
    val hoy = vm.hoy()
    val trabajadores = remember(vm.version) { p.trabajadores(incluirInactivos = true) }
    val t = vm.trabajadorPagos
    val datos = remember(vm.version, vm.periodoPagos, t) { if (t == null) emptyList() else p.datosJornadas(vm.periodoPagos, t) }
    var error by remember { mutableStateOf<String?>(null) }
    val abajo: (@Composable ColumnScope.() -> Unit)? = if (t == null) null else {
        {
            error?.let { Aviso(it) }
            val pendiente = datos.filter { !it.pagada }.sumOf { it.total }
            if (pendiente > 0) BotonPrincipal("Comprobante de lo pendiente (${Formato.colones(pendiente)})",
                { vm.abrirComprobantePendiente(t, vm.periodoPagos) })
            BotonSecundario("Ver PDF del estado de cuenta", { error = vm.verPdf(vm.documentoEstadoCuenta(t, vm.periodoPagos)) }, enabled = datos.isNotEmpty())
        }
    }
    PantallaBase("Estado de cuenta", vm::atras, trabajadores.firstOrNull { it.id == t }?.nombreCompleto, abajo = abajo) {
        MensajePendiente(vm)
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            SelectorPeriodo(vm.periodoPagos, hoy, { vm.periodoPagos = it }, Modifier.weight(1f))
            SelectorTrabajador(trabajadores, t, { vm.trabajadorPagos = it }, Modifier.weight(1f), permitirTodos = false)
        }
        TextoSuave(vm.periodoPagos.texto)
        if (t == null) Aviso("Elija el trabajador para ver, semana por semana, cada día pagado o pendiente.", advertencia = false)
        else DetalleEstadoCuenta(vm, datos)
    }
}

@Composable
private fun DetalleEstadoCuenta(vm: PlanillaViewModel, datos: List<com.finca.pagopeones.core.DatoJornada>) {
    run {
        val r = ResumenPlanilla(datos, emptyList())
        Tarjeta {
            FilaDato("Trabajado (${datos.size} ${if (datos.size == 1) "día" else "días"})", Formato.colones(r.total))
            FilaDato("Pagado", Formato.colones(r.pagado))
            Separador()
            FilaDato("Se le debe", Formato.colones(r.pendiente), fuerte = true)
        }
        if (datos.isEmpty()) TextoSuave("No tiene jornadas en este periodo.")
        val (desde, hasta) = vm.limites(vm.periodoPagos, datos)
        Plantillas.semanasDe(datos, desde, hasta).forEach { (semana, js) ->
            val pend = js.filter { !it.pagada }.sumOf { it.total }
            Tarjeta(color = Blanco, borde = true) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(semana.larga, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = VerdeOscuro, modifier = Modifier.weight(1f))
                    Text(Formato.colones(js.sumOf { it.total }), fontSize = 16.sp, fontWeight = FontWeight.Bold)
                }
                if (pend == 0L) Etiqueta("Semana pagada") else Etiqueta("Pendiente ${Formato.colones(pend)}", Ambar, AmbarClaro)
                js.forEach { j ->
                    Separador()
                    Column(Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("${Plantillas.dia(j.fecha)} · ${j.tipo.nombre} ${Formato.horas(j.horas)}", fontSize = 15.sp, fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.weight(1f))
                            Text(Formato.colones(j.total), fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                        }
                        val g = j.pago
                        if (g != null) {
                            TextButton(onClick = { vm.abrirPago(g.id) }, contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp)) {
                                Text("Pagado N.º ${g.numero} · ${Formato.fechaHora(g.pagadoEn)} · ${g.porNombre}", fontSize = 14.sp, color = Verde)
                            }
                        } else {
                            TextButton(onClick = { vm.abrirJornada(j.id) }, contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp)) {
                                Text("Pendiente · ver la jornada N.º ${j.id}", fontSize = 14.sp, color = Ambar)
                            }
                        }
                    }
                }
            }
        }
    }
}
