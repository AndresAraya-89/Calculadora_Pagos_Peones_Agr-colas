package com.finca.pagopeones.core

import java.nio.ByteBuffer
import java.security.MessageDigest
import java.util.UUID

/** Identificadores únicos (RN-18). */
object Uuids {
    /** Espacio de nombres URL del estándar (RFC 4122), el mismo que usan los scripts de la documentación. */
    private val ESPACIO_URL: UUID = UUID.fromString("6ba7b811-9dad-11d1-80b4-00c04fd430c8")

    /** UUID aleatorio (versión 4), para los registros que nacen en el celular. */
    fun nuevo(): String = UUID.randomUUID().toString()

    /** UUID versión 5 (SHA-1): siempre el mismo para el mismo nombre, en todos los celulares. */
    fun v5(nombre: String, espacio: UUID = ESPACIO_URL): String {
        val sha = MessageDigest.getInstance("SHA-1")
        sha.update(ByteBuffer.allocate(16).putLong(espacio.mostSignificantBits).putLong(espacio.leastSignificantBits).array())
        val h = sha.digest(nombre.toByteArray(Charsets.UTF_8)).copyOf(16)
        h[6] = ((h[6].toInt() and 0x0f) or 0x50).toByte()
        h[8] = ((h[8].toInt() and 0x3f) or 0x80).toByte()
        val b = ByteBuffer.wrap(h)
        return UUID(b.long, b.long).toString()
    }

    /** «empresa:actividad:limpiar con guadaña» → su UUID fijo (ERS Apéndice C.3). */
    fun empresa(tipo: String, nombre: String): String = v5("empresa:$tipo:${nombre.lowercase()}")
}

data class CultivoInicial(val uuid: String, val nombre: String)
data class GrupoInicial(val nombre: String, val orden: Int) { val uuid get() = Uuids.empresa("grupo-actividad", nombre) }
data class ActividadInicial(val grupo: String, val nombre: String, val cultivos: List<String>, val descripcion: String? = null) {
    val uuid get() = Uuids.empresa("actividad", nombre)
    /** Sin cultivos marcados = general, vale para todos (RN-25). */
    val general get() = cultivos.isEmpty()
}
data class CuentaInicial(val nombreCompleto: String, val usuario: String, val administrador: Boolean) {
    val uuid get() = Uuids.empresa("usuario", usuario)
}

/** Datos que vienen con la aplicación (ERS Apéndice C.2, C.3 y C.5). */
object Catalogo {
    const val SOCIEDAD = "Hermanos Araya"

    /** Mismos nombres y UUID que en Cálculos de Ventas (RN-19). */
    val CULTIVOS = listOf(
        CultivoInicial("28165c1d-ef66-5182-b0ef-6828004ee818", "Tiquisque"),
        CultivoInicial("769f4206-5943-503b-b423-5d893188ac48", "Ayote"),
        CultivoInicial("0472f455-27af-5e84-8e7f-76b370904758", "Camote"),
        CultivoInicial("bbdceb9d-5ccc-535d-8653-8e0c78076063", "Ñame"),
    )

    val GRUPOS = listOf(
        "Preparación de terreno", "Semilla", "Siembra", "Control de maleza",
        "Manejo del cultivo", "Cosecha", "Transporte", "Supervisión",
    ).mapIndexed { i, n -> GrupoInicial(n, i + 1) }

    private const val NAME = "Ñame"
    private const val TIQ = "Tiquisque"
    private const val CAM = "Camote"

    /** Lista definitiva de los socios (15/12/2026): 32 actividades, 20 generales y 12 propias. */
    val ACTIVIDADES = listOf(
        ActividadInicial("Preparación de terreno", "Mecanizar", emptyList(), "Arar con maquinaria."),
        ActividadInicial("Preparación de terreno", "Lomillar", emptyList()),
        ActividadInicial("Preparación de terreno", "Alistar terreno", emptyList()),
        ActividadInicial("Semilla", "Seleccionar semilla", listOf(NAME, TIQ)),
        ActividadInicial("Semilla", "Pelar semilla", listOf(NAME)),
        ActividadInicial("Semilla", "Picar semilla", listOf(NAME, TIQ, CAM)),
        ActividadInicial("Semilla", "Cortar semilla", listOf(CAM)),
        ActividadInicial("Semilla", "Curar semilla", listOf(NAME, TIQ)),
        ActividadInicial("Semilla", "Preparar y ensacar semilla", listOf(TIQ)),
        ActividadInicial("Siembra", "Hacer huecos", listOf(TIQ)),
        ActividadInicial("Siembra", "Sembrar semilla", emptyList()),
        ActividadInicial("Siembra", "Enterrar semilla", emptyList()),
        ActividadInicial("Control de maleza", "Sellar", emptyList(),
            "Con veneno: paraquat y sellador (producto Zeus), para que no nazca la semilla de maleza por un tiempo."),
        ActividadInicial("Control de maleza", "Limpiar con guadaña", emptyList()),
        ActividadInicial("Control de maleza", "Limpiar con machete", emptyList()),
        ActividadInicial("Manejo del cultivo", "Aporcar", listOf(TIQ)),
        ActividadInicial("Manejo del cultivo", "Abonar", emptyList()),
        ActividadInicial("Manejo del cultivo", "Aplicar insecticida", emptyList()),
        ActividadInicial("Manejo del cultivo", "Aplicar fungicida", emptyList(), "Sobre todo en tiquisque."),
        ActividadInicial("Manejo del cultivo", "Aplicar foliar", emptyList()),
        ActividadInicial("Manejo del cultivo", "Regar", listOf(CAM)),
        ActividadInicial("Manejo del cultivo", "Juntar varillas", listOf(NAME)),
        ActividadInicial("Cosecha", "Buscar y arrancar", listOf(TIQ)),
        ActividadInicial("Cosecha", "Cortar ayote", listOf("Ayote")),
        ActividadInicial("Cosecha", "Cosechar", emptyList()),
        ActividadInicial("Cosecha", "Seleccionar producto", emptyList(), "Seleccionar el producto cosechado (distinta de «Seleccionar semilla»)."),
        ActividadInicial("Cosecha", "Pesar", emptyList()),
        ActividadInicial("Cosecha", "Cargar y acomodar sacos", emptyList()),
        ActividadInicial("Transporte", "Jalar semilla o producto", emptyList()),
        ActividadInicial("Transporte", "Transportar peones", emptyList()),
        ActividadInicial("Supervisión", "Supervisar trabajo", emptyList()),
        ActividadInicial("Supervisión", "Supervisar venta", emptyList()),
    )

    /** Las cuentas de los socios vienen con la aplicación, sin contraseña (RN-33, RN-37). */
    val CUENTAS = listOf(
        CuentaInicial("Andrés Araya Agüero", "andres", administrador = true),
        CuentaInicial("Iván Araya", "ivan", administrador = false),
        CuentaInicial("Edward Araya", "edward", administrador = false),
    )
}
