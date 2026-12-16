package com.finca.pagopeones.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.finca.pagopeones.Pantalla
import com.finca.pagopeones.PlanillaViewModel
import com.finca.pagopeones.core.Busqueda
import com.finca.pagopeones.core.Formato
import com.finca.pagopeones.core.ModoRedondeo
import com.finca.pagopeones.core.Tarifa
import com.finca.pagopeones.data.Lote
import com.finca.pagopeones.data.Trabajador
import java.time.LocalDate
import java.time.Period

@Composable
fun Interruptor(texto: String, valor: Boolean, onCambio: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(texto, fontSize = 15.sp, modifier = Modifier.weight(1f))
        Switch(valor, onCambio)
    }
}

// ───────────────────────── Trabajadores (Módulo 4) ─────────────────────────

@Composable
fun PantallaTrabajadores(vm: PlanillaViewModel) {
    val todos = remember(vm.version) { vm.planilla.trabajadores(incluirInactivos = true) }
    var buscado by remember { mutableStateOf("") }
    val lista = if (buscado.isBlank()) todos else todos.filter { Busqueda.coincide(buscado, it.nombreCompleto) }
    PantallaBase("Trabajadores", vm::atras, "${todos.count { it.activo }} activos",
        abajo = { BotonPrincipal("+ Nuevo trabajador", { vm.editarTrabajador(null) }) }) {
        MensajePendiente(vm)
        if (todos.isNotEmpty()) Campo(buscado, { buscado = it }, "Buscar por nombre")
        if (todos.isEmpty()) TextoSuave("Todavía no hay trabajadores registrados.")
        lista.forEach { t ->
            Tarjeta(onClick = { vm.editarTrabajador(t) }, color = Blanco, borde = true) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(t.nombreCompleto, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                    if (!t.activo) Etiqueta("Inactivo", TintaSuave, VerdeClaro)
                }
            }
        }
    }
}

@Composable
fun PantallaTrabajador(vm: PlanillaViewModel) {
    val original = vm.trabajadorEditado
    var nombre by remember { mutableStateOf(original?.nombre ?: "") }
    var apellidos by remember { mutableStateOf(original?.apellidos ?: "") }
    var telefono by remember { mutableStateOf(original?.telefono ?: "") }
    var activo by remember { mutableStateOf(original?.activo ?: true) }
    var error by remember { mutableStateOf<String?>(null) }
    PantallaBase(if (original == null) "Nuevo trabajador" else original.nombreCompleto, vm::atras,
        original?.let { "Registrado el ${Formato.fecha(it.fechaRegistro)}" },
        abajo = {
            BotonPrincipal("Guardar", {
                val t = (original ?: Trabajador(nombre = "", apellidos = "")).copy(
                    nombre = nombre.trim(), apellidos = apellidos.trim(), telefono = telefono.filter { it.isDigit() }.ifEmpty { null }, activo = activo)
                error = vm.guardarTrabajador(t)
            }, enabled = nombre.isNotBlank() && apellidos.isNotBlank())
        }) {
        Campo(nombre, { nombre = it; error = null }, "Nombre")
        Campo(apellidos, { apellidos = it; error = null }, "Apellidos")
        Campo(telefono, { telefono = it; error = null }, "Teléfono (opcional)", numerico = true, ayuda = "8 dígitos; solo es un dato de contacto")
        if (original != null) {
            Interruptor("Activo (aparece al registrar jornadas)", activo) { activo = it }
            if (!activo) TextoSuave("Un trabajador inactivo no aparece en las jornadas nuevas; sus jornadas anteriores se conservan.")
        }
        error?.let { Aviso(it) }
    }
}

// ───────────────────────── Cultivos, lotes y actividades (Módulo 5) ─────────────────────────

/** «hace 9 meses», «hace 3 semanas» (RF-59). */
private fun edad(desde: LocalDate, hoy: LocalDate): String {
    val p = Period.between(desde, hoy)
    val meses = p.years * 12 + p.months
    return when {
        meses >= 24 -> "hace ${p.years} años"
        meses >= 2 -> "hace $meses meses"
        meses == 1 -> "hace 1 mes"
        p.days >= 14 -> "hace ${p.days / 7} semanas"
        p.days == 1 -> "hace 1 día"
        p.days == 0 -> "hoy"
        else -> "hace ${p.days} días"
    }
}

@Composable
fun PantallaCultivos(vm: PlanillaViewModel) {
    val p = vm.planilla
    val cultivos = remember(vm.version) { p.cultivos() }
    val lotes = remember(vm.version) { p.lotes() }
    val hoy = vm.hoy()
    PantallaBase("Cultivos y lotes", vm::atras, "Cada lote es una siembra de un cultivo",
        abajo = { BotonSecundario("Ver actividades", { vm.ir(Pantalla.ACTIVIDADES) }) }) {
        MensajePendiente(vm)
        cultivos.forEach { c ->
            Tarjeta {
                Text(c.nombre, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = VerdeOscuro)
                val delCultivo = lotes.filter { it.cultivoId == c.id }
                if (delCultivo.isEmpty()) TextoSuave("Sin lotes.")
                delCultivo.forEach { l ->
                    Tarjeta(color = Blanco, borde = true, onClick = { vm.editarLote(l) }) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(l.nombre, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                            if (!l.activo) Etiqueta("Inactivo", TintaSuave, VerdeClaro)
                        }
                        TextoSuave(l.fechaSiembra?.let { "Sembrado ${Formato.fecha(it)} · ${edad(it, hoy)}" } ?: "Fecha de siembra sin anotar")
                        l.descripcion?.let { TextoSuave(it) }
                    }
                }
                val sugerido = p.nombreSugeridoLote(c.id)
                TextButton(onClick = { vm.editarLote(Lote(cultivoId = c.id, cultivoNombre = c.nombre, nombre = sugerido)) }) {
                    Text("+ Nuevo lote ($sugerido)", fontSize = 15.sp)
                }
            }
        }
    }
}

@Composable
fun PantallaLote(vm: PlanillaViewModel) {
    val l = vm.loteEditado ?: return
    var nombre by remember { mutableStateOf(l.nombre) }
    var fecha by remember { mutableStateOf(l.fechaSiembra) }
    var descripcion by remember { mutableStateOf(l.descripcion ?: "") }
    var activo by remember { mutableStateOf(l.activo) }
    var verFecha by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val hoy = vm.hoy()
    PantallaBase(if (l.id == 0L) "Nuevo lote" else l.nombre, vm::atras, "Cultivo: ${l.cultivoNombre}",
        abajo = {
            BotonPrincipal("Guardar", { error = vm.guardarLote(l.copy(nombre = nombre, fechaSiembra = fecha, descripcion = descripcion, activo = activo)) },
                enabled = nombre.isNotBlank())
        }) {
        Campo(nombre, { nombre = it; error = null }, "Nombre del lote", ayuda = "Único en la finca, ej. «${l.cultivoNombre} 3»")
        Tarjeta {
            TextoSuave("Fecha de siembra")
            Text(fecha?.let { "${Formato.fecha(it)} · ${edad(it, hoy)}" } ?: "No se sabe", fontSize = 17.sp, fontWeight = FontWeight.Bold)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(onClick = { verFecha = true }) { Text("Elegir fecha") }
                if (fecha != null) TextButton(onClick = { fecha = null }) { Text("No se sabe") }
            }
        }
        Campo(descripcion, { descripcion = it }, "Descripción (opcional)", lineas = 2, ayuda = "Ej. el sector o la ubicación")
        if (l.id != 0L) {
            Interruptor("Activo (aparece al registrar labores)", activo) { activo = it }
            if (!activo) TextoSuave("Un lote inactivo (por ejemplo, ya cosechado) no aparece en las jornadas nuevas; sus jornadas se conservan.")
        }
        error?.let { Aviso(it) }
    }
    if (verFecha) DialogoFecha(fecha, hoy, { fecha = it }, { verFecha = false })
}

@Composable
fun PantallaActividades(vm: PlanillaViewModel) {
    val p = vm.planilla
    val actividades = remember(vm.version) { p.actividades() }
    val cultivos = remember(vm.version) { p.cultivos().associate { it.id to it.nombre } }
    var nueva by remember { mutableStateOf(false) }
    PantallaBase("Actividades", vm::atras, "${actividades.size} actividades en ${actividades.map { it.grupoId }.distinct().size} grupos",
        abajo = { BotonPrincipal("+ Nueva actividad", { nueva = true }) }) {
        actividades.groupBy { it.grupoNombre }.forEach { (grupo, lista) ->
            Titulo(grupo)
            lista.forEach { a ->
                Tarjeta(color = Blanco, borde = true) {
                    Text(a.nombre, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                    TextoSuave(if (a.general) "Todos los cultivos" else p.cultivosDeActividad(a.id).mapNotNull { cultivos[it] }.joinToString(", "))
                    a.descripcion?.let { TextoSuave(it) }
                }
            }
        }
    }
    if (nueva) DialogoNuevaActividad(vm, null, null, onCreada = { nueva = false; vm.mensaje = "Actividad «${it.nombre}» creada." }, onCerrar = { nueva = false })
}

// ───────────────────────── Tarifas (Módulo 6) ─────────────────────────

@Composable
fun PantallaTarifas(vm: PlanillaViewModel) {
    val tarifas = remember(vm.version) { vm.planilla.tarifas() }
    val vigente = tarifas.first()
    PantallaBase("Tarifas", vm::atras, "Vigente: N.º ${vigente.numero} desde ${Formato.fecha(vigente.vigenteDesde.toLocalDate())}",
        abajo = { BotonPrincipal("Cambiar precios", { vm.ir(Pantalla.TARIFA_NUEVA) }) }) {
        MensajePendiente(vm)
        DetalleTarifa(vigente.tarifa)
        vigente.nota?.let { TextoSuave("Nota: $it") }
        TextoSuave("Cambiar precios crea una tarifa nueva. Las jornadas ya guardadas conservan la tarifa con que se calcularon, también al corregirlas.")
        if (tarifas.size > 1) {
            Titulo("Tarifas anteriores")
            tarifas.drop(1).forEach { t ->
                Tarjeta(color = Blanco, borde = true) {
                    Text("N.º ${t.numero} · desde ${Formato.fecha(t.vigenteDesde.toLocalDate())}", fontWeight = FontWeight.SemiBold)
                    TextoSuave("Hora ${Formato.colones(t.tarifa.precioHora)} · reconocimiento ${Formato.colones(t.tarifa.reconocimientoDura)} · extra ${Formato.colones(t.tarifa.extraNormal)} / ${Formato.colones(t.tarifa.extraDura)}")
                }
            }
        }
    }
}

@Composable
private fun DetalleTarifa(t: Tarifa) {
    Tarjeta {
        FilaDato("Horas de la jornada base", Formato.horas(t.horasBase))
        FilaDato("Precio por hora normal", Formato.colones(t.precioHora))
        FilaDato("Reconocimiento por jornada dura", Formato.colones(t.reconocimientoDura))
        FilaDato("Hora extra en jornada normal", Formato.colones(t.extraNormal))
        FilaDato("Hora extra en jornada dura", Formato.colones(t.extraDura))
        FilaDato("Reconocimiento en dura con extras", if (t.reconocimientoDuraConExtras) "Sí" else "No")
        FilaDato("Reconocimiento con menos de la base", if (t.reconocimientoMenosJornada) "Sí" else "No")
        FilaDato("Redondeo", if (!t.redondeoActivo) "Desactivado" else "${t.modoRedondeo.nombre} a ${Formato.colones(t.unidadRedondeo.toLong())}")
    }
}

@Composable
fun PantallaTarifaNueva(vm: PlanillaViewModel) {
    val v = remember { vm.planilla.tarifaVigente().tarifa }
    var horas by remember { mutableStateOf(Formato.numeroHoras(v.horasBase)) }
    var precio by remember { mutableStateOf(v.precioHora.toString()) }
    var reconocimiento by remember { mutableStateOf(v.reconocimientoDura.toString()) }
    var extraNormal by remember { mutableStateOf(v.extraNormal.toString()) }
    var extraDura by remember { mutableStateOf(v.extraDura.toString()) }
    var conExtras by remember { mutableStateOf(v.reconocimientoDuraConExtras) }
    var menos by remember { mutableStateOf(v.reconocimientoMenosJornada) }
    var redondeo by remember { mutableStateOf(v.redondeoActivo) }
    var unidad by remember { mutableStateOf(v.unidadRedondeo) }
    var modo by remember { mutableStateOf(v.modoRedondeo) }
    var nota by remember { mutableStateOf("") }
    var confirmar by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    val leida = runCatching {
        Tarifa(Formato.leerHoras(horas)!!, Formato.leerColones(precio)!!, Formato.leerColones(reconocimiento)!!, Formato.leerColones(extraNormal)!!,
            Formato.leerColones(extraDura)!!, conExtras, menos, redondeo, unidad, modo)
    }.getOrNull()
    val problemas = leida?.errores() ?: listOf("Revise los valores: escriba solo números enteros en colones y las horas en medias horas.")

    PantallaBase("Cambiar precios", vm::atras, "Se crea una tarifa nueva, vigente desde hoy",
        abajo = {
            problemas.firstOrNull()?.let { TextoSuave(it) }
            error?.let { Aviso(it) }
            BotonPrincipal("Guardar tarifa nueva", { confirmar = true }, enabled = problemas.isEmpty())
        }) {
        Campo(horas, { horas = it; error = null }, "Horas de la jornada base", numerico = true)
        Campo(precio, { precio = it; error = null }, "Precio por hora normal (₡)", numerico = true)
        Campo(reconocimiento, { reconocimiento = it; error = null }, "Reconocimiento por jornada dura (₡)", numerico = true)
        Campo(extraNormal, { extraNormal = it; error = null }, "Hora extra en jornada normal (₡)", numerico = true)
        Campo(extraDura, { extraDura = it; error = null }, "Hora extra en jornada dura (₡)", numerico = true)
        Interruptor("Sumar reconocimiento en jornada dura con extras", conExtras) { conExtras = it }
        Interruptor("Sumar reconocimiento si trabaja menos de la jornada base (dura)", menos) { menos = it }
        Interruptor("Redondear el total", redondeo) { redondeo = it }
        if (redondeo) {
            TextoSuave("Unidad")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Tarifa.UNIDADES.forEach { u -> BotonOpcion(Formato.colones(u.toLong()), unidad == u, { unidad = u }, Modifier.weight(1f)) }
            }
            TextoSuave("Modo")
            ModoRedondeo.entries.forEach { m -> BotonOpcion(m.nombre, modo == m, { modo = m }, Modifier.fillMaxWidth()) }
        }
        Campo(nota, { nota = it }, "Nota (opcional)", ayuda = "Ej. «Acordado en la reunión del 15/12/2026»")
        // Ejemplos con los precios digitados (RF-41)
        if (leida != null && leida.errores().isEmpty()) {
            Titulo("Así quedarían los pagos")
            EjemplosTarifa(leida)
        }
        // RF-40
        BotonSecundario("Restaurar valores por defecto", {
            val d = Tarifa()
            horas = Formato.numeroHoras(d.horasBase); precio = d.precioHora.toString(); reconocimiento = d.reconocimientoDura.toString()
            extraNormal = d.extraNormal.toString(); extraDura = d.extraDura.toString(); conExtras = d.reconocimientoDuraConExtras
            menos = d.reconocimientoMenosJornada; redondeo = d.redondeoActivo; unidad = d.unidadRedondeo; modo = d.modoRedondeo
            error = null
        })
    }
    if (confirmar && leida != null) DialogoContrasena(
        "Guardar tarifa nueva", "Los precios nuevos se usan en las jornadas que se registren desde ahora. Confirme con su contraseña.", "Guardar",
        onConfirmar = { clave -> vm.confirmarClave(clave) ?: vm.crearTarifa(leida, nota).also { error = it; confirmar = false } },
        onCerrar = { confirmar = false },
    )
}

// ───────────────────────── Mi cuenta y cuentas (Módulo 11) ─────────────────────────

@Composable
fun PantallaMiCuenta(vm: PlanillaViewModel) {
    val u = vm.sesion ?: return
    var actual by remember { mutableStateOf("") }
    var nueva by remember { mutableStateOf("") }
    var repetir by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    val disp = remember { vm.planilla.dispositivo() }
    PantallaBase("Mi cuenta", vm::atras, "${u.nombreCompleto} · ${u.usuario}",
        abajo = { BotonSecundario("Cerrar sesión", vm::cerrarSesion, color = Rojo) }) {
        MensajePendiente(vm)
        Tarjeta {
            FilaDato("Tipo de cuenta", u.tipo.replaceFirstChar { it.uppercase() })
            FilaDato("Celular", disp.nombre)
            FilaDato("Sociedad", disp.sociedad)
        }
        Titulo("Cambiar mi contraseña")
        CampoClave(actual, { actual = it; error = null }, "Contraseña actual")
        CampoClave(nueva, { nueva = it; error = null }, "Contraseña nueva")
        CampoClave(repetir, { repetir = it; error = null }, "Repita la contraseña nueva")
        error?.let { Aviso(it) }
        BotonPrincipal("Cambiar contraseña", {
            error = vm.cambiarMiClave(actual, nueva, repetir)
            if (error == null) { actual = ""; nueva = ""; repetir = "" }
        }, enabled = actual.isNotEmpty() && nueva.isNotEmpty() && repetir.isNotEmpty())
    }
}

/** Cuentas del celular (RF-75) y restablecer / activar (RF-71). Solo el administrador general. */
@Composable
fun PantallaCuentas(vm: PlanillaViewModel) {
    val cuentas = remember(vm.version) { vm.planilla.usuarios() }
    var restablecer by remember { mutableStateOf<com.finca.pagopeones.data.Usuario?>(null) }
    var verTemporalDe by remember { mutableStateOf<String?>(null) }
    PantallaBase("Cuentas", vm::atras, "Cuentas de los socios en este celular") {
        cuentas.forEach { c ->
            Tarjeta(color = Blanco, borde = true) {
                Text(c.nombreCompleto, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                TextoSuave("${c.usuario} · ${c.tipo} · ${c.estado}")
                c.ultimoIngreso?.let { TextoSuave("Último ingreso ${Formato.fechaHora(it)}") }
                if (c.id != vm.sesion?.id) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        BotonSecundario(if (c.activada) "Restablecer contraseña" else "Activar en este celular", { restablecer = c },
                            Modifier.weight(1f), enabled = c.activo)
                        if (!c.administrador) BotonSecundario(if (c.activo) "Desactivar" else "Reactivar", { vm.cambiarEstadoCuenta(c.id, !c.activo) },
                            Modifier.weight(1f), color = if (c.activo) Rojo else Verde)
                    }
                }
            }
        }
        TextoSuave("En el celular no se crean cuentas: un socio nuevo llega en una nueva versión de la aplicación. Las cuentas no se borran, solo se desactivan.")
    }
    restablecer?.let { c ->
        DialogoContrasena(
            if (c.activada) "Restablecer la contraseña" else "Activar la cuenta",
            "Se genera una contraseña temporal para ${c.nombreCompleto}. Hágalo solo con ${c.nombre} presente. Confirme con su contraseña.",
            "Generar",
            onConfirmar = { clave ->
                vm.confirmarClave(clave) ?: run { vm.restablecer(c.id); verTemporalDe = c.nombreCompleto; restablecer = null; null }
            },
            onCerrar = { restablecer = null },
        )
    }
    val temporal = vm.temporalMostrada
    if (verTemporalDe != null && temporal != null) {
        AlertDialog(
            onDismissRequest = {},
            title = { Text("Contraseña temporal") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Contraseña de $verTemporalDe. Se muestra una sola vez; al entrar deberá cambiarla.")
                    SelectionContainer { Text(temporal, fontSize = 28.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace, color = VerdeOscuro) }
                }
            },
            confirmButton = { Button(onClick = { vm.temporalVista(); verTemporalDe = null }) { Text("Listo") } },
        )
    }
}
