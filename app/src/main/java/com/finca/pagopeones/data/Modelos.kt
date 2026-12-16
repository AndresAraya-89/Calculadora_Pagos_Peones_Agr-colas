package com.finca.pagopeones.data

import com.finca.pagopeones.core.Labor
import com.finca.pagopeones.core.ResultadoJornada
import com.finca.pagopeones.core.Tarifa
import com.finca.pagopeones.core.TipoJornada
import java.math.BigDecimal
import java.time.LocalDate
import java.time.LocalDateTime

data class Usuario(
    val id: Long,
    val uuid: String,
    val nombreCompleto: String,
    val usuario: String,
    val administrador: Boolean,
    /** Tiene contraseña en este celular (RN-37). */
    val activada: Boolean,
    /** No está desactivada por el administrador general (RF-75). */
    val activo: Boolean,
    val debeCambiarClave: Boolean,
    val ultimoIngreso: LocalDateTime?,
) {
    val nombre: String get() = nombreCompleto.substringBefore(' ')
    val tipo: String get() = if (administrador) "administrador general" else "personal"
    val estado: String
        get() = when {
            !activo -> "desactivada"
            !activada -> "sin activar en este celular"
            debeCambiarClave -> "con contraseña temporal"
            else -> "activa"
        }
}

data class Dispositivo(val uuid: String, val nombre: String, val sociedad: String, val duenoId: Long?)

data class Trabajador(
    val id: Long = 0,
    val uuid: String = "",
    val nombre: String,
    val apellidos: String,
    val telefono: String? = null,
    val fechaRegistro: LocalDate = LocalDate.now(),
    val activo: Boolean = true,
) {
    val nombreCompleto: String get() = "$nombre $apellidos".trim()
}

data class Cultivo(val id: Long, val uuid: String, val nombre: String, val descripcion: String?, val activo: Boolean)

data class Lote(
    val id: Long = 0,
    val uuid: String = "",
    val cultivoId: Long,
    val cultivoNombre: String = "",
    val nombre: String,
    val fechaSiembra: LocalDate? = null,
    val descripcion: String? = null,
    val activo: Boolean = true,
)

data class Grupo(val id: Long, val nombre: String, val orden: Int)

data class Actividad(
    val id: Long,
    val uuid: String,
    val grupoId: Long,
    val grupoNombre: String,
    val grupoOrden: Int,
    val nombre: String,
    val descripcion: String?,
    val general: Boolean,
    val activo: Boolean,
)

data class TarifaGuardada(val id: Long, val uuid: String, val numero: Int, val vigenteDesde: LocalDateTime, val tarifa: Tarifa, val nota: String?)

/** Una jornada en las listas: lo necesario para mostrarla sin abrirla. */
data class JornadaResumen(
    val id: Long,
    val uuid: String,
    val fecha: LocalDate,
    val trabajadorId: Long,
    val trabajador: String,
    val tipo: TipoJornada,
    val horas: BigDecimal,
    val descripcion: String,
    val nota: String?,
    val total: Long,
    /** Número del pago vigente que la incluye; null = pendiente (RN-29). */
    val pagoNumero: Long?,
) {
    val pagada: Boolean get() = pagoNumero != null
}

data class LaborGuardada(val labor: Labor, val cultivoNombre: String, val monto: Long)

data class JornadaDetalle(
    val resumen: JornadaResumen,
    val tarifa: TarifaGuardada,
    val labores: List<LaborGuardada>,
    val resultado: ResultadoJornada,
    val registradaEn: LocalDateTime,
    val registradaPor: String,
    val modificadaEn: LocalDateTime?,
    val modificadaPor: String?,
)

/** Resultado de intentar entrar con usuario y contraseña. */
sealed interface Ingreso {
    data class Correcto(val usuario: Usuario) : Ingreso
    data class Incorrecto(val quedan: Int) : Ingreso
    data class Bloqueado(val hasta: LocalDateTime) : Ingreso
    data object NoExiste : Ingreso
    data object SinActivar : Ingreso
    data object Desactivada : Ingreso
}

/** Lo que se le debe a un trabajador en un periodo (RF-64, RN-30). */
data class Deuda(val trabajador: Trabajador, val dias: Int, val horas: BigDecimal, val total: Long)

/** Una línea de la bitácora de auditoría (RF-76). */
data class EntradaBitacora(val fechaHora: LocalDateTime, val usuario: String, val accion: String, val detalle: String?)
