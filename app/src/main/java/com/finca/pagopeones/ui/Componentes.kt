package com.finca.pagopeones.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

/** Pantalla base: encabezado verde, contenido con desplazamiento y (opcional) barra inferior con botones. */
@Composable
fun PantallaBase(
    titulo: String,
    onAtras: (() -> Unit)?,
    subtitulo: String? = null,
    desplazable: Boolean = true,
    abajo: (@Composable ColumnScope.() -> Unit)? = null,
    contenido: @Composable ColumnScope.() -> Unit,
) {
    Column(Modifier.fillMaxSize().background(Blanco).imePadding()) {
        Encabezado(titulo, onAtras, subtitulo)
        val mod = Modifier.weight(1f).fillMaxWidth()
        Column(
            (if (desplazable) mod.verticalScroll(rememberScrollState()) else mod).padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) { contenido() }
        if (abajo != null) {
            HorizontalDivider(color = VerdeBorde)
            Column(
                Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) { abajo() }
        } else {
            Spacer(Modifier.navigationBarsPadding())
        }
    }
}

@Composable
fun Encabezado(titulo: String, onAtras: (() -> Unit)?, subtitulo: String?) {
    Surface(color = Verde, contentColor = Blanco) {
        Column(Modifier.fillMaxWidth().statusBarsPadding().padding(start = 4.dp, end = 16.dp, top = 6.dp, bottom = 12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (onAtras != null) {
                    IconButton(onClick = onAtras) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver", tint = Blanco) }
                } else {
                    Spacer(Modifier.width(12.dp))
                }
                Text(titulo, fontSize = 21.sp, fontWeight = FontWeight.SemiBold)
            }
            if (subtitulo != null) Text(subtitulo, fontSize = 14.sp, modifier = Modifier.padding(start = 12.dp), color = Blanco.copy(alpha = 0.95f))
        }
    }
}

/** El sol sobre los lomillos (logo de la app, RP-10). */
@Composable
fun Logo(tamano: Dp = 88.dp, fondo: Color = Verde) {
    Canvas(Modifier.size(tamano).background(fondo, RoundedCornerShape(tamano / 4.4f))) {
        val e = size.width / 108f
        fun p(x: Float, y: Float) = Offset((54 + (x - 54) * 0.66f) * e, (54 + (y - 60.5f) * 0.66f) * e)
        val sol = Path().apply {
            moveTo(p(30f, 62f).x, p(30f, 62f).y)
            arcTo(androidx.compose.ui.geometry.Rect(p(30f, 38f), p(78f, 86f)), 180f, 180f, false)
            close()
        }
        drawPath(sol, Blanco)
        listOf(listOf(54f, 32f, 54f, 23f), listOf(33f, 41f, 27f, 35f), listOf(75f, 41f, 81f, 35f), listOf(25f, 54f, 17f, 52f), listOf(83f, 54f, 91f, 52f))
            .forEach { (a, b, c, d) -> drawLine(Blanco, p(a, b), p(c, d), strokeWidth = 5 * 0.66f * e, cap = StrokeCap.Round) }
        listOf(listOf(12f, 72f, 96f), listOf(17f, 84f, 91f), listOf(24f, 96f, 84f)).forEach { (x1, y, x2) ->
            val path = Path().apply { moveTo(p(x1, y).x, p(x1, y).y); quadraticTo(p(54f, y - 9).x, p(54f, y - 9).y, p(x2, y).x, p(x2, y).y) }
            drawPath(path, VerdeLogo, style = Stroke(width = 6 * 0.66f * e, cap = StrokeCap.Round))
        }
    }
}

@Composable
fun BotonPrincipal(texto: String, onClick: () -> Unit, enabled: Boolean = true, modifier: Modifier = Modifier) {
    Button(onClick = onClick, enabled = enabled, shape = RoundedCornerShape(14.dp), modifier = modifier.fillMaxWidth().heightIn(min = 56.dp)) {
        Text(texto, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
    }
}

@Composable
fun BotonSecundario(texto: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true, color: Color = Verde) {
    OutlinedButton(
        onClick = onClick, enabled = enabled, shape = RoundedCornerShape(14.dp), border = BorderStroke(1.5.dp, if (enabled) color else VerdeBorde),
        modifier = modifier.fillMaxWidth().heightIn(min = 50.dp),
    ) { Text(texto, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = if (enabled) color else TintaSuave, textAlign = TextAlign.Center) }
}

/** Botón de dos estados (Normal / Dura, periodos…): el elegido va relleno. */
@Composable
fun BotonOpcion(texto: String, elegido: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    if (elegido) {
        Button(onClick = onClick, shape = RoundedCornerShape(14.dp), modifier = modifier.heightIn(min = 54.dp)) {
            Text(texto, fontSize = 17.sp, fontWeight = FontWeight.Bold)
        }
    } else {
        OutlinedButton(onClick = onClick, shape = RoundedCornerShape(14.dp), border = BorderStroke(1.5.dp, VerdeBorde), modifier = modifier.heightIn(min = 54.dp)) {
            Text(texto, fontSize = 17.sp, color = Tinta)
        }
    }
}

@Composable
fun Tarjeta(
    modifier: Modifier = Modifier,
    color: Color = VerdeClaro,
    borde: Boolean = false,
    onClick: (() -> Unit)? = null,
    contenido: @Composable ColumnScope.() -> Unit,
) {
    val forma = RoundedCornerShape(16.dp)
    Surface(
        color = color, shape = forma, border = if (borde) BorderStroke(1.5.dp, VerdeBorde) else null,
        modifier = modifier.fillMaxWidth().then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) { contenido() }
    }
}

@Composable
fun Titulo(texto: String) = Text(texto, fontSize = 17.sp, fontWeight = FontWeight.Bold, color = VerdeOscuro, modifier = Modifier.padding(top = 4.dp))

@Composable
fun TextoSuave(texto: String, modifier: Modifier = Modifier) = Text(texto, fontSize = 14.sp, color = TintaSuave, modifier = modifier)

@Composable
fun FilaDato(etiqueta: String, valor: String, fuerte: Boolean = false) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text(etiqueta, fontSize = 15.sp, color = TintaSuave, modifier = Modifier.weight(1f))
        Text(valor, fontSize = if (fuerte) 18.sp else 15.sp, fontWeight = if (fuerte) FontWeight.Bold else FontWeight.SemiBold, color = if (fuerte) Verde else Tinta)
    }
}

/** Franja grande con el total a pagar (RP-04). */
@Composable
fun FranjaTotal(etiqueta: String, monto: String, nota: String? = null) {
    Surface(color = Verde, contentColor = Blanco, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(etiqueta, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
                Text(monto, fontSize = 30.sp, fontWeight = FontWeight.Bold)
            }
            if (nota != null) Text(nota, fontSize = 13.sp, color = Blanco.copy(alpha = 0.9f))
        }
    }
}

/** Aviso en lenguaje sencillo: ámbar si es una advertencia, verde si es una confirmación. */
@Composable
fun Aviso(texto: String, advertencia: Boolean = true) {
    Surface(color = if (advertencia) AmbarClaro else VerdeClaro, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
        Text(texto, fontSize = 15.sp, color = if (advertencia) Ambar else VerdeOscuro, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(12.dp))
    }
}

@Composable
fun Etiqueta(texto: String, color: Color = Verde, fondo: Color = VerdeClaro) {
    Box(Modifier.background(fondo, RoundedCornerShape(8.dp)).padding(horizontal = 8.dp, vertical = 3.dp)) {
        Text(texto, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = color)
    }
}

@Composable
fun Campo(
    valor: String, onCambio: (String) -> Unit, etiqueta: String, modifier: Modifier = Modifier,
    error: String? = null, numerico: Boolean = false, lineas: Int = 1, ayuda: String? = null,
) {
    OutlinedTextField(
        value = valor, onValueChange = onCambio, label = { Text(etiqueta) }, isError = error != null,
        supportingText = (error ?: ayuda)?.let { { Text(it) } },
        singleLine = lineas == 1, minLines = lineas,
        keyboardOptions = if (numerico) KeyboardOptions(keyboardType = KeyboardType.Number) else KeyboardOptions.Default,
        modifier = modifier.fillMaxWidth(),
    )
}

/** Campo de contraseña con botón para mostrarla u ocultarla (RF-69). */
@Composable
fun CampoClave(valor: String, onCambio: (String) -> Unit, etiqueta: String, error: String? = null) {
    var ver by remember { mutableStateOf(false) }
    OutlinedTextField(
        value = valor, onValueChange = onCambio, label = { Text(etiqueta) }, singleLine = true, isError = error != null,
        supportingText = error?.let { { Text(it) } },
        visualTransformation = if (ver) VisualTransformation.None else PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
        trailingIcon = { TextButton(onClick = { ver = !ver }) { Text(if (ver) "Ocultar" else "Mostrar") } },
        modifier = Modifier.fillMaxWidth(),
    )
}

/** Botones − valor + (de 0.5 en 0.5). */
@Composable
fun Contador(texto: String, onMenos: () -> Unit, onMas: () -> Unit, grande: Boolean = false, puedeMenos: Boolean = true, puedeMas: Boolean = true) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        val tam = if (grande) 56.dp else 44.dp
        Button(onClick = onMenos, enabled = puedeMenos, shape = RoundedCornerShape(12.dp), contentPadding = ButtonDefaults.TextButtonContentPadding,
            modifier = Modifier.size(tam)) { Text("−", fontSize = 22.sp, fontWeight = FontWeight.Bold) }
        Text(texto, fontSize = if (grande) 30.sp else 18.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center,
            modifier = Modifier.width(if (grande) 96.dp else 62.dp))
        Button(onClick = onMas, enabled = puedeMas, shape = RoundedCornerShape(12.dp), contentPadding = ButtonDefaults.TextButtonContentPadding,
            modifier = Modifier.size(tam)) { Text("+", fontSize = 22.sp, fontWeight = FontWeight.Bold) }
    }
}

/** Lista para elegir una opción, en un diálogo (fácil con una mano). */
@Composable
fun <T> DialogoLista(
    titulo: String, opciones: List<T>, texto: (T) -> String, onElegir: (T) -> Unit, onCerrar: () -> Unit,
    subtexto: (T) -> String? = { null }, encabezado: (@Composable ColumnScope.() -> Unit)? = null, pie: (@Composable ColumnScope.() -> Unit)? = null,
) {
    AlertDialog(
        onDismissRequest = onCerrar,
        title = { Text(titulo) },
        text = {
            Column(Modifier.heightIn(max = 480.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                encabezado?.invoke(this)
                opciones.forEach { o ->
                    Surface(color = VerdeClaro, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth().clickable { onElegir(o) }) {
                        Column(Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
                            Text(texto(o), fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                            subtexto(o)?.let { Text(it, fontSize = 13.sp, color = TintaSuave) }
                        }
                    }
                }
                pie?.invoke(this)
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onCerrar) { Text("No, volver") } },
    )
}

/** Confirmación de una acción delicada con la contraseña de quien tiene la sesión (RN-31). */
@Composable
fun DialogoContrasena(titulo: String, explicacion: String, accion: String, onConfirmar: (String) -> String?, onCerrar: () -> Unit) {
    var clave by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    AlertDialog(
        onDismissRequest = onCerrar,
        title = { Text(titulo) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(explicacion)
                CampoClave(clave, { clave = it; error = null }, "Su contraseña", error)
            }
        },
        confirmButton = { Button(onClick = { error = onConfirmar(clave) }, enabled = clave.isNotEmpty()) { Text(accion) } },
        dismissButton = { TextButton(onClick = onCerrar) { Text("No, volver") } },
    )
}

/** Confirmación simple (sí / no, volver). */
@Composable
fun DialogoConfirmar(titulo: String, texto: String, accion: String, onConfirmar: () -> Unit, onCerrar: () -> Unit) {
    AlertDialog(
        onDismissRequest = onCerrar, title = { Text(titulo) }, text = { Text(texto) },
        confirmButton = { Button(onClick = onConfirmar) { Text(accion) } },
        dismissButton = { TextButton(onClick = onCerrar) { Text("No, volver") } },
    )
}

/** Calendario; solo deja elegir hoy o días anteriores cuando [soloPasado] (RN-17). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DialogoFecha(inicial: LocalDate?, hoy: LocalDate, onElegir: (LocalDate) -> Unit, onCerrar: () -> Unit, soloPasado: Boolean = true, titulo: String? = null) {
    val limite = hoy.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
    val estado = rememberDatePickerState(
        initialSelectedDateMillis = (inicial ?: hoy).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
        selectableDates = object : SelectableDates {
            override fun isSelectableDate(utcTimeMillis: Long) = !soloPasado || utcTimeMillis <= limite
            override fun isSelectableYear(year: Int) = !soloPasado || year <= hoy.year
        },
    )
    DatePickerDialog(
        onDismissRequest = onCerrar,
        confirmButton = {
            TextButton(onClick = {
                estado.selectedDateMillis?.let { onElegir(Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate()) }
                onCerrar()
            }) { Text("Elegir") }
        },
        dismissButton = { TextButton(onClick = onCerrar) { Text("No, volver") } },
    ) {
        DatePicker(state = estado, showModeToggle = false,
            title = titulo?.let { { Text(it, fontSize = 18.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 24.dp, top = 16.dp)) } })
    }
}

@Composable
fun Separador() = HorizontalDivider(color = VerdeBorde)

/**
 * Botón desplegable de periodo (RF-17): Hoy, Semana, Mes, Todo o Rango de fechas (desde y hasta,
 * puede abarcar varios meses). Se usa en Jornadas, Pagos, Informes, Comprobante y Bitácora.
 */
@Composable
fun SelectorPeriodo(periodo: com.finca.pagopeones.core.Periodo, hoy: LocalDate, onCambio: (com.finca.pagopeones.core.Periodo) -> Unit,
                    modifier: Modifier = Modifier, conTodo: Boolean = true) {
    var ver by remember { mutableStateOf(false) }
    var desde by remember { mutableStateOf<LocalDate?>(null) }
    var pedirHasta by remember { mutableStateOf(false) }
    BotonSecundario("Periodo: ${periodo.tipo.nombre} ▾", { ver = true }, modifier)
    val tipos = com.finca.pagopeones.core.TipoPeriodo.entries.filter { conTodo || it != com.finca.pagopeones.core.TipoPeriodo.TODO }
    if (ver) DialogoLista("Periodo", tipos, { it.nombre }, { t ->
        ver = false
        if (t == com.finca.pagopeones.core.TipoPeriodo.RANGO) { desde = periodo.desde ?: hoy.withDayOfMonth(1); pedirHasta = false }
        else onCambio(com.finca.pagopeones.core.Periodo.de(t, hoy))
    }, { ver = false }, subtexto = { t ->
        if (t == com.finca.pagopeones.core.TipoPeriodo.RANGO) "Desde y hasta, puede abarcar varios meses"
        else com.finca.pagopeones.core.Periodo.de(t, hoy).texto.substringAfter(" · ", "")
    })
    val d = desde
    if (d != null) {
        if (!pedirHasta) {
            DialogoFecha(d, hoy, { desde = it; pedirHasta = true }, { if (!pedirHasta) desde = null }, titulo = "Desde")
        } else {
            DialogoFecha(hoy, hoy, { h ->
                onCambio(if (d.isAfter(h)) com.finca.pagopeones.core.Periodo.rango(h, d) else com.finca.pagopeones.core.Periodo.rango(d, h))
                desde = null
            }, { desde = null }, titulo = "Hasta")
        }
    }
}

/** Botón desplegable para elegir un trabajador o «Todos». */
@Composable
fun SelectorTrabajador(
    trabajadores: List<com.finca.pagopeones.data.Trabajador>, elegido: Long?, onCambio: (Long?) -> Unit,
    modifier: Modifier = Modifier, permitirTodos: Boolean = true,
) {
    var ver by remember { mutableStateOf(false) }
    BotonSecundario((trabajadores.firstOrNull { it.id == elegido }?.nombre ?: if (permitirTodos) "Todos" else "Elegir") + " ▾", { ver = true }, modifier)
    if (ver) DialogoLista("Trabajador", (if (permitirTodos) listOf<com.finca.pagopeones.data.Trabajador?>(null) else emptyList()) + trabajadores,
        { it?.nombreCompleto ?: "Todos los trabajadores" }, { onCambio(it?.id); ver = false }, { ver = false },
        subtexto = { t -> if (t != null && !t.activo) "Inactivo" else null })
}
