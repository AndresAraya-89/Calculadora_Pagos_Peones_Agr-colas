package com.finca.pagopeones.core

import java.security.MessageDigest
import java.security.SecureRandom
import java.time.Duration
import java.time.LocalDateTime
import java.util.Base64
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

/** Contraseña guardada: solo su huella PBKDF2 y la sal (RN-32, RNF-07). */
data class Clave(val hash: String, val sal: String)

/** Lo que importa de una cuenta para verificar su contraseña. */
data class EstadoAcceso(
    val clave: Clave?,
    val intentosFallidos: Int = 0,
    val bloqueadoHasta: LocalDateTime? = null,
)

/** Resultado de un intento de entrar o de confirmar con la contraseña. */
sealed interface Acceso {
    data object Correcto : Acceso
    data class Incorrecto(val quedan: Int) : Acceso
    data class Bloqueado(val hasta: LocalDateTime) : Acceso
    /** La cuenta todavía no se ha activado en este celular (RN-37). */
    data object SinActivar : Acceso
}

/**
 * Contraseñas de las cuentas locales (Módulo 11): huella PBKDF2-HMAC-SHA256 con sal,
 * bloqueo de 5 minutos tras 5 intentos fallidos, contraseñas temporales y código de recuperación.
 */
object Seguridad {
    const val MINIMO = 8
    const val MAX_FALLOS = 5
    val BLOQUEO: Duration = Duration.ofMinutes(5)
    /** La sesión se bloquea tras 60 minutos sin uso (RN-31). */
    val SESION_INACTIVA: Duration = Duration.ofMinutes(60)
    private const val ITERACIONES = 20_000

    /** Letras y números sin los que se confunden al dictarlos: 0 O 1 l I (RN-36). */
    const val ALFABETO_TEMPORAL = "abcdefghijkmnopqrstuvwxyzABCDEFGHJKLMNPQRSTUVWXYZ23456789"
    private val azar = SecureRandom()

    /** null si la contraseña sirve; si no, el motivo (RN-32). */
    fun errorClave(clave: String): String? = when {
        clave.length < MINIMO -> "La contraseña debe tener al menos $MINIMO caracteres."
        clave.none { it.isLetter() } -> "La contraseña debe tener al menos una letra."
        clave.none { it.isDigit() } -> "La contraseña debe tener al menos un número."
        else -> null
    }

    fun nuevaSal(): String = ByteArray(16).also { azar.nextBytes(it) }.let { Base64.getEncoder().encodeToString(it) }

    fun huella(texto: String, sal: String): String {
        val spec = PBEKeySpec(texto.toCharArray(), Base64.getDecoder().decode(sal), ITERACIONES, 256)
        val bytes = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
        return Base64.getEncoder().encodeToString(bytes)
    }

    fun proteger(texto: String): Clave = nuevaSal().let { Clave(huella(texto, it), it) }

    fun coincide(texto: String, c: Clave): Boolean =
        MessageDigest.isEqual(huella(texto, c.sal).toByteArray(), c.hash.toByteArray())

    /** Contraseña temporal de 10 caracteres con letras y números (RN-36). */
    fun temporal(): String {
        while (true) {
            val t = String(CharArray(10) { ALFABETO_TEMPORAL[azar.nextInt(ALFABETO_TEMPORAL.length)] })
            if (t.any { it.isLetter() } && t.any { it.isDigit() }) return t
        }
    }

    /** Código de recuperación del celular (RF-72): 12 caracteres en grupos de 4, «ab3K-7mPq-x9Rt». */
    fun codigoRecuperacion(): String =
        String(CharArray(12) { ALFABETO_TEMPORAL[azar.nextInt(ALFABETO_TEMPORAL.length)] }).chunked(4).joinToString("-")

    /** El código se compara sin guiones, espacios ni mayúsculas. */
    fun normalizarCodigo(codigo: String): String = codigo.filter { it.isLetterOrDigit() }

    fun bloqueado(e: EstadoAcceso, ahora: LocalDateTime): Boolean = e.bloqueadoHasta?.isAfter(ahora) == true

    /**
     * Verifica la contraseña. Al quinto fallo seguido, la cuenta se bloquea 5 minutos.
     * Devuelve el resultado y el estado nuevo, que hay que guardar.
     */
    fun verificar(e: EstadoAcceso, clave: String, ahora: LocalDateTime): Pair<Acceso, EstadoAcceso> {
        val guardada = e.clave ?: return Acceso.SinActivar to e
        if (bloqueado(e, ahora)) return Acceso.Bloqueado(e.bloqueadoHasta!!) to e
        if (coincide(clave, guardada)) return Acceso.Correcto to e.copy(intentosFallidos = 0, bloqueadoHasta = null)
        val fallos = e.intentosFallidos + 1
        if (fallos >= MAX_FALLOS) {
            val hasta = ahora.plus(BLOQUEO)
            return Acceso.Bloqueado(hasta) to e.copy(intentosFallidos = 0, bloqueadoHasta = hasta)
        }
        return Acceso.Incorrecto(MAX_FALLOS - fallos) to e.copy(intentosFallidos = fallos, bloqueadoHasta = null)
    }
}
