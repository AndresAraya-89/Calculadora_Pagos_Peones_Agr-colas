package com.finca.pagopeones.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Checkbox
import androidx.compose.material3.RadioButton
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.finca.pagopeones.PlanillaViewModel
import com.finca.pagopeones.data.Planilla
import com.finca.pagopeones.data.Usuario

/** Asistente de la primera apertura, con el administrador general presente (RF-68, RN-37). */
@Composable
fun PantallaConfiguracion(vm: PlanillaViewModel) {
    val p = vm.planilla
    val codigo = vm.codigoMostrado
    when {
        codigo != null -> PasoCodigo(codigo, onListo = vm::codigoAnotado)
        vm.paso == Planilla.PasoConfiguracion.ADMINISTRADOR -> PasoActivar(vm, p.administrador(), 1)
        vm.paso == Planilla.PasoConfiguracion.CODIGO -> PantallaBase("Configuración inicial", null, "Paso 2 de 4 · Código de recuperación",
            abajo = { BotonPrincipal("Mostrar el código", vm::mostrarCodigo) }) {
            Text("Este celular tendrá un código de recuperación. Si el administrador general olvida su contraseña, con ese código la cambia aquí mismo.", fontSize = 16.sp)
            Aviso("El código se muestra una sola vez. Téngalo a mano para anotarlo en papel y guardarlo en un lugar seguro.")
        }
        vm.paso == Planilla.PasoConfiguracion.DUENO -> PasoDueno(vm)
        vm.paso == Planilla.PasoConfiguracion.CLAVE_DUENO -> PasoActivar(vm, p.usuario(p.dispositivo().duenoId!!)!!, 4)
        else -> Unit
    }
}

@Composable
private fun PasoActivar(vm: PlanillaViewModel, u: Usuario, paso: Int) {
    val temporal = vm.temporalMostrada
    var escrita by remember(u.id) { mutableStateOf("") }
    var nueva by remember(u.id) { mutableStateOf("") }
    var repetir by remember(u.id) { mutableStateOf("") }
    var error by remember(u.id) { mutableStateOf<String?>(null) }
    val quien = if (u.administrador) "del administrador general" else "del dueño del celular"
    PantallaBase(
        "Configuración inicial", null, "Paso $paso de 4 · Activar la cuenta $quien",
        abajo = {
            if (temporal == null) BotonPrincipal("Generar contraseña temporal", { vm.generarTemporal(u.id, if (u.administrador) null else vm.planilla.administrador().id) })
            else BotonPrincipal("Activar cuenta", { error = vm.activarConTemporal(u.id, escrita, nueva, repetir) },
                enabled = escrita.isNotBlank() && nueva.isNotEmpty() && repetir.isNotEmpty())
        },
    ) {
        if (paso == 1) Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) { Logo() }
        Text("${u.nombreCompleto} · usuario «${u.usuario}»", fontSize = 18.sp, fontWeight = FontWeight.Bold)
        if (temporal == null) {
            Text(
                if (u.administrador) "Bienvenido a Planilla de Campo. Primero se activa la cuenta del administrador general en este celular: la aplicación genera una contraseña temporal y con ella se crea la contraseña propia."
                else "Ahora se activa la cuenta de ${u.nombreCompleto}. El administrador general le dicta la contraseña temporal y ${u.nombre} crea la suya, una que recuerde.",
                fontSize = 16.sp,
            )
        } else {
            Tarjeta {
                TextoSuave("Contraseña temporal (se muestra una sola vez):")
                Text(temporal, fontSize = 30.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace, color = VerdeOscuro)
            }
            Campo(escrita, { escrita = it; error = null }, "Escriba la contraseña temporal")
            Text("Ahora cree su contraseña propia: al menos 8 caracteres, con letras y números.", fontSize = 15.sp)
            CampoClave(nueva, { nueva = it; error = null }, "Contraseña nueva")
            CampoClave(repetir, { repetir = it; error = null }, "Repita la contraseña nueva")
            error?.let { Aviso(it) }
        }
    }
}

@Composable
private fun PasoCodigo(codigo: String, onListo: () -> Unit) {
    var anotado by remember { mutableStateOf(false) }
    PantallaBase("Código de recuperación", null, "Anótelo ahora: no se vuelve a mostrar",
        abajo = { BotonPrincipal("Continuar", onListo, enabled = anotado) }) {
        Tarjeta {
            Text(codigo, fontSize = 32.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace, color = VerdeOscuro,
                textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
        }
        Text("Sirve solo en este celular, para que el administrador general cambie su contraseña si la olvida. Guárdelo en papel, en un lugar seguro. Al usarlo, la aplicación da uno nuevo.", fontSize = 15.sp)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(anotado, { anotado = it })
            Text("Ya lo anoté", fontSize = 16.sp)
        }
    }
}

@Composable
private fun PasoDueno(vm: PlanillaViewModel) {
    val p = vm.planilla
    val cuentas = remember { p.usuarios() }
    val disp = remember { p.dispositivo() }
    var dueno by remember { mutableStateOf<Long?>(null) }
    var nombre by remember { mutableStateOf(disp.nombre) }
    var sociedad by remember { mutableStateOf(disp.sociedad) }
    var error by remember { mutableStateOf<String?>(null) }
    PantallaBase("Configuración inicial", null, "Paso 3 de 4 · ¿De quién es este celular?",
        abajo = { BotonPrincipal("Continuar", { error = vm.elegirDueno(dueno!!, nombre, sociedad) }, enabled = dueno != null) }) {
        Text("El administrador general verifica que la cuenta escogida sea de la persona que tiene el celular.", fontSize = 15.sp)
        cuentas.forEach { u ->
            Tarjeta(borde = dueno == u.id, onClick = { dueno = u.id }) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(dueno == u.id, { dueno = u.id })
                    Column {
                        Text(u.nombreCompleto, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
                        TextoSuave("${u.usuario} · ${u.tipo}")
                    }
                }
            }
        }
        Campo(nombre, { nombre = it; error = null }, "Nombre del celular", ayuda = "Ej. «Celular de Iván»")
        Campo(sociedad, { sociedad = it; error = null }, "Sociedad", ayuda = "Sale en los comprobantes")
        error?.let { Aviso(it) }
    }
}

/** Inicio de sesión (RF-69); sin sesión no se usa nada (RN-31). */
@Composable
fun PantallaIniciarSesion(vm: PlanillaViewModel) {
    val p = vm.planilla
    val disp = remember { p.dispositivo() }
    val sugerido = remember { disp.duenoId?.let { p.usuario(it)?.usuario } ?: "" }
    var usuario by remember { mutableStateOf(sugerido) }
    var clave by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var olvido by remember { mutableStateOf(false) }
    var recuperar by remember { mutableStateOf(false) }
    if (recuperar || vm.codigoMostrado != null) {
        PantallaRecuperar(vm, onSalir = { recuperar = false; vm.nuevoCodigoVisto() })
        return
    }
    PantallaBase("Iniciar sesión", null, disp.sociedad,
        abajo = { BotonPrincipal("Entrar", { error = vm.iniciarSesion(usuario, clave); if (error == null) clave = "" }, enabled = usuario.isNotBlank() && clave.isNotEmpty()) }) {
        Column(Modifier.fillMaxWidth().padding(vertical = 8.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Logo()
            Text("Planilla de Campo", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = VerdeOscuro)
        }
        Campo(usuario, { usuario = it; error = null }, "Usuario")
        CampoClave(clave, { clave = it; error = null }, "Contraseña")
        error?.let { Aviso(it) }
        TextButton(onClick = { olvido = !olvido }) { Text("¿Olvidó su contraseña?", fontSize = 15.sp) }
        if (olvido) {
            Tarjeta {
                Text("Pídale al administrador general que la restablezca desde su cuenta, en este mismo celular.", fontSize = 15.sp)
                Text("Si usted es el administrador general, use el código de recuperación de este celular.", fontSize = 15.sp)
                BotonSecundario("Usar el código de recuperación", { recuperar = true })
            }
        }
    }
}

@Composable
private fun PantallaRecuperar(vm: PlanillaViewModel, onSalir: () -> Unit) {
    val nuevo = vm.codigoMostrado
    if (nuevo != null) {
        PasoCodigo(nuevo, onListo = onSalir)
        return
    }
    var codigo by remember { mutableStateOf("") }
    var nueva by remember { mutableStateOf("") }
    var repetir by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    PantallaBase("Recuperar la cuenta", onSalir, "Administrador general · ${vm.planilla.administrador().nombreCompleto}",
        abajo = { BotonPrincipal("Cambiar contraseña", { error = vm.recuperarAdministrador(codigo, nueva, repetir) },
            enabled = codigo.isNotBlank() && nueva.isNotEmpty() && repetir.isNotEmpty()) }) {
        Text("Escriba el código de recuperación de este celular y su contraseña nueva.", fontSize = 15.sp)
        Campo(codigo, { codigo = it; error = null }, "Código de recuperación")
        CampoClave(nueva, { nueva = it; error = null }, "Contraseña nueva")
        CampoClave(repetir, { repetir = it; error = null }, "Repita la contraseña nueva")
        error?.let { Aviso(it) }
    }
}

/** Cambio obligatorio de la contraseña temporal (RF-77): no se puede usar nada más hasta cambiarla. */
@Composable
fun PantallaClaveObligatoria(vm: PlanillaViewModel) {
    val u = vm.sesion ?: return
    var nueva by remember { mutableStateOf("") }
    var repetir by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    PantallaBase("Cree su contraseña", null, "${u.nombreCompleto} · ${u.usuario}",
        abajo = {
            BotonPrincipal("Guardar contraseña", { error = vm.crearClavePropia(nueva, repetir) }, enabled = nueva.isNotEmpty() && repetir.isNotEmpty())
            BotonSecundario("Salir", vm::cerrarSesion)
        }) {
        Text("Bienvenido, ${u.nombre}. Antes de seguir, cree su propia contraseña, una que usted recuerde: al menos 8 caracteres, con letras y números.", fontSize = 16.sp)
        CampoClave(nueva, { nueva = it; error = null }, "Contraseña nueva")
        CampoClave(repetir, { repetir = it; error = null }, "Repita la contraseña nueva")
        error?.let { Aviso(it) }
    }
}

/** Sesión bloqueada por 60 minutos sin uso (RF-73); lo que se estaba digitando no se pierde. */
@Composable
fun PantallaBloqueada(vm: PlanillaViewModel) {
    val u = vm.sesion ?: return
    var clave by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    PantallaBase("Sesión bloqueada", null, vm.planilla.dispositivo().sociedad,
        abajo = {
            BotonPrincipal("Desbloquear", { error = vm.desbloquear(clave); clave = "" }, enabled = clave.isNotEmpty())
            BotonSecundario("Cambiar de cuenta", vm::cambiarDeCuenta)
        }) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) { Logo(72.dp) }
        Text("Sesión bloqueada por 60 minutos sin uso. Escriba su contraseña, ${u.nombre}.", fontSize = 17.sp)
        CampoClave(clave, { clave = it; error = null }, "Contraseña")
        error?.let { Aviso(it) }
    }
}
