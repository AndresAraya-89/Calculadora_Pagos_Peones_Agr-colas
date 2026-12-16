package com.finca.pagopeones.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.finca.pagopeones.Pantalla
import com.finca.pagopeones.PlanillaViewModel
import com.finca.pagopeones.core.Calculo
import com.finca.pagopeones.core.FiltroPago
import com.finca.pagopeones.core.Formato
import com.finca.pagopeones.core.Periodo
import com.finca.pagopeones.core.Plantillas
import com.finca.pagopeones.core.ResumenPlanilla
import com.finca.pagopeones.core.Tarifa
import com.finca.pagopeones.core.TipoJornada
import com.finca.pagopeones.core.TipoPeriodo
import com.finca.pagopeones.core.segun
import com.finca.pagopeones.data.Archivos
import java.math.BigDecimal

// ───────────────────────── Informe de planilla (RF-18, RF-45, RF-79, RF-84) ─────────────────────────

@Composable
fun PantallaInformes(vm: PlanillaViewModel) {
    val p = vm.planilla
    val hoy = vm.hoy()
    val contexto = LocalContext.current
    val trabajadores = remember(vm.version) { p.trabajadores(incluirInactivos = true) }
    val todas = remember(vm.version, vm.periodoInforme, vm.trabajadorInforme) { p.datosJornadas(vm.periodoInforme, vm.trabajadorInforme) }
    val labores = remember(vm.version, vm.periodoInforme, vm.trabajadorInforme) { p.datosLabores(vm.periodoInforme, vm.trabajadorInforme) }
    val js = todas.segun(vm.estadoInforme)
    val r = ResumenPlanilla(js, labores)
    var error by remember { mutableStateOf<String?>(null) }
    PantallaBase("Informes", vm::atras, "Planilla para los socios",
        abajo = {
            error?.let { Aviso(it) }
            BotonPrincipal(if (vm.trabajadorInforme == null) "Ver PDF del informe general" else "Ver PDF del estado de cuenta",
                { error = vm.verPdf(vm.documentoInforme()) }, enabled = js.isNotEmpty())
            BotonSecundario("Compartir resumen en texto", {
                val (desde, hasta) = vm.limites(vm.periodoInforme, js)
                Archivos.compartirTexto(contexto, Plantillas.textoBreve(p.dispositivo().sociedad, js, desde, hasta))
            }, enabled = js.isNotEmpty())
        }) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            SelectorPeriodo(vm.periodoInforme, hoy, { vm.periodoInforme = it }, Modifier.weight(1f))
            SelectorTrabajador(trabajadores, vm.trabajadorInforme, { vm.trabajadorInforme = it }, Modifier.weight(1f))
        }
        TextoSuave(vm.periodoInforme.texto)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            FiltroPago.entries.forEach { f -> BotonOpcion(f.nombre, vm.estadoInforme == f, { vm.estadoInforme = f }, Modifier.weight(1f)) }
        }
        if (vm.trabajadorInforme == null) Interruptor("Agregar al PDF el detalle de cada trabajador (anexo)", vm.conAnexo) { vm.conAnexo = it }
        if (js.isEmpty()) {
            TextoSuave("No hay jornadas con estos filtros.")
        } else {
            FranjaTotal("Total", Formato.colones(r.total), "${js.size} ${if (js.size == 1) "jornada" else "jornadas"} · ${Formato.horas(r.horas)} · ${r.duras} duras")
            Tarjeta {
                FilaDato("Pagado", Formato.colones(r.pagado))
                FilaDato("Pendiente", Formato.colones(r.pendiente), fuerte = r.pendiente > 0)
                FilaDato("Horas extra", Formato.horas(r.horasExtra))
                FilaDato("Promedio por jornada", Formato.colones(r.promedioJornada))
            }
            Titulo("Por trabajador")
            r.porTrabajador.forEach { t ->
                Tarjeta(color = Blanco, borde = true) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(t.nombre, fontSize = 16.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        Text(Formato.colones(t.total), fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Verde)
                    }
                    TextoSuave("${t.dias} ${if (t.dias == 1) "día" else "días"} · ${Formato.horas(t.horas)}" +
                        (if (t.duras > 0) " · ${t.duras} duras" else "") + if (t.pendiente > 0) " · debe ${Formato.colones(t.pendiente)}" else " · al día")
                    if (t.pendiente > 0) BotonSecundario("Comprobante de ${Formato.colones(t.pendiente)}",
                        { vm.abrirComprobantePendiente(t.trabajadorId, vm.periodoInforme) })
                }
            }
            if (r.porCultivo.isNotEmpty()) {
                Titulo("Costo por cultivo y lote")
                Tarjeta {
                    r.porCultivo.forEach { c ->
                        FilaDato("${c.nombre} · ${ResumenPlanilla.porcentaje(c.total, r.total)}", Formato.colones(c.total), fuerte = true)
                        c.hijos.forEach { l -> FilaDato("   ${l.nombre} · ${Formato.horas(l.horas)}", Formato.colones(l.total)) }
                    }
                }
                Titulo("Por grupo de actividades")
                Tarjeta {
                    r.porGrupo.forEach { g -> FilaDato("${g.nombre} · ${Formato.horas(g.horas)}", Formato.colones(g.total)) }
                }
            }
        }
        BotonSecundario("Pagos realizados", { vm.ir(Pantalla.PAGOS) })
    }
}

// ───────────────────────── Vista previa del PDF (RF-80) ─────────────────────────

@Composable
fun PantallaVistaPdf(vm: PlanillaViewModel) {
    val archivo = vm.pdf ?: return
    val contexto = LocalContext.current
    val paginas = remember(archivo) { runCatching { Archivos.paginasPdf(archivo) }.getOrDefault(emptyList()) }
    PantallaBase("Vista previa", vm::atras, archivo.nameWithoutExtension,
        abajo = { BotonPrincipal("Compartir PDF", { Archivos.compartirPdf(contexto, archivo) }) }) {
        if (paginas.isEmpty()) Aviso("No se pudo mostrar el PDF, pero se puede compartir.")
        paginas.forEachIndexed { i, pag ->
            TextoSuave("Página ${i + 1} de ${paginas.size}")
            Surface(shape = RoundedCornerShape(4.dp), border = BorderStroke(1.dp, VerdeBorde)) {
                Image(pag.asImageBitmap(), contentDescription = "Página ${i + 1}", contentScale = ContentScale.FillWidth, modifier = Modifier.fillMaxWidth())
            }
        }
    }
}

// ───────────────────────── Administración (RF-52, RF-67) ─────────────────────────

@Composable
fun PantallaAdministracion(vm: PlanillaViewModel) {
    val u = vm.sesion ?: return
    val d = remember(vm.version) { vm.planilla.dispositivo() }
    var sociedad by remember(d.sociedad) { mutableStateOf(d.sociedad) }
    var celular by remember(d.nombre) { mutableStateOf(d.nombre) }
    var confirmarSociedad by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    PantallaBase("Administración", vm::atras) {
        MensajePendiente(vm)
        error?.let { Aviso(it) }
        Titulo("Nombre de la sociedad")
        TextoSuave("Va en el encabezado de los comprobantes e informes. Cada pago conserva el nombre con que se emitió.")
        Campo(sociedad, { sociedad = it; error = null }, "Sociedad")
        BotonSecundario("Guardar nombre de la sociedad", { confirmarSociedad = true }, enabled = sociedad.trim().isNotEmpty() && sociedad.trim() != d.sociedad)
        Titulo("Nombre de este celular")
        TextoSuave("Aparece en el pie de los comprobantes e informes para saber en qué celular se generaron.")
        Campo(celular, { celular = it; error = null }, "Celular (ej. Celular de Iván)")
        BotonSecundario("Guardar nombre del celular", { error = vm.cambiarNombreCelular(celular) },
            enabled = celular.trim().isNotEmpty() && celular.trim() != d.nombre)
        Titulo("Registros")
        BotonSecundario("Bitácora (quién hizo qué)", { vm.ir(Pantalla.BITACORA) })
        BotonSecundario("Pagos realizados", { vm.ir(Pantalla.PAGOS) })
        if (u.administrador) BotonSecundario("Cuentas de los socios", { vm.ir(Pantalla.CUENTAS) })
        BotonSecundario("Mi cuenta y contraseña", { vm.ir(Pantalla.MI_CUENTA) })
        Separador()
        TextoSuave("Planilla de Campo 2.0 · base de datos versión ${com.finca.pagopeones.data.Esquema.VERSION} · todo se guarda solo en este celular.")
    }
    if (confirmarSociedad) DialogoContrasena(
        "Cambiar el nombre de la sociedad", "Los comprobantes nuevos dirán «${sociedad.trim()}». Los pagos ya hechos conservan su nombre. Confirme con su contraseña.",
        "Guardar",
        onConfirmar = { clave -> vm.confirmarClave(clave) ?: vm.cambiarSociedad(sociedad).also { error = it; confirmarSociedad = false } },
        onCerrar = { confirmarSociedad = false },
    )
}

// ───────────────────────── Bitácora (RF-76) ─────────────────────────

@Composable
fun PantallaBitacora(vm: PlanillaViewModel) {
    val hoy = vm.hoy()
    var periodo by remember { mutableStateOf(Periodo.de(TipoPeriodo.SEMANA, hoy)) }
    var cuenta by remember { mutableStateOf<Long?>(null) }
    var verCuenta by remember { mutableStateOf(false) }
    val usuarios = remember { vm.planilla.usuarios() }
    val lista = remember(vm.version, periodo, cuenta) { vm.planilla.bitacora(periodo, cuenta) }
    PantallaBase("Bitácora", vm::atras, "Lo que hizo cada cuenta; no se edita ni se borra") {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            SelectorPeriodo(periodo, hoy, { periodo = it }, Modifier.weight(1f))
            BotonSecundario((usuarios.firstOrNull { it.id == cuenta }?.nombre ?: "Todas") + " ▾", { verCuenta = true }, Modifier.weight(1f))
        }
        TextoSuave(periodo.texto + " · ${lista.size} ${if (lista.size == 1) "registro" else "registros"}" + if (lista.size >= 300) " (los 300 más recientes)" else "")
        if (lista.isEmpty()) TextoSuave("No hay registros en este periodo.")
        lista.forEach { e ->
            Tarjeta(color = Blanco, borde = true) {
                TextoSuave("${Formato.fechaHora(e.fechaHora)} · ${e.usuario}")
                Text(e.accion.replaceFirstChar { it.uppercase() }, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                e.detalle?.let { TextoSuave(it) }
            }
        }
    }
    if (verCuenta) DialogoLista("Cuenta", listOf<com.finca.pagopeones.data.Usuario?>(null) + usuarios, { it?.nombreCompleto ?: "Todas las cuentas" },
        { cuenta = it?.id; verCuenta = false }, { verCuenta = false }, subtexto = { it?.usuario })
}

// ───────────────────────── Ayuda (RF-47 a RF-49) ─────────────────────────

/** Ejemplos calculados en vivo con los precios dados (RF-41, RF-48): nunca quedan desactualizados. */
@Composable
fun EjemplosTarifa(t: Tarifa) {
    val base = t.horasBase
    val casos = listOf(
        Triple(TipoJornada.NORMAL, base, "Normal ${Formato.horas(base)}"),
        Triple(TipoJornada.DURA, base, "Dura ${Formato.horas(base)}"),
        Triple(TipoJornada.NORMAL, base + BigDecimal(2), "Normal ${Formato.horas(base + BigDecimal(2))}"),
        Triple(TipoJornada.DURA, base + BigDecimal(2), "Dura ${Formato.horas(base + BigDecimal(2))}"),
        Triple(TipoJornada.NORMAL, base - BigDecimal(2), "Normal ${Formato.horas(base - BigDecimal(2))}"),
    )
    Tarjeta {
        casos.forEach { (tipo, horas, texto) ->
            val r = runCatching { Calculo.calcular(tipo, horas, t) }.getOrNull()
            if (r != null) FilaDato("$texto → ${Formato.colones(r.subtotal)}", Formato.colones(r.total))
        }
    }
}

@Composable
fun PantallaAyuda(vm: PlanillaViewModel) {
    val tarifa = remember(vm.version) { vm.planilla.tarifaVigente() }
    val t = tarifa.tarifa
    PantallaBase("Ayuda", vm::atras, "Cómo se usa y cómo se calcula") {
        Titulo("Cómo se registra una jornada")
        Parrafos(
            "1. En el Inicio toque «Nueva jornada». La fecha es hoy; con «Cambiar fecha» puede elegir un día anterior.",
            "2. Elija el trabajador y si la jornada fue Normal o Dura (vale para todo el día).",
            "3. Ponga las horas del día con + y − (de media en media hora). Empiezan en ${Formato.horas(t.horasBase)}.",
            "4. Agregue las labores: el lote (Ñame 1, Camote 1…) y la actividad, con sus horas. Las horas de las labores deben sumar las del día: la app muestra «Asignadas X de Y».",
            "5. La descripción del día se arma sola. Si hace falta, escriba una nota.",
            "6. Toque «Guardar jornada». Un trabajador tiene una sola jornada por día; si ya existe, la app ofrece abrirla.",
        )
        Titulo("Cómo se paga")
        Parrafos(
            "• En Jornadas, escriba el nombre en «¿Cuánto se le debe a…?» para ver lo pendiente y abrir su comprobante.",
            "• El comprobante se puede ver, compartir como imagen, PDF o texto, o «Ejecutar pago». Al pagar se firma con su contraseña y las jornadas quedan pagadas.",
            "• Un pago nunca se borra: si hubo un error se anula, con el motivo y su contraseña, y las jornadas vuelven a pendientes.",
            "• Una jornada pagada no se corrige ni se elimina sin anular antes el pago.",
            "• En Pagos realizados y en el estado de cuenta se ve, semana por semana, qué días se pagaron, cuándo y quién los pagó.",
        )
        Titulo("Precios vigentes (tarifa N.º ${tarifa.numero})")
        Tarjeta {
            FilaDato("Jornada base", Formato.horas(t.horasBase))
            FilaDato("Hora normal", Formato.colones(t.precioHora))
            FilaDato("Reconocimiento por jornada dura", Formato.colones(t.reconocimientoDura))
            FilaDato("Hora extra en jornada normal", Formato.colones(t.extraNormal))
            FilaDato("Hora extra en jornada dura", Formato.colones(t.extraDura))
        }
        Titulo("Las reglas")
        Parrafos(
            "• Normal: horas × ${Formato.colones(t.precioHora)}.",
            "• Dura: ${Formato.horas(t.horasBase)} × ${Formato.colones(t.precioHora)} + ${Formato.colones(t.reconocimientoDura)} de reconocimiento.",
            "• Más de ${Formato.horas(t.horasBase)}: las horas de más son extra, a ${Formato.colones(t.extraNormal)} (normal) o ${Formato.colones(t.extraDura)} (dura)." +
                if (t.reconocimientoDuraConExtras) " En dura con extras también se suma el reconocimiento." else " En dura con extras no se suma el reconocimiento.",
            "• Menos de ${Formato.horas(t.horasBase)}: horas × ${Formato.colones(t.precioHora)}" + if (t.reconocimientoMenosJornada) ", y en dura se suma el reconocimiento." else ", sin reconocimiento.",
            "• El pago se calcula sobre el total del día y se reparte entre las labores según sus horas (costo por cultivo).",
        )
        Titulo("Ejemplos con los precios vigentes")
        TextoSuave("Subtotal → total a pagar")
        EjemplosTarifa(t)
        Titulo("Redondeo")
        TextoSuave(if (!t.redondeoActivo) "El redondeo está desactivado: se paga al colón." else "${t.modoRedondeo.nombre} a ${Formato.colones(t.unidadRedondeo.toLong())}.")
        Tarjeta {
            listOf(9_600L, 11_600L, 12_200L, 12_500L, 13_600L, 7_200L).forEach { s ->
                FilaDato(Formato.colones(s), Formato.colones(Calculo.redondear(BigDecimal(s), t)))
            }
        }
        TextoSuave("Cada jornada se redondea por separado; el total de un comprobante es la suma de los totales ya redondeados.")
        Titulo("Cuentas y seguridad")
        Parrafos(
            "• Cada socio entra con su usuario y contraseña. Tras 60 minutos sin uso la sesión se bloquea.",
            "• Cambiar precios, eliminar jornadas, ejecutar o anular pagos y cambiar el nombre de la sociedad piden su contraseña.",
            "• Si olvida la contraseña, pídale a Andrés (administrador general) que la restablezca en este celular.",
            "• Todo se guarda solo en este celular; la app no usa internet.",
        )
    }
}

@Composable
private fun Parrafos(vararg textos: String) {
    textos.forEach { Text(it, fontSize = 15.sp, color = Tinta) }
}
