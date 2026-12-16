package com.finca.pagopeones.data

import com.finca.pagopeones.core.Acceso
import com.finca.pagopeones.core.Busqueda
import com.finca.pagopeones.core.Catalogo
import com.finca.pagopeones.core.Clave
import com.finca.pagopeones.core.Comprobante
import com.finca.pagopeones.core.DatoJornada
import com.finca.pagopeones.core.DatoLabor
import com.finca.pagopeones.core.DatoPago
import com.finca.pagopeones.core.EstadoAcceso
import com.finca.pagopeones.core.Formato
import com.finca.pagopeones.core.Jornada
import com.finca.pagopeones.core.Labor
import com.finca.pagopeones.core.LineaComprobante
import com.finca.pagopeones.core.ModoRedondeo
import com.finca.pagopeones.core.Periodo
import com.finca.pagopeones.core.ResultadoJornada
import com.finca.pagopeones.core.Seguridad
import com.finca.pagopeones.core.Tarifa
import com.finca.pagopeones.core.TipoJornada
import com.finca.pagopeones.core.Uuids
import java.math.BigDecimal
import java.time.LocalDate
import java.time.LocalDateTime

/**
 * Todo lo que la aplicación guarda y lee de la base de datos local (sin internet).
 * El cálculo vive en el módulo core; aquí solo se guarda lo que core calculó.
 * [ahora] se puede cambiar en las pruebas.
 */
class Planilla(private val bd: Bd, private val ahora: () -> LocalDateTime = { LocalDateTime.now() }) {

    private fun marca(): String = ahora().withNano(0).toString()
    private fun hoy(): LocalDate = ahora().toLocalDate()

    // ───────────────────────── Datos iniciales (ERS Apéndice C.4) ─────────────────────────

    /** Primera apertura: cuentas, cultivos, grupos, actividades, el dispositivo y la tarifa N.º 1. */
    fun cargarDatosIniciales(nombreCelular: String) = bd.transaccion {
        Catalogo.CUENTAS.forEach {
            bd.insertar("INSERT INTO usuarios (uuid, nombre_completo, usuario, rol) VALUES (?, ?, ?, ?)",
                it.uuid, it.nombreCompleto, it.usuario, if (it.administrador) "administrador" else "personal")
        }
        val cultivos = Catalogo.CULTIVOS.associate {
            it.nombre to bd.insertar("INSERT INTO cultivos (uuid, nombre) VALUES (?, ?)", it.uuid, it.nombre)
        }
        val grupos = Catalogo.GRUPOS.associate {
            it.nombre to bd.insertar("INSERT INTO grupos_actividad (uuid, nombre, orden) VALUES (?, ?, ?)", it.uuid, it.nombre, it.orden)
        }
        Catalogo.ACTIVIDADES.forEach { a ->
            val id = bd.insertar("INSERT INTO actividades (uuid, grupo_id, nombre, descripcion, general) VALUES (?, ?, ?, ?, ?)",
                a.uuid, grupos.getValue(a.grupo), a.nombre, a.descripcion, if (a.general) 1 else 0)
            a.cultivos.forEach { c -> bd.ejecutar("INSERT INTO cultivo_actividades (cultivo_id, actividad_id) VALUES (?, ?)", cultivos.getValue(c), id) }
        }
        bd.ejecutar("INSERT INTO dispositivo (id, uuid, nombre, sociedad, creado_en) VALUES (1, ?, ?, ?, ?)",
            Uuids.nuevo(), nombreCelular, Catalogo.SOCIEDAD, marca())
        val admin = bd.entero("SELECT id FROM usuarios WHERE rol = 'administrador'")
        insertarTarifa(Tarifa(), "Valores de la versión 1.0", admin)
    }

    // ───────────────────────── Dispositivo y configuración inicial (RF-68) ─────────────────────────

    fun dispositivo(): Dispositivo = bd.uno("SELECT uuid, nombre, sociedad, dueno_id FROM dispositivo WHERE id = 1") {
        Dispositivo(it.texto(0), it.texto(1), it.texto(2), it.enteroONulo(3))
    }!!

    /** Pasos del asistente de configuración inicial; [LISTA] cuando ya terminó. */
    enum class PasoConfiguracion { ADMINISTRADOR, CODIGO, DUENO, CLAVE_DUENO, LISTA }

    fun pasoConfiguracion(): PasoConfiguracion {
        val admin = administrador()
        if (!admin.activada || admin.debeCambiarClave) return PasoConfiguracion.ADMINISTRADOR
        if (bd.entero("SELECT COUNT(*) FROM seguridad") == 0L) return PasoConfiguracion.CODIGO
        val dueno = dispositivo().duenoId?.let { usuario(it) } ?: return PasoConfiguracion.DUENO
        if (!dueno.activada || dueno.debeCambiarClave) return PasoConfiguracion.CLAVE_DUENO
        return PasoConfiguracion.LISTA
    }

    /** Paso 3: de quién es el celular, su nombre y la sociedad (RF-52, RF-67). */
    fun elegirDueno(usuarioId: Long, nombreCelular: String, sociedad: String) {
        require(nombreCelular.isNotBlank() && sociedad.isNotBlank()) { "Escriba el nombre del celular y de la sociedad." }
        bd.ejecutar("UPDATE dispositivo SET dueno_id = ?, nombre = ?, sociedad = ? WHERE id = 1", usuarioId, nombreCelular.trim(), sociedad.trim())
        anotar(administrador().id, "configuró el celular «${nombreCelular.trim()}» para ${usuario(usuarioId)!!.nombreCompleto}")
    }

    // ───────────────────────── Cuentas y contraseñas (Módulo 11) ─────────────────────────

    private val COLS_USUARIO = "id, uuid, nombre_completo, usuario, rol, clave_hash, debe_cambiar_clave, activo, ultimo_ingreso"
    private fun leerUsuario(f: Fila) = Usuario(
        id = f.entero(0), uuid = f.texto(1), nombreCompleto = f.texto(2), usuario = f.texto(3),
        administrador = f.texto(4) == "administrador", activada = f.textoONulo(5) != null,
        debeCambiarClave = f.logico(6), activo = f.logico(7), ultimoIngreso = f.textoONulo(8)?.let(LocalDateTime::parse),
    )

    fun usuarios(): List<Usuario> = bd.consultar("SELECT $COLS_USUARIO FROM usuarios ORDER BY rol = 'personal', nombre_completo", leer = ::leerUsuario)
    fun usuario(id: Long): Usuario? = bd.uno("SELECT $COLS_USUARIO FROM usuarios WHERE id = ?", id, leer = ::leerUsuario)
    fun administrador(): Usuario = bd.uno("SELECT $COLS_USUARIO FROM usuarios WHERE rol = 'administrador'", leer = ::leerUsuario)!!

    private fun estadoAcceso(id: Long): EstadoAcceso = bd.uno(
        "SELECT clave_hash, clave_sal, intentos_fallidos, bloqueado_hasta FROM usuarios WHERE id = ?", id,
    ) { f ->
        EstadoAcceso(
            clave = f.textoONulo(0)?.let { Clave(it, f.texto(1)) },
            intentosFallidos = f.entero(2).toInt(),
            bloqueadoHasta = f.textoONulo(3)?.let(LocalDateTime::parse),
        )
    }!!

    private fun guardarIntentos(id: Long, e: EstadoAcceso) =
        bd.ejecutar("UPDATE usuarios SET intentos_fallidos = ?, bloqueado_hasta = ? WHERE id = ?",
            e.intentosFallidos, e.bloqueadoHasta?.withNano(0)?.toString(), id)

    /** Inicio de sesión (RF-69): el usuario no distingue mayúsculas; la contraseña sí. */
    fun iniciarSesion(usuario: String, clave: String): Ingreso {
        val u = bd.uno("SELECT $COLS_USUARIO FROM usuarios WHERE usuario = ?", usuario.trim(), leer = ::leerUsuario)
            ?: return Ingreso.NoExiste
        if (!u.activo) return Ingreso.Desactivada
        return when (val a = verificarClave(u.id, clave)) {
            Acceso.Correcto -> {
                bd.ejecutar("UPDATE usuarios SET ultimo_ingreso = ? WHERE id = ?", marca(), u.id)
                anotar(u.id, "inició sesión")
                Ingreso.Correcto(usuario(u.id)!!)
            }
            is Acceso.Incorrecto -> Ingreso.Incorrecto(a.quedan)
            is Acceso.Bloqueado -> Ingreso.Bloqueado(a.hasta)
            Acceso.SinActivar -> Ingreso.SinActivar
        }
    }

    /** Confirma la contraseña de una cuenta (acciones delicadas, desbloqueo de la sesión); cuenta los fallos. */
    fun verificarClave(usuarioId: Long, clave: String): Acceso {
        val (acceso, nuevo) = Seguridad.verificar(estadoAcceso(usuarioId), clave, ahora())
        guardarIntentos(usuarioId, nuevo)
        return acceso
    }

    /**
     * Activa una cuenta en este celular o le restablece la contraseña (RF-68, RF-71): genera una
     * contraseña temporal, la guarda solo como huella, desbloquea la cuenta y devuelve la temporal
     * para mostrarla una sola vez.
     */
    fun contrasenaTemporal(usuarioId: Long, porId: Long?): String {
        val temporal = Seguridad.temporal()
        val c = Seguridad.proteger(temporal)
        val u = usuario(usuarioId)!!
        bd.ejecutar(
            """UPDATE usuarios SET clave_hash = ?, clave_sal = ?, debe_cambiar_clave = 1, intentos_fallidos = 0,
               bloqueado_hasta = NULL, activada_en = COALESCE(activada_en, ?) WHERE id = ?""",
            c.hash, c.sal, marca(), usuarioId,
        )
        anotar(porId ?: usuarioId, if (u.activada) "restableció la contraseña de ${u.nombreCompleto}" else "activó la cuenta de ${u.nombreCompleto} en este celular")
        return temporal
    }

    /**
     * Guarda la contraseña propia (RF-74, RF-77). Con contraseña temporal no se pide la actual,
     * pero la nueva no puede ser igual a la temporal. Devuelve el error o null si quedó guardada.
     */
    fun cambiarClave(usuarioId: Long, nueva: String, actual: String?): String? {
        Seguridad.errorClave(nueva)?.let { return it }
        val u = usuario(usuarioId)!!
        val guardada = estadoAcceso(usuarioId).clave
        if (u.debeCambiarClave) {
            if (guardada != null && Seguridad.coincide(nueva, guardada)) return "La contraseña nueva no puede ser igual a la temporal."
        } else {
            when (val a = verificarClave(usuarioId, actual ?: "")) {
                Acceso.Correcto -> Unit
                is Acceso.Incorrecto -> return "La contraseña actual no es correcta. Quedan ${a.quedan} intentos."
                is Acceso.Bloqueado -> return "Cuenta bloqueada hasta las ${Formato.fechaHora(a.hasta)}."
                Acceso.SinActivar -> return "La cuenta no está activada en este celular."
            }
        }
        val c = Seguridad.proteger(nueva)
        bd.ejecutar("UPDATE usuarios SET clave_hash = ?, clave_sal = ?, debe_cambiar_clave = 0, intentos_fallidos = 0, bloqueado_hasta = NULL WHERE id = ?",
            c.hash, c.sal, usuarioId)
        anotar(usuarioId, if (u.debeCambiarClave) "creó su contraseña" else "cambió su contraseña")
        return null
    }

    /** Genera el código de recuperación del celular (RF-72) y lo devuelve para mostrarlo una sola vez. */
    fun nuevoCodigoRecuperacion(): String {
        val codigo = Seguridad.codigoRecuperacion()
        val c = Seguridad.proteger(Seguridad.normalizarCodigo(codigo))
        bd.ejecutar("INSERT OR REPLACE INTO seguridad (id, recuperacion_hash, recuperacion_sal) VALUES (1, ?, ?)", c.hash, c.sal)
        return codigo
    }

    fun codigoCorrecto(codigo: String): Boolean {
        val c = bd.uno("SELECT recuperacion_hash, recuperacion_sal FROM seguridad WHERE id = 1") { Clave(it.texto(0), it.texto(1)) } ?: return false
        return Seguridad.coincide(Seguridad.normalizarCodigo(codigo), c)
    }

    /**
     * El administrador general olvidó su contraseña (RF-72): con el código de este celular pone una nueva.
     * Devuelve el código nuevo (el usado deja de servir), o null si el código no es correcto.
     */
    fun recuperarAdministrador(codigo: String, nueva: String): String? {
        if (!codigoCorrecto(codigo)) return null
        require(Seguridad.errorClave(nueva) == null) { Seguridad.errorClave(nueva)!! }
        val admin = administrador()
        val c = Seguridad.proteger(nueva)
        return bd.transaccion {
            bd.ejecutar("UPDATE usuarios SET clave_hash = ?, clave_sal = ?, debe_cambiar_clave = 0, intentos_fallidos = 0, bloqueado_hasta = NULL, activada_en = COALESCE(activada_en, ?) WHERE id = ?",
                c.hash, c.sal, marca(), admin.id)
            anotar(admin.id, "recuperó su cuenta con el código de recuperación")
            nuevoCodigoRecuperacion()
        }
    }

    /** RF-75: el administrador general desactiva o reactiva una cuenta personal; nunca se borra. */
    fun cambiarEstadoCuenta(usuarioId: Long, activa: Boolean, porId: Long) {
        val u = usuario(usuarioId)!!
        require(!u.administrador) { "La cuenta del administrador general no se desactiva." }
        bd.ejecutar("UPDATE usuarios SET activo = ? WHERE id = ?", b(activa), usuarioId)
        anotar(porId, (if (activa) "reactivó" else "desactivó") + " la cuenta de ${u.nombreCompleto}", u.uuid)
    }

    fun cerrarSesion(usuarioId: Long) = anotar(usuarioId, "cerró sesión")

    /** Bitácora de auditoría (RF-76): solo se agregan filas. */
    fun anotar(usuarioId: Long, accion: String, registroUuid: String? = null, detalle: String? = null) {
        bd.insertar("INSERT INTO bitacora (uuid, fecha_hora, usuario_id, accion, registro_uuid, detalle) VALUES (?, ?, ?, ?, ?, ?)",
            Uuids.nuevo(), marca(), usuarioId, accion, registroUuid, detalle)
    }

    // ───────────────────────── Trabajadores (Módulo 4) ─────────────────────────

    private fun leerTrabajador(f: Fila) = Trabajador(f.entero(0), f.texto(1), f.texto(2), f.texto(3), f.textoONulo(4), LocalDate.parse(f.texto(5)), f.logico(6))

    /** Ordenados alfabéticamente (RP-08); sin los inactivos, salvo que se pidan. */
    fun trabajadores(incluirInactivos: Boolean = false): List<Trabajador> = bd.consultar(
        "SELECT id, uuid, nombre, apellidos, telefono, fecha_registro, activo FROM trabajadores" +
            (if (incluirInactivos) "" else " WHERE activo = 1"),
        leer = ::leerTrabajador,
    ).sortedWith(compareBy({ Formato.sinTildes(it.nombre) }, { Formato.sinTildes(it.apellidos) }))

    fun trabajador(id: Long): Trabajador? =
        bd.uno("SELECT id, uuid, nombre, apellidos, telefono, fecha_registro, activo FROM trabajadores WHERE id = ?", id, leer = ::leerTrabajador)

    /** Errores del formulario del trabajador; vacía si se puede guardar. */
    fun erroresTrabajador(t: Trabajador): List<String> = buildList {
        if (t.nombre.isBlank()) add("Escriba el nombre.")
        if (t.apellidos.isBlank()) add("Escriba los apellidos.")
        if (t.telefono != null && !Regex("""^\d{8}$""").matches(t.telefono)) add("El teléfono debe tener 8 dígitos, sin guiones.")
        val repetido = trabajadores(true).any { it.id != t.id && Formato.sinTildes(it.nombreCompleto) == Formato.sinTildes(t.nombreCompleto.trim()) }
        if (repetido) add("Ya hay un trabajador con ese nombre.")
    }

    /** Crea (id = 0) o corrige un trabajador; devuelve su id. */
    fun guardarTrabajador(t: Trabajador, porId: Long): Long {
        val errores = erroresTrabajador(t)
        require(errores.isEmpty()) { errores.joinToString(" ") }
        val tel = t.telefono?.takeIf { it.isNotBlank() }
        return if (t.id == 0L) {
            val uuid = Uuids.nuevo()
            bd.insertar("INSERT INTO trabajadores (uuid, nombre, apellidos, telefono, fecha_registro, activo) VALUES (?, ?, ?, ?, ?, 1)",
                uuid, t.nombre.trim(), t.apellidos.trim(), tel, hoy().toString()).also {
                anotar(porId, "registró al trabajador ${t.nombreCompleto}", uuid)
            }
        } else {
            bd.ejecutar("UPDATE trabajadores SET nombre = ?, apellidos = ?, telefono = ? WHERE id = ?", t.nombre.trim(), t.apellidos.trim(), tel, t.id)
            anotar(porId, "modificó al trabajador ${t.nombreCompleto}", t.uuid)
            t.id
        }
    }

    fun cambiarEstadoTrabajador(id: Long, activo: Boolean, porId: Long) {
        bd.ejecutar("UPDATE trabajadores SET activo = ? WHERE id = ?", if (activo) 1 else 0, id)
        val t = trabajador(id)!!
        anotar(porId, (if (activo) "activó" else "desactivó") + " al trabajador ${t.nombreCompleto}", t.uuid)
    }

    // ───────────────────────── Cultivos, lotes y actividades (Módulo 5) ─────────────────────────

    fun cultivos(): List<Cultivo> = bd.consultar("SELECT id, uuid, nombre, descripcion, activo FROM cultivos ORDER BY nombre") {
        Cultivo(it.entero(0), it.texto(1), it.texto(2), it.textoONulo(3), it.logico(4))
    }

    private fun leerLote(f: Fila) = Lote(f.entero(0), f.texto(1), f.entero(2), f.texto(3), f.texto(4),
        f.textoONulo(5)?.let(LocalDate::parse), f.textoONulo(6), f.logico(7))

    /** Lotes ordenados por cultivo y nombre; [soloUtiles] = lotes activos de cultivos activos (RN-14). */
    fun lotes(soloUtiles: Boolean = false): List<Lote> = bd.consultar(
        """SELECT l.id, l.uuid, l.cultivo_id, c.nombre, l.nombre, l.fecha_siembra, l.descripcion, l.activo
           FROM lotes l JOIN cultivos c ON c.id = l.cultivo_id""" + (if (soloUtiles) " WHERE l.activo = 1 AND c.activo = 1" else ""),
        leer = ::leerLote,
    ).sortedWith(compareBy({ it.cultivoNombre }, { Formato.sinTildes(it.nombre).replace(Regex("\\d+")) { m -> m.value.padStart(6, '0') } }))

    /** «Ñame 3» si ya existen Ñame 1 y Ñame 2 (RF-59). */
    fun nombreSugeridoLote(cultivoId: Long): String {
        val cultivo = cultivos().first { it.id == cultivoId }.nombre
        val nombres = lotes().map { it.nombre.lowercase() }.toSet()
        return generateSequence(1) { it + 1 }.map { "$cultivo $it" }.first { it.lowercase() !in nombres }
    }

    fun erroresLote(l: Lote): List<String> = buildList {
        if (l.nombre.isBlank()) add("Escriba el nombre del lote.")
        if (lotes().any { it.id != l.id && it.nombre.equals(l.nombre.trim(), ignoreCase = true) }) add("Ya hay un lote con ese nombre (RN-22).")
        if (l.fechaSiembra?.isAfter(hoy()) == true) add("La fecha de siembra no puede ser futura.")
    }

    fun guardarLote(l: Lote, porId: Long): Long {
        val errores = erroresLote(l)
        require(errores.isEmpty()) { errores.joinToString(" ") }
        val desc = l.descripcion?.trim()?.takeIf { it.isNotEmpty() }
        return if (l.id == 0L) {
            val uuid = Uuids.nuevo()
            bd.insertar("INSERT INTO lotes (uuid, cultivo_id, nombre, fecha_siembra, descripcion, activo) VALUES (?, ?, ?, ?, ?, 1)",
                uuid, l.cultivoId, l.nombre.trim(), l.fechaSiembra?.toString(), desc).also { anotar(porId, "creó el lote ${l.nombre.trim()}", uuid) }
        } else {
            bd.ejecutar("UPDATE lotes SET nombre = ?, fecha_siembra = ?, descripcion = ?, activo = ? WHERE id = ?",
                l.nombre.trim(), l.fechaSiembra?.toString(), desc, if (l.activo) 1 else 0, l.id)
            anotar(porId, "modificó el lote ${l.nombre.trim()}", l.uuid)
            l.id
        }
    }

    fun grupos(): List<Grupo> = bd.consultar("SELECT id, nombre, orden FROM grupos_actividad ORDER BY orden") { Grupo(it.entero(0), it.texto(1), it.entero(2).toInt()) }

    private val COLS_ACTIVIDAD = """a.id, a.uuid, a.grupo_id, g.nombre, g.orden, a.nombre, a.descripcion, a.general, a.activo
        FROM actividades a JOIN grupos_actividad g ON g.id = a.grupo_id"""
    private fun leerActividad(f: Fila) = Actividad(f.entero(0), f.texto(1), f.entero(2), f.texto(3), f.entero(4).toInt(),
        f.texto(5), f.textoONulo(6), f.logico(7), f.logico(8))

    fun actividades(): List<Actividad> = bd.consultar("SELECT $COLS_ACTIVIDAD ORDER BY g.orden, a.nombre", leer = ::leerActividad)

    /** Actividades activas que sirven en un cultivo: generales o asociadas a él (RN-14, RN-25), por grupo (RN-38). */
    fun actividadesDe(cultivoId: Long): List<Actividad> = bd.consultar(
        """SELECT $COLS_ACTIVIDAD WHERE a.activo = 1 AND (a.general = 1 OR EXISTS (
               SELECT 1 FROM cultivo_actividades ca WHERE ca.actividad_id = a.id AND ca.cultivo_id = ? AND ca.activo = 1))
           ORDER BY g.orden, a.nombre""",
        cultivoId, leer = ::leerActividad,
    )

    /** Cultivos marcados de una actividad propia. */
    fun cultivosDeActividad(actividadId: Long): List<Long> =
        bd.consultar("SELECT cultivo_id FROM cultivo_actividades WHERE actividad_id = ? AND activo = 1", actividadId) { it.entero(0) }

    /** «+ Nueva actividad» (RF-78): general, o propia de los cultivos indicados. */
    fun crearActividad(nombre: String, grupoId: Long, general: Boolean, cultivos: List<Long>, porId: Long): Long {
        val limpio = nombre.trim().replaceFirstChar { it.uppercase() }
        require(limpio.isNotEmpty()) { "Escriba el nombre de la actividad." }
        require(actividades().none { it.nombre.equals(limpio, ignoreCase = true) }) { "Ya existe la actividad «$limpio»." }
        require(general || cultivos.isNotEmpty()) { "Marque al menos un cultivo o hágala general." }
        return bd.transaccion {
            val uuid = Uuids.nuevo()
            val id = bd.insertar("INSERT INTO actividades (uuid, grupo_id, nombre, general) VALUES (?, ?, ?, ?)", uuid, grupoId, limpio, if (general) 1 else 0)
            if (!general) cultivos.forEach { bd.ejecutar("INSERT INTO cultivo_actividades (cultivo_id, actividad_id) VALUES (?, ?)", it, id) }
            anotar(porId, "creó la actividad $limpio", uuid)
            id
        }
    }

    // ───────────────────────── Tarifas (Módulo 6) ─────────────────────────

    private val COLS_TARIFA = """id, uuid, numero, vigente_desde, horas_base, precio_hora, reconocimiento_dura, extra_normal, extra_dura,
        reconocimiento_dura_con_extras, reconocimiento_menos_jornada, redondeo_activo, unidad_redondeo, modo_redondeo, nota FROM tarifas"""
    private fun leerTarifa(f: Fila) = TarifaGuardada(
        f.entero(0), f.texto(1), f.entero(2).toInt(), LocalDateTime.parse(f.texto(3)),
        Tarifa(BigDecimal(f.texto(4)), f.entero(5), f.entero(6), f.entero(7), f.entero(8), f.logico(9), f.logico(10), f.logico(11),
            f.entero(12).toInt(), ModoRedondeo.deCodigo(f.texto(13))),
        f.textoONulo(14),
    )

    /** La vigente es la de mayor número (RN-13). */
    fun tarifaVigente(): TarifaGuardada = bd.uno("SELECT $COLS_TARIFA ORDER BY numero DESC LIMIT 1", leer = ::leerTarifa)!!
    fun tarifa(id: Long): TarifaGuardada = bd.uno("SELECT $COLS_TARIFA WHERE id = ?", id, leer = ::leerTarifa)!!
    fun tarifas(): List<TarifaGuardada> = bd.consultar("SELECT $COLS_TARIFA ORDER BY numero DESC", leer = ::leerTarifa)

    private fun insertarTarifa(t: Tarifa, nota: String?, porId: Long?): Long {
        val numero = (bd.entero("SELECT MAX(numero) FROM tarifas") ?: 0L) + 1
        return bd.insertar(
            """INSERT INTO tarifas (uuid, numero, vigente_desde, horas_base, precio_hora, reconocimiento_dura, extra_normal, extra_dura,
               reconocimiento_dura_con_extras, reconocimiento_menos_jornada, redondeo_activo, unidad_redondeo, modo_redondeo, nota, creada_por)
               VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)""",
            Uuids.nuevo(), numero, marca(), Formato.numeroHoras(t.horasBase), t.precioHora, t.reconocimientoDura, t.extraNormal, t.extraDura,
            b(t.reconocimientoDuraConExtras), b(t.reconocimientoMenosJornada), b(t.redondeoActivo), t.unidadRedondeo, t.modoRedondeo.codigo,
            nota?.trim()?.takeIf { it.isNotEmpty() }, porId,
        )
    }

    /** Cambiar precios crea una tarifa nueva; las jornadas ya guardadas conservan la suya (RN-13). */
    fun crearTarifa(t: Tarifa, nota: String?, porId: Long): Long {
        require(t.errores().isEmpty()) { t.errores().joinToString(" ") }
        require(t != tarifaVigente().tarifa) { "Los valores son iguales a los de la tarifa vigente." }
        return bd.transaccion {
            insertarTarifa(t, nota, porId).also { anotar(porId, "creó la tarifa N.º ${tarifaVigente().numero}", tarifaVigente().uuid) }
        }
    }

    // ───────────────────────── Jornadas (Módulos 2 y 3) ─────────────────────────

    /** Jornada que ya tiene el trabajador en esa fecha (RN-12, RF-16). */
    fun jornadaDe(trabajadorId: Long, fecha: LocalDate): Long? =
        bd.entero("SELECT id FROM jornadas WHERE trabajador_id = ? AND fecha = ?", trabajadorId, fecha.toString())

    /**
     * Guarda una jornada nueva (id = null) con la tarifa vigente, o corrige una existente con su tarifa
     * original (RF-20). Todo en una sola transacción (RF-15). Devuelve el id.
     */
    fun guardarJornada(
        id: Long?, trabajadorId: Long, fecha: LocalDate, tipo: TipoJornada, horasDia: BigDecimal,
        labores: List<Labor>, nota: String?, porId: Long,
    ): Long {
        require(!fecha.isAfter(hoy())) { "La fecha no puede ser futura (RN-17)." }
        val notaLimpia = nota?.trim()?.takeIf { it.isNotEmpty() }
        require((notaLimpia?.length ?: 0) <= 200) { "La nota no puede pasar de 200 caracteres." }
        val otra = jornadaDe(trabajadorId, fecha)
        require(otra == null || otra == id) { "El trabajador ya tiene una jornada el ${Formato.fecha(fecha)} (N.º $otra)." }
        return bd.transaccion {
            val tarifa = if (id == null) tarifaVigente() else tarifa(bd.entero("SELECT tarifa_id FROM jornadas WHERE id = ?", id)!!)
            val calc = Jornada.calcular(tipo, horasDia, labores, tarifa.tarifa)
            val jornadaId: Long
            val uuid: String
            if (id == null) {
                uuid = Uuids.nuevo()
                jornadaId = bd.insertar(
                    """INSERT INTO jornadas (uuid, trabajador_id, tarifa_id, fecha, tipo, horas, descripcion, nota, registrada_en, registrada_por)
                       VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)""",
                    uuid, trabajadorId, tarifa.id, fecha.toString(), tipo.codigo, Formato.numeroHoras(horasDia), calc.descripcion, notaLimpia, marca(), porId,
                )
            } else {
                jornadaId = id
                uuid = bd.uno("SELECT uuid FROM jornadas WHERE id = ?", id) { it.texto(0) }!!
                bd.ejecutar(
                    """UPDATE jornadas SET trabajador_id = ?, fecha = ?, tipo = ?, horas = ?, descripcion = ?, nota = ?, modificada_en = ?, modificada_por = ?
                       WHERE id = ?""",
                    trabajadorId, fecha.toString(), tipo.codigo, Formato.numeroHoras(horasDia), calc.descripcion, notaLimpia, marca(), porId, id,
                )
                bd.ejecutar("DELETE FROM labores WHERE jornada_id = ?", id)
                bd.ejecutar("DELETE FROM resultados_jornada WHERE jornada_id = ?", id)
            }
            labores.zip(calc.montos).forEach { (l, monto) ->
                bd.insertar("INSERT INTO labores (jornada_id, lote_id, actividad_id, horas, monto) VALUES (?, ?, ?, ?, ?)",
                    jornadaId, l.loteId, l.actividadId, Formato.numeroHoras(l.horas), monto)
            }
            val r = calc.resultado
            bd.ejecutar(
                """INSERT INTO resultados_jornada (jornada_id, horas_base, horas_extra, monto_horas, monto_extra, reconocimiento, subtotal, total)
                   VALUES (?, ?, ?, ?, ?, ?, ?, ?)""",
                jornadaId, r.horasBase.toPlainString(), r.horasExtra.toPlainString(), r.montoHoras.toPlainString(),
                r.montoExtra.toPlainString(), r.reconocimiento, r.subtotal.toPlainString(), r.total,
            )
            val quien = trabajador(trabajadorId)!!.nombreCompleto
            anotar(porId, (if (id == null) "registró la jornada N.º $jornadaId" else "corrigió la jornada N.º $jornadaId") +
                " de $quien del ${Formato.fecha(fecha)} (${Formato.colones(r.total)})", uuid)
            jornadaId
        }
    }

    /** Elimina una jornada pendiente; una pagada no se elimina sin anular el pago (RN-29). */
    fun eliminarJornada(id: Long, porId: Long) {
        val j = jornada(id) ?: return
        require(!j.resumen.pagada) { "La jornada está pagada (N.º ${j.resumen.pagoNumero}): primero se anula el pago." }
        bd.transaccion {
            bd.ejecutar("DELETE FROM jornadas WHERE id = ?", id)
            anotar(porId, "eliminó la jornada N.º $id de ${j.resumen.trabajador} del ${Formato.fecha(j.resumen.fecha)}", j.resumen.uuid)
        }
    }

    private val SELECT_RESUMEN = """SELECT j.id, j.uuid, j.fecha, j.trabajador_id, t.nombre || ' ' || t.apellidos, j.tipo, j.horas, j.descripcion, j.nota,
           r.total, (SELECT c.numero FROM comprobante_jornadas cj JOIN comprobantes c ON c.id = cj.comprobante_id
                     WHERE cj.jornada_id = j.id AND c.anulado_en IS NULL)
        FROM jornadas j JOIN trabajadores t ON t.id = j.trabajador_id JOIN resultados_jornada r ON r.jornada_id = j.id"""

    private fun leerResumen(f: Fila) = JornadaResumen(
        f.entero(0), f.texto(1), LocalDate.parse(f.texto(2)), f.entero(3), f.texto(4), TipoJornada.deCodigo(f.texto(5)),
        BigDecimal(f.texto(6)), f.texto(7), f.textoONulo(8), f.entero(9), f.enteroONulo(10),
    )

    /** Jornadas de un periodo (y de un trabajador), la más reciente arriba (RF-17). */
    fun jornadas(periodo: Periodo, trabajadorId: Long? = null): List<JornadaResumen> {
        val condiciones = mutableListOf<String>()
        val args = mutableListOf<Any?>()
        periodo.desde?.let { condiciones += "j.fecha >= ?"; args += it.toString() }
        periodo.hasta?.let { condiciones += "j.fecha <= ?"; args += it.toString() }
        trabajadorId?.let { condiciones += "j.trabajador_id = ?"; args += it }
        val donde = if (condiciones.isEmpty()) "" else " WHERE " + condiciones.joinToString(" AND ")
        return bd.consultar("$SELECT_RESUMEN$donde ORDER BY j.fecha DESC, j.registrada_en DESC", *args.toTypedArray(), leer = ::leerResumen)
    }

    /** Las últimas jornadas registradas (RF-02). */
    fun ultimasJornadas(cuantas: Int = 3): List<JornadaResumen> =
        bd.consultar("$SELECT_RESUMEN ORDER BY j.registrada_en DESC, j.id DESC LIMIT ${cuantas.coerceIn(1, 100)}", leer = ::leerResumen)

    fun jornada(id: Long): JornadaDetalle? {
        val resumen = bd.uno("$SELECT_RESUMEN WHERE j.id = ?", id, leer = ::leerResumen) ?: return null
        val labores = bd.consultar(
            """SELECT l.lote_id, lo.nombre, l.actividad_id, a.nombre, l.horas, c.nombre, l.monto
               FROM labores l JOIN lotes lo ON lo.id = l.lote_id JOIN actividades a ON a.id = l.actividad_id JOIN cultivos c ON c.id = lo.cultivo_id
               WHERE l.jornada_id = ? ORDER BY l.id""", id,
        ) { LaborGuardada(Labor(it.entero(0), it.texto(1), it.entero(2), it.texto(3), BigDecimal(it.texto(4))), it.texto(5), it.entero(6)) }
        val resultado = bd.uno(
            "SELECT horas_base, horas_extra, monto_horas, monto_extra, reconocimiento, subtotal, total FROM resultados_jornada WHERE jornada_id = ?", id,
        ) { ResultadoJornada(BigDecimal(it.texto(0)), BigDecimal(it.texto(1)), BigDecimal(it.texto(2)), BigDecimal(it.texto(3)), it.entero(4), BigDecimal(it.texto(5)), it.entero(6)) }!!
        return bd.uno(
            """SELECT j.tarifa_id, j.registrada_en, ur.nombre_completo, j.modificada_en, um.nombre_completo
               FROM jornadas j JOIN usuarios ur ON ur.id = j.registrada_por LEFT JOIN usuarios um ON um.id = j.modificada_por WHERE j.id = ?""", id,
        ) {
            JornadaDetalle(resumen, tarifa(it.entero(0)), labores, resultado, LocalDateTime.parse(it.texto(1)), it.texto(2),
                it.textoONulo(3)?.let(LocalDateTime::parse), it.textoONulo(4))
        }
    }

    // ───────────────────────── Pagos y comprobantes (RF-61 a RF-66, RF-82, RF-83) ─────────────────────────

    private fun condicionesPeriodo(periodo: Periodo, columna: String, condiciones: MutableList<String>, args: MutableList<Any?>) {
        periodo.desde?.let { condiciones += "$columna >= ?"; args += it.toString() }
        periodo.hasta?.let { condiciones += "$columna <= ?"; args += it.toString() }
    }

    private fun donde(condiciones: List<String>) = if (condiciones.isEmpty()) "" else " WHERE " + condiciones.joinToString(" AND ")

    private val SELECT_PAGO = """SELECT c.id, c.numero, c.trabajador_id, t.nombre || ' ' || t.apellidos, c.desde, c.hasta, c.dias, c.horas, c.total, c.sociedad,
           c.pagado_en, c.pagado_por_nombre, c.pagado_por_usuario, c.anulado_en, ua.nombre_completo, c.motivo_anulacion
        FROM comprobantes c JOIN trabajadores t ON t.id = c.trabajador_id LEFT JOIN usuarios ua ON ua.id = c.anulado_por"""

    private fun leerPago(f: Fila) = DatoPago(
        f.entero(0), f.entero(1), f.entero(2), f.texto(3), LocalDate.parse(f.texto(4)), LocalDate.parse(f.texto(5)), f.entero(6).toInt(),
        BigDecimal(f.texto(7)), f.entero(8), f.texto(9), LocalDateTime.parse(f.texto(10)), f.texto(11), f.texto(12),
        f.textoONulo(13)?.let(LocalDateTime::parse), f.textoONulo(14), f.textoONulo(15),
    )

    fun pago(id: Long): DatoPago? = bd.uno("$SELECT_PAGO WHERE c.id = ?", id, leer = ::leerPago)
    fun pagoPorNumero(numero: Long): DatoPago? = bd.uno("$SELECT_PAGO WHERE c.numero = ?", numero, leer = ::leerPago)

    /**
     * Pagos realizados, del más reciente al más antiguo (RF-82). El periodo se aplica a la fecha del pago
     * o, con [porDiasPagados], a los días pagados (se incluye el pago si alguno de sus días cae en el periodo).
     */
    fun pagos(periodo: Periodo, trabajadorId: Long? = null, porDiasPagados: Boolean = false): List<DatoPago> {
        val cond = mutableListOf<String>()
        val args = mutableListOf<Any?>()
        if (porDiasPagados) {
            periodo.hasta?.let { cond += "c.desde <= ?"; args += it.toString() }
            periodo.desde?.let { cond += "c.hasta >= ?"; args += it.toString() }
        } else {
            periodo.desde?.let { cond += "substr(c.pagado_en, 1, 10) >= ?"; args += it.toString() }
            periodo.hasta?.let { cond += "substr(c.pagado_en, 1, 10) <= ?"; args += it.toString() }
        }
        trabajadorId?.let { cond += "c.trabajador_id = ?"; args += it }
        return bd.consultar("$SELECT_PAGO${donde(cond)} ORDER BY c.numero DESC", *args.toTypedArray(), leer = ::leerPago)
    }

    /** Comprobante de un pago guardado: con la copia de lo que se pagó, igual que el día del pago (RN-40). */
    fun comprobanteDePago(pagoId: Long): Comprobante? {
        val p = pago(pagoId) ?: return null
        val lineas = bd.consultar(
            "SELECT fecha, tipo_jornada, horas, descripcion, monto FROM comprobante_jornadas WHERE comprobante_id = ? ORDER BY fecha", pagoId,
        ) { LineaComprobante(LocalDate.parse(it.texto(0)), TipoJornada.deCodigo(it.texto(1)), BigDecimal(it.texto(2)), it.texto(3), it.entero(4)) }
        return Comprobante(p.sociedad, p.trabajador, lineas, p)
    }

    /** Jornadas pendientes de un trabajador en el periodo, de la más antigua a la más reciente (RN-30). */
    fun pendientes(trabajadorId: Long, periodo: Periodo): List<JornadaResumen> =
        jornadas(periodo, trabajadorId).filter { !it.pagada }.sortedBy { it.fecha }

    /** Comprobante pendiente: solo jornadas pendientes (RF-61), con el nombre actual de la sociedad. */
    fun comprobantePendiente(trabajadorId: Long, periodo: Periodo): Comprobante =
        Comprobante(dispositivo().sociedad, trabajador(trabajadorId)!!.nombreCompleto,
            pendientes(trabajadorId, periodo).map { LineaComprobante(it.fecha, it.tipo, it.horas, it.descripcion, it.total) })

    /**
     * Ejecuta el pago (RF-63): guarda el comprobante con su número consecutivo, la firma de la cuenta
     * y una copia de cada jornada (RN-40). Esas jornadas pasan a pagadas (RN-29). Devuelve el id del pago.
     */
    fun ejecutarPago(trabajadorId: Long, jornadaIds: List<Long>, porId: Long): Long {
        require(jornadaIds.isNotEmpty()) { "No hay jornadas pendientes para pagar." }
        val js = jornadaIds.map { requireNotNull(jornada(it)) { "La jornada N.º $it ya no existe." }.resumen }
        require(js.all { it.trabajadorId == trabajadorId }) { "Todas las jornadas deben ser del mismo trabajador." }
        js.firstOrNull { it.pagada }?.let { throw IllegalArgumentException("La jornada del ${Formato.fecha(it.fecha)} ya está pagada (N.º ${it.pagoNumero}).") }
        val u = usuario(porId)!!
        return bd.transaccion {
            val numero = (bd.entero("SELECT MAX(numero) FROM comprobantes") ?: 0L) + 1
            val total = js.sumOf { it.total }
            val id = bd.insertar(
                """INSERT INTO comprobantes (uuid, numero, trabajador_id, desde, hasta, dias, horas, total, sociedad, pagado_en, pagado_por, pagado_por_nombre, pagado_por_usuario)
                   VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)""",
                Uuids.nuevo(), numero, trabajadorId, js.minOf { it.fecha }.toString(), js.maxOf { it.fecha }.toString(), js.size,
                Formato.numeroHoras(js.fold(BigDecimal.ZERO) { s, j -> s + j.horas }), total, dispositivo().sociedad, marca(), porId, u.nombreCompleto, u.usuario,
            )
            js.sortedBy { it.fecha }.forEach { j ->
                bd.insertar(
                    "INSERT INTO comprobante_jornadas (comprobante_id, jornada_id, jornada_uuid, fecha, tipo_jornada, horas, descripcion, monto) VALUES (?, ?, ?, ?, ?, ?, ?, ?)",
                    id, j.id, j.uuid, j.fecha.toString(), j.tipo.codigo, Formato.numeroHoras(j.horas), j.descripcion, j.total,
                )
            }
            anotar(porId, "ejecutó el pago N.º $numero (${Formato.colones(total)}) a ${js[0].trabajador}", bd.uno("SELECT uuid FROM comprobantes WHERE id = ?", id) { f -> f.texto(0) })
            id
        }
    }

    /** Anula un pago (RF-66): no se borra; sus jornadas vuelven a pendientes (RN-29). */
    fun anularPago(pagoId: Long, motivo: String, porId: Long) {
        val p = requireNotNull(pago(pagoId)) { "El pago ya no existe." }
        require(p.vigente) { "El pago N.º ${p.numero} ya estaba anulado." }
        val m = motivo.trim()
        require(m.isNotEmpty()) { "Escriba el motivo de la anulación." }
        bd.transaccion {
            bd.ejecutar("UPDATE comprobantes SET anulado_en = ?, anulado_por = ?, motivo_anulacion = ? WHERE id = ?", marca(), porId, m, pagoId)
            anotar(porId, "anuló el pago N.º ${p.numero} (${Formato.colones(p.total)}) de ${p.trabajador}", bd.uno("SELECT uuid FROM comprobantes WHERE id = ?", pagoId) { it.texto(0) }, m)
        }
    }

    /** «¿Cuánto se le debe a…?» (RF-64, RN-28): hasta [maximo] trabajadores, también inactivos, con lo pendiente del periodo. */
    fun deudas(texto: String, periodo: Periodo, maximo: Int = 5): List<Deuda> =
        trabajadores(incluirInactivos = true).filter { Busqueda.coincide(texto, it.nombreCompleto) }.take(maximo).map { t ->
            val p = pendientes(t.id, periodo)
            Deuda(t, p.size, p.fold(BigDecimal.ZERO) { s, j -> s + j.horas }, p.sumOf { it.total })
        }

    // ───────────────────────── Datos de los informes (RF-79, RF-83, RF-84) ─────────────────────────

    /** Jornadas con su pago vigente y sus horas extra, en orden de fecha. */
    fun datosJornadas(periodo: Periodo, trabajadorId: Long? = null): List<DatoJornada> {
        val cond = mutableListOf<String>()
        val args = mutableListOf<Any?>()
        condicionesPeriodo(periodo, "j.fecha", cond, args)
        trabajadorId?.let { cond += "j.trabajador_id = ?"; args += it }
        val filas = bd.consultar(
            """SELECT j.id, j.fecha, j.trabajador_id, t.nombre || ' ' || t.apellidos, j.tipo, j.horas, r.horas_extra, j.descripcion, r.total,
                   (SELECT c.id FROM comprobante_jornadas cj JOIN comprobantes c ON c.id = cj.comprobante_id WHERE cj.jornada_id = j.id AND c.anulado_en IS NULL)
               FROM jornadas j JOIN trabajadores t ON t.id = j.trabajador_id JOIN resultados_jornada r ON r.jornada_id = j.id${donde(cond)}
               ORDER BY j.fecha, t.nombre""",
            *args.toTypedArray(),
        ) { f ->
            DatoJornada(f.entero(0), LocalDate.parse(f.texto(1)), f.entero(2), f.texto(3), TipoJornada.deCodigo(f.texto(4)), BigDecimal(f.texto(5)),
                BigDecimal(f.texto(6)), f.texto(7), f.entero(8)) to f.enteroONulo(9)
        }
        val pagos = filas.mapNotNull { it.second }.distinct().associateWith { pago(it)!! }
        return filas.map { (j, p) -> if (p == null) j else j.copy(pago = pagos[p]) }
    }

    fun datosLabores(periodo: Periodo, trabajadorId: Long? = null): List<DatoLabor> {
        val cond = mutableListOf<String>()
        val args = mutableListOf<Any?>()
        condicionesPeriodo(periodo, "j.fecha", cond, args)
        trabajadorId?.let { cond += "j.trabajador_id = ?"; args += it }
        return bd.consultar(
            """SELECT l.jornada_id, c.nombre, lo.nombre, g.nombre, g.orden, a.nombre, l.horas, l.monto
               FROM labores l JOIN jornadas j ON j.id = l.jornada_id JOIN lotes lo ON lo.id = l.lote_id JOIN cultivos c ON c.id = lo.cultivo_id
               JOIN actividades a ON a.id = l.actividad_id JOIN grupos_actividad g ON g.id = a.grupo_id${donde(cond)} ORDER BY l.id""",
            *args.toTypedArray(),
        ) { DatoLabor(it.entero(0), it.texto(1), it.texto(2), it.texto(3), it.entero(4).toInt(), it.texto(5), BigDecimal(it.texto(6)), it.entero(7)) }
    }

    /** «Tarifa N.º 1» o «Tarifas N.º 1 y 2»: las usadas por las jornadas (RN-39). */
    fun tarifasUsadas(ids: List<Long>): String {
        if (ids.isEmpty()) return "Tarifa N.º ${tarifaVigente().numero}"
        val numeros = bd.consultar("SELECT DISTINCT t.numero FROM jornadas j JOIN tarifas t ON t.id = j.tarifa_id WHERE j.id IN (${ids.joinToString(",")}) ORDER BY t.numero") { it.entero(0) }
        return if (numeros.size == 1) "Tarifa N.º ${numeros[0]}" else "Tarifas N.º " + numeros.dropLast(1).joinToString(", ") + " y " + numeros.last()
    }

    // ───────────────────────── Bitácora y administración (RF-52, RF-67, RF-76) ─────────────────────────

    fun bitacora(periodo: Periodo, usuarioId: Long? = null, maximo: Int = 300): List<EntradaBitacora> {
        val cond = mutableListOf<String>()
        val args = mutableListOf<Any?>()
        periodo.desde?.let { cond += "substr(b.fecha_hora, 1, 10) >= ?"; args += it.toString() }
        periodo.hasta?.let { cond += "substr(b.fecha_hora, 1, 10) <= ?"; args += it.toString() }
        usuarioId?.let { cond += "b.usuario_id = ?"; args += it }
        return bd.consultar(
            "SELECT b.fecha_hora, u.nombre_completo, b.accion, b.detalle FROM bitacora b JOIN usuarios u ON u.id = b.usuario_id${donde(cond)} " +
                "ORDER BY b.fecha_hora DESC, b.id DESC LIMIT ${maximo.coerceIn(1, 1000)}",
            *args.toTypedArray(),
        ) { EntradaBitacora(LocalDateTime.parse(it.texto(0)), it.texto(1), it.texto(2), it.textoONulo(3)) }
    }

    /** RF-67: los pagos ya ejecutados conservan el nombre con que se emitieron. */
    fun cambiarSociedad(nombre: String, porId: Long) {
        val n = nombre.trim()
        require(n.isNotEmpty()) { "Escriba el nombre de la sociedad." }
        val antes = dispositivo().sociedad
        if (n == antes) return
        bd.ejecutar("UPDATE dispositivo SET sociedad = ? WHERE id = 1", n)
        anotar(porId, "cambió el nombre de la sociedad de «$antes» a «$n»")
    }

    /** RF-52 */
    fun cambiarNombreCelular(nombre: String, porId: Long) {
        val n = nombre.trim()
        require(n.isNotEmpty()) { "Escriba el nombre del celular." }
        bd.ejecutar("UPDATE dispositivo SET nombre = ? WHERE id = 1", n)
        anotar(porId, "cambió el nombre del celular a «$n»")
    }

    private fun b(v: Boolean) = if (v) 1 else 0
}
