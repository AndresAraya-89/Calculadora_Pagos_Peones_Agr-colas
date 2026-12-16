package com.finca.pagopeones

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import com.finca.pagopeones.core.DatoJornada
import com.finca.pagopeones.core.DocumentoPdf
import com.finca.pagopeones.core.Emision
import com.finca.pagopeones.core.FiltroPago
import com.finca.pagopeones.core.Plantillas
import com.finca.pagopeones.core.Tarifa
import com.finca.pagopeones.core.segun
import com.finca.pagopeones.data.Archivos
import com.finca.pagopeones.data.PdfPlanilla
import java.io.File
import com.finca.pagopeones.core.Acceso
import com.finca.pagopeones.core.Calculo
import com.finca.pagopeones.core.Formato
import com.finca.pagopeones.core.Horas
import com.finca.pagopeones.core.Jornada
import com.finca.pagopeones.core.Labor
import com.finca.pagopeones.core.Periodo
import com.finca.pagopeones.core.ResultadoJornada
import com.finca.pagopeones.core.Seguridad
import com.finca.pagopeones.core.TipoJornada
import com.finca.pagopeones.core.TipoPeriodo
import com.finca.pagopeones.data.Ingreso
import com.finca.pagopeones.data.Lote
import com.finca.pagopeones.data.Planilla
import com.finca.pagopeones.data.PlanillaDb
import com.finca.pagopeones.data.TarifaGuardada
import com.finca.pagopeones.data.Trabajador
import com.finca.pagopeones.data.Usuario
import java.math.BigDecimal
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime

enum class Pantalla {
    INICIO, JORNADA_EDITAR, JORNADAS, JORNADA, TRABAJADORES, TRABAJADOR, CULTIVOS, LOTE, ACTIVIDADES,
    TARIFAS, TARIFA_NUEVA, MI_CUENTA, CUENTAS,
    COMPROBANTE, PAGOS, ESTADO_CUENTA, INFORMES, VISTA_PDF, ADMINISTRACION, BITACORA, AYUDA,
}

/** Qué comprobante se está viendo: el pendiente de un trabajador en un periodo, o un pago guardado. */
sealed interface VistaComprobante {
    data class Pendiente(val trabajadorId: Long, val periodo: Periodo) : VistaComprobante
    data class Pagado(val pagoId: Long) : VistaComprobante
}

/** Lo que se está digitando de una jornada (nueva o en corrección). Nada se guarda hasta «Guardar jornada». */
class EditorJornada(
    val id: Long?,
    /** Nueva: la vigente. Corrección: la original de la jornada (RF-20). */
    val tarifa: TarifaGuardada,
    fecha: LocalDate,
    trabajador: Trabajador?,
    tipo: TipoJornada = TipoJornada.NORMAL,
    horas: BigDecimal = tarifa.tarifa.horasBase,
    labores: List<Labor> = emptyList(),
    nota: String = "",
) {
    var fecha by mutableStateOf(fecha)
    var trabajador by mutableStateOf(trabajador)
    var tipo by mutableStateOf(tipo)
    var horas by mutableStateOf(horas)
    var labores by mutableStateOf(labores)
    var nota by mutableStateOf(nota)

    val cuadre get() = Jornada.cuadre(labores, horas)
    val resultado: ResultadoJornada get() = Calculo.calcular(tipo, horas, tarifa.tarifa)

    /** Monto de cada labor; solo cuando las horas cuadran (RN-11). */
    val montos: List<Long>? get() = if (labores.isNotEmpty() && cuadre.cuadra) Jornada.repartir(resultado.total, labores.map { it.horas }) else null

    /** Mensajes en lenguaje sencillo (RF-08); vacía si se puede guardar. */
    val errores: List<String>
        get() = buildList {
            if (trabajador == null) add("Elija el trabajador.")
            if (labores.isEmpty()) add("Agregue al menos una labor (lote y actividad).")
            else {
                val dif = cuadre.diferencia
                if (dif.signum() > 0) add("Faltan ${Formato.horas(dif)} por asignar a las actividades.")
                if (dif.signum() < 0) add("Las actividades suman ${Formato.horas(cuadre.asignadas)} y el día tiene ${Formato.horas(horas)}.")
            }
            if (nota.length > 200) add("La nota no puede pasar de 200 caracteres.")
        }

    fun cambiarHorasDia(delta: BigDecimal) {
        val n = horas + delta
        if (Horas.error(n) == null) horas = n
    }

    fun agregar(l: Labor) { labores = Jornada.agregar(labores, l) }

    fun cambiarHorasLabor(i: Int, delta: BigDecimal) {
        val n = labores[i].horas + delta
        if (n >= Horas.MEDIA && n <= Horas.MAXIMO) labores = labores.toMutableList().also { it[i] = it[i].copy(horas = n) }
    }

    fun quitar(i: Int) { labores = labores.toMutableList().also { it.removeAt(i) } }

    fun horasSugeridas(): BigDecimal = Jornada.horasSugeridas(labores, horas)
}

class PlanillaViewModel(app: Application) : AndroidViewModel(app) {
    val planilla: Planilla = PlanillaDb(app).planilla()

    fun hoy(): LocalDate = LocalDate.now()

    /** Sube cada vez que algo cambia en la base de datos, para que las pantallas vuelvan a leer. */
    var version by mutableIntStateOf(0)
        private set

    fun recargar() { version++ }

    // ───────── Configuración inicial (RF-68) ─────────

    var paso by mutableStateOf(planilla.pasoConfiguracion())
        private set
    /** Contraseña temporal recién generada: se muestra una sola vez (RN-36). */
    var temporalMostrada by mutableStateOf<String?>(null)
        private set
    /** Código de recuperación recién generado: se muestra una sola vez (RF-72). */
    var codigoMostrado by mutableStateOf<String?>(null)
        private set

    fun generarTemporal(usuarioId: Long, porId: Long?) {
        temporalMostrada = planilla.contrasenaTemporal(usuarioId, porId)
        recargar()
    }

    /** Entra con la temporal y crea la contraseña propia (RF-77). Devuelve el error o null. */
    fun activarConTemporal(usuarioId: Long, temporal: String, nueva: String, repetir: String): String? {
        if (nueva != repetir) return "Las dos contraseñas nuevas no son iguales."
        Seguridad.errorClave(nueva)?.let { return it }
        mensajeAcceso(planilla.verificarClave(usuarioId, temporal.trim()))?.let { return "Contraseña temporal: $it" }
        planilla.cambiarClave(usuarioId, nueva, null)?.let { return it }
        temporalMostrada = null
        paso = planilla.pasoConfiguracion()
        return null
    }

    fun mostrarCodigo() { codigoMostrado = planilla.nuevoCodigoRecuperacion() }

    fun codigoAnotado() {
        codigoMostrado = null
        paso = planilla.pasoConfiguracion()
    }

    fun elegirDueno(usuarioId: Long, nombreCelular: String, sociedad: String): String? = try {
        planilla.elegirDueno(usuarioId, nombreCelular, sociedad)
        paso = planilla.pasoConfiguracion()
        null
    } catch (e: IllegalArgumentException) {
        e.message
    }

    // ───────── Sesión (RF-69, RF-73, RN-31) ─────────

    var sesion by mutableStateOf<Usuario?>(null)
        private set
    var bloqueada by mutableStateOf(false)
        private set
    private var ultimoUso = LocalDateTime.now()

    fun tocar() { if (!bloqueada) ultimoUso = LocalDateTime.now() }

    /** Bloquea la sesión tras 60 minutos sin uso; lo digitado se conserva. */
    fun revisarInactividad() {
        if (sesion != null && !bloqueada && Duration.between(ultimoUso, LocalDateTime.now()) >= Seguridad.SESION_INACTIVA) bloqueada = true
    }

    fun iniciarSesion(usuario: String, clave: String): String? = when (val r = planilla.iniciarSesion(usuario, clave)) {
        is Ingreso.Correcto -> {
            if (sesion?.id != r.usuario.id) { pila = listOf(Pantalla.INICIO); editor = null }
            sesion = r.usuario
            bloqueada = false
            ultimoUso = LocalDateTime.now()
            recargar()
            null
        }
        is Ingreso.Incorrecto -> "Usuario o contraseña incorrectos. Le quedan ${r.quedan} intentos."
        is Ingreso.Bloqueado -> "Cuenta bloqueada por 5 intentos fallidos. Intente de nuevo después de las ${hora(r.hasta)}."
        Ingreso.NoExiste -> "Usuario o contraseña incorrectos."
        Ingreso.SinActivar -> "Esa cuenta no está activada en este celular. El administrador general la puede activar."
        Ingreso.Desactivada -> "Esa cuenta está desactivada."
    }

    fun desbloquear(clave: String): String? {
        val u = sesion ?: return null
        mensajeAcceso(planilla.verificarClave(u.id, clave))?.let { return it }
        bloqueada = false
        ultimoUso = LocalDateTime.now()
        return null
    }

    /** Desde la sesión bloqueada: entra otra persona (lo digitado se conserva solo si vuelve la misma). */
    fun cambiarDeCuenta() {
        bloqueada = false
        sesion = null
    }

    fun cerrarSesion() {
        sesion?.let { planilla.cerrarSesion(it.id) }
        sesion = null
        bloqueada = false
        editor = null
        pila = listOf(Pantalla.INICIO)
    }

    /** Cambio obligatorio de la contraseña temporal (RF-77). */
    fun crearClavePropia(nueva: String, repetir: String): String? {
        val u = sesion ?: return null
        if (nueva != repetir) return "Las dos contraseñas no son iguales."
        planilla.cambiarClave(u.id, nueva, null)?.let { return it }
        sesion = planilla.usuario(u.id)
        mensaje = "Contraseña creada. Ya puede usar la aplicación."
        return null
    }

    /** RF-74 */
    fun cambiarMiClave(actual: String, nueva: String, repetir: String): String? {
        val u = sesion ?: return null
        if (nueva != repetir) return "Las dos contraseñas nuevas no son iguales."
        planilla.cambiarClave(u.id, nueva, actual)?.let { return it }
        mensaje = "Contraseña actualizada."
        return null
    }

    /** Recuperación de la cuenta del administrador general con el código del celular (RF-72). */
    fun recuperarAdministrador(codigo: String, nueva: String, repetir: String): String? {
        if (nueva != repetir) return "Las dos contraseñas nuevas no son iguales."
        Seguridad.errorClave(nueva)?.let { return it }
        val nuevoCodigo = planilla.recuperarAdministrador(codigo, nueva) ?: return "El código de recuperación no es correcto."
        codigoMostrado = nuevoCodigo
        return null
    }

    fun nuevoCodigoVisto() { codigoMostrado = null }

    /** Confirma una acción delicada con la contraseña de quien tiene la sesión. null = correcta. */
    fun confirmarClave(clave: String): String? = sesion?.let { mensajeAcceso(planilla.verificarClave(it.id, clave)) } ?: "No hay sesión."

    private fun mensajeAcceso(a: Acceso): String? = when (a) {
        Acceso.Correcto -> null
        is Acceso.Incorrecto -> "Contraseña incorrecta. Le quedan ${a.quedan} intentos."
        is Acceso.Bloqueado -> "Cuenta bloqueada por 5 intentos fallidos, hasta las ${hora(a.hasta)}."
        Acceso.SinActivar -> "La cuenta no está activada en este celular."
    }

    private fun hora(f: LocalDateTime) = Formato.fechaHora(f).substringAfter(' ')

    // ───────── Navegación ─────────

    var pila by mutableStateOf(listOf(Pantalla.INICIO))
        private set
    val pantalla: Pantalla get() = pila.last()

    /** Mensaje corto para mostrar en la siguiente pantalla («Jornada guardada», «Contraseña actualizada»). */
    var mensaje by mutableStateOf<String?>(null)

    fun ir(p: Pantalla) { pila = pila + p }
    fun atras() { if (pila.size > 1) pila = pila.dropLast(1) }
    fun alInicio() { pila = listOf(Pantalla.INICIO) }
    private fun reemplazar(p: Pantalla) { pila = pila.dropLast(1) + p }

    // ───────── Jornadas ─────────

    var editor by mutableStateOf<EditorJornada?>(null)
        private set
    var jornadaId by mutableStateOf<Long?>(null)
        private set
    /** Jornada que ya tiene el trabajador en la fecha elegida (RN-12, RF-16). */
    var conflicto by mutableStateOf<Long?>(null)
        private set

    fun nuevaJornada() {
        editor = EditorJornada(null, planilla.tarifaVigente(), hoy(), null)
        conflicto = null
        ir(Pantalla.JORNADA_EDITAR)
    }

    fun abrirJornada(id: Long) {
        jornadaId = id
        ir(Pantalla.JORNADA)
    }

    fun corregirJornada(id: Long) {
        val j = planilla.jornada(id) ?: return
        editor = EditorJornada(id, j.tarifa, j.resumen.fecha, planilla.trabajador(j.resumen.trabajadorId), j.resumen.tipo,
            j.resumen.horas, j.labores.map { it.labor }, j.resumen.nota ?: "")
        conflicto = null
        if (pantalla == Pantalla.JORNADA_EDITAR) reemplazar(Pantalla.JORNADA_EDITAR) else ir(Pantalla.JORNADA_EDITAR)
    }

    fun elegirTrabajador(t: Trabajador) {
        val e = editor ?: return
        e.trabajador = t
        revisarConflicto()
    }

    fun elegirFecha(f: LocalDate) {
        val e = editor ?: return
        e.fecha = f
        revisarConflicto()
    }

    private fun revisarConflicto() {
        val e = editor ?: return
        val t = e.trabajador ?: return
        conflicto = planilla.jornadaDe(t.id, e.fecha)?.takeIf { it != e.id }
    }

    /** «No, volver» en el aviso de jornada repetida: se quita el trabajador para elegir otro. */
    fun descartarConflicto() {
        conflicto = null
        editor?.trabajador = null
    }

    /** Abre la jornada que ya existía: para corregirla si está pendiente, o su detalle si está pagada. */
    fun abrirConflicto() {
        val id = conflicto ?: return
        conflicto = null
        if (planilla.jornada(id)?.resumen?.pagada == true) {
            editor = null
            jornadaId = id
            reemplazar(Pantalla.JORNADA)
        } else {
            corregirJornada(id)
        }
    }

    fun guardarJornada(): String? {
        val e = editor ?: return null
        val u = sesion ?: return null
        e.errores.firstOrNull()?.let { return it }
        return try {
            val id = planilla.guardarJornada(e.id, e.trabajador!!.id, e.fecha, e.tipo, e.horas, e.labores, e.nota, u.id)
            mensaje = if (e.id == null) "Jornada N.º $id guardada." else "Jornada N.º $id corregida."
            editor = null
            jornadaId = id
            reemplazar(Pantalla.JORNADA)
            recargar()
            null
        } catch (ex: Exception) {
            ex.message ?: "No se pudo guardar la jornada."
        }
    }

    fun eliminarJornada(id: Long): String? = try {
        planilla.eliminarJornada(id, sesion!!.id)
        mensaje = "Jornada N.º $id eliminada."
        atras()
        recargar()
        null
    } catch (ex: Exception) {
        ex.message
    }

    // Filtros del historial: se recuerdan al volver a la pantalla (RF-17)
    var periodo by mutableStateOf(Periodo.de(TipoPeriodo.SEMANA, LocalDate.now()))
    var trabajadorFiltro by mutableStateOf<Long?>(null)

    // ───────── Catálogos ─────────

    var trabajadorEditado by mutableStateOf<Trabajador?>(null)
        private set
    var loteEditado by mutableStateOf<Lote?>(null)
        private set

    fun editarTrabajador(t: Trabajador?) {
        trabajadorEditado = t
        ir(Pantalla.TRABAJADOR)
    }

    fun guardarTrabajador(t: Trabajador): String? {
        planilla.erroresTrabajador(t).firstOrNull()?.let { return it }
        val id = planilla.guardarTrabajador(t, sesion!!.id)
        if (t.id != 0L && planilla.trabajador(id)!!.activo != t.activo) planilla.cambiarEstadoTrabajador(id, t.activo, sesion!!.id)
        mensaje = if (t.id == 0L) "${t.nombreCompleto} registrado." else "Cambios guardados."
        // Si se registró desde la jornada, queda elegido
        val e = editor
        atras()
        if (t.id == 0L && e != null && pantalla == Pantalla.JORNADA_EDITAR) elegirTrabajador(planilla.trabajador(id)!!)
        recargar()
        return null
    }

    fun editarLote(l: Lote) {
        loteEditado = l
        ir(Pantalla.LOTE)
    }

    fun guardarLote(l: Lote): String? {
        planilla.erroresLote(l).firstOrNull()?.let { return it }
        planilla.guardarLote(l, sesion!!.id)
        mensaje = if (l.id == 0L) "Lote ${l.nombre.trim()} creado." else "Cambios guardados."
        atras()
        recargar()
        return null
    }

    fun crearActividad(nombre: String, grupoId: Long, general: Boolean, cultivos: List<Long>): Pair<Long?, String?> = try {
        val id = planilla.crearActividad(nombre, grupoId, general, cultivos, sesion!!.id)
        recargar()
        id to null
    } catch (e: IllegalArgumentException) {
        null to e.message
    }

    fun crearTarifa(t: Tarifa, nota: String): String? = try {
        val id = planilla.crearTarifa(t, nota, sesion!!.id)
        mensaje = "Tarifa N.º ${planilla.tarifa(id).numero} vigente desde hoy. Las jornadas ya guardadas conservan su tarifa."
        atras()
        recargar()
        null
    } catch (e: IllegalArgumentException) {
        e.message
    }

    // ───────── Cuentas (RF-71, RF-75) ─────────

    fun cambiarEstadoCuenta(usuarioId: Long, activa: Boolean) {
        planilla.cambiarEstadoCuenta(usuarioId, activa, sesion!!.id)
        recargar()
    }

    fun restablecer(usuarioId: Long) {
        temporalMostrada = planilla.contrasenaTemporal(usuarioId, sesion!!.id)
        recargar()
    }

    fun temporalVista() { temporalMostrada = null }

    // ───────── Comprobantes y pagos (RF-61 a RF-66, RF-82, RF-83) ─────────

    var comprobante by mutableStateOf<VistaComprobante?>(null)
        private set

    fun abrirComprobantePendiente(trabajadorId: Long, periodo: Periodo) {
        comprobante = VistaComprobante.Pendiente(trabajadorId, periodo)
        ir(Pantalla.COMPROBANTE)
    }

    fun cambiarPeriodoComprobante(periodo: Periodo) {
        val c = comprobante as? VistaComprobante.Pendiente ?: return
        comprobante = c.copy(periodo = periodo)
    }

    fun abrirPago(pagoId: Long) {
        comprobante = VistaComprobante.Pagado(pagoId)
        ir(Pantalla.COMPROBANTE)
    }

    fun abrirPagoNumero(numero: Long) { planilla.pagoPorNumero(numero)?.let { abrirPago(it.id) } }

    /** Firma y ejecuta el pago de lo pendiente (RF-63); la contraseña ya se confirmó. */
    fun ejecutarPago(): String? {
        val c = comprobante as? VistaComprobante.Pendiente ?: return null
        return try {
            val ids = planilla.pendientes(c.trabajadorId, c.periodo).map { it.id }
            val id = planilla.ejecutarPago(c.trabajadorId, ids, sesion!!.id)
            val p = planilla.pago(id)!!
            mensaje = "Pago N.º ${p.numero} de ${Formato.colones(p.total)} guardado. Las jornadas quedaron pagadas."
            comprobante = VistaComprobante.Pagado(id)
            recargar()
            null
        } catch (e: Exception) {
            e.message ?: "No se pudo guardar el pago."
        }
    }

    fun anularPago(motivo: String): String? {
        val c = comprobante as? VistaComprobante.Pagado ?: return null
        return try {
            val p = planilla.pago(c.pagoId)!!
            planilla.anularPago(c.pagoId, motivo, sesion!!.id)
            mensaje = "Pago N.º ${p.numero} anulado. ${if (p.dias == 1) "La jornada vuelve" else "Las ${p.dias} jornadas vuelven"} a estar pendiente${if (p.dias == 1) "" else "s"}."
            recargar()
            null
        } catch (e: Exception) {
            e.message
        }
    }

    // Filtros de Pagos realizados y del estado de cuenta
    var periodoPagos by mutableStateOf(Periodo.de(TipoPeriodo.MES, LocalDate.now()))
    var trabajadorPagos by mutableStateOf<Long?>(null)
    var porDiasPagados by mutableStateOf(false)
    var filtroEstado by mutableStateOf(FiltroPago.TODAS)

    fun abrirEstadoCuenta(trabajadorId: Long) {
        trabajadorPagos = trabajadorId
        ir(Pantalla.ESTADO_CUENTA)
    }

    // ───────── Informes y PDF (RF-79 a RF-81, RF-83, RF-84) ─────────

    var periodoInforme by mutableStateOf(Periodo.de(TipoPeriodo.MES, LocalDate.now()))
    var trabajadorInforme by mutableStateOf<Long?>(null)
    var estadoInforme by mutableStateOf(FiltroPago.TODAS)
    var conAnexo by mutableStateOf(true)

    var pdf by mutableStateOf<File?>(null)
        private set

    fun emision(): Emision {
        val d = planilla.dispositivo()
        val u = sesion!!
        return Emision(d.sociedad, "${u.nombreCompleto} (${u.usuario})", LocalDateTime.now(), d.nombre)
    }

    /** Fechas reales de un periodo: en «Todo», de la primera a la última jornada. */
    fun limites(periodo: Periodo, jornadas: List<DatoJornada>): Pair<LocalDate, LocalDate> =
        (periodo.desde ?: jornadas.minOfOrNull { it.fecha } ?: hoy()) to (periodo.hasta ?: jornadas.maxOfOrNull { it.fecha } ?: hoy())

    /** Arma el PDF en la carpeta temporal y abre la vista previa (RF-80); queda en la bitácora. */
    fun verPdf(doc: DocumentoPdf): String? = try {
        Archivos.limpiar(getApplication())
        pdf = PdfPlanilla.crear(getApplication(), doc)
        planilla.anotar(sesion!!.id, "generó el PDF «${doc.titulo}» (${doc.subtitulo})")
        ir(Pantalla.VISTA_PDF)
        null
    } catch (e: Exception) {
        "No se pudo armar el PDF: ${e.message}"
    }

    fun documentoInforme(): DocumentoPdf {
        val todas = planilla.datosJornadas(periodoInforme, trabajadorInforme)
        val js = todas.segun(estadoInforme)
        val (desde, hasta) = limites(periodoInforme, todas)
        val labores = planilla.datosLabores(periodoInforme, trabajadorInforme)
        val e = emision()
        val t = trabajadorInforme
        return if (t != null) {
            val nombre = planilla.trabajador(t)!!.nombreCompleto
            Plantillas.estadoDeCuenta(nombre, js, labores,
                planilla.pagos(Periodo.rango(desde, hasta), t, porDiasPagados = true), desde, hasta, e)
        } else {
            val filtros = "Trabajadores: todos · Jornadas: " + when (estadoInforme) {
                FiltroPago.TODAS -> "todas (pendientes y pagadas)"
                FiltroPago.PENDIENTES -> "solo pendientes"
                FiltroPago.PAGADAS -> "solo pagadas"
            }
            Plantillas.informeGeneral(js, labores, planilla.pagos(Periodo.rango(desde, hasta)), desde, hasta, filtros,
                planilla.tarifasUsadas(js.map { it.id }), conAnexo, e)
        }
    }

    fun documentoEstadoCuenta(trabajadorId: Long, periodo: Periodo): DocumentoPdf {
        val js = planilla.datosJornadas(periodo, trabajadorId)
        val (desde, hasta) = limites(periodo, js)
        return Plantillas.estadoDeCuenta(planilla.trabajador(trabajadorId)!!.nombreCompleto, js,
            planilla.datosLabores(periodo, trabajadorId), planilla.pagos(Periodo.rango(desde, hasta), trabajadorId, porDiasPagados = true), desde, hasta, emision())
    }

    // ───────── Administración (RF-52, RF-67) ─────────

    fun cambiarSociedad(nombre: String): String? = try {
        planilla.cambiarSociedad(nombre, sesion!!.id); recargar(); mensaje = "Nombre de la sociedad guardado."; null
    } catch (e: IllegalArgumentException) { e.message }

    fun cambiarNombreCelular(nombre: String): String? = try {
        planilla.cambiarNombreCelular(nombre, sesion!!.id); recargar(); mensaje = "Nombre del celular guardado."; null
    } catch (e: IllegalArgumentException) { e.message }
}
