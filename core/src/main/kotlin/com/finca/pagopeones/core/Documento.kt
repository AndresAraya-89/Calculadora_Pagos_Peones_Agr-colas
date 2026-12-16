package com.finca.pagopeones.core

/**
 * Documento listo para dibujar (RT-10): el módulo core decide qué va en cada plantilla (RF-84)
 * y la app solo lo dibuja en el PDF, página por página, con el diseño de RP-11.
 */
data class DocumentoPdf(
    val sociedad: String,
    val titulo: String,
    val subtitulo: String,
    /** Línea gris bajo el encabezado: filtros y reglas de las cifras. */
    val linea: String,
    /** Pie de página: «Generado por … · fecha y hora · Planilla de Campo 2.0 · Celular de …». */
    val pie: String,
    val nombreArchivo: String,
    val bloques: List<Bloque>,
)

enum class Tono { NORMAL, GRIS, VERDE, NARANJA }

data class Celda(val texto: String, val negrita: Boolean = false, val tono: Tono = Tono.NORMAL)

enum class EstiloFila { NORMAL, GRUPO, HIJO, TOTAL }

data class FilaTabla(val celdas: List<Celda>, val estilo: EstiloFila = EstiloFila.NORMAL)

/** [ancho] es la fracción del ancho útil; las columnas [derecha] van alineadas a la derecha (montos). */
data class Columna(val titulo: String, val ancho: Float, val derecha: Boolean = false)

data class Cifra(val nombre: String, val valor: String, val alerta: Boolean = false)

sealed interface Bloque {
    /** Título de sección; se mantiene en la misma página que lo que sigue. */
    data class Titulo(val texto: String, val sub: String? = null) : Bloque
    /** Subtítulo más pequeño (nombre del trabajador en el anexo, semana en el estado de cuenta). */
    data class Subtitulo(val texto: String) : Bloque
    data class Cifras(val cifras: List<Cifra>, val columnas: Int) : Bloque
    /** Las tablas largas se reparten en varias páginas repitiendo el encabezado (RF-84). [zebra] = filas alternas claras. */
    data class Tabla(val columnas: List<Columna>, val filas: List<FilaTabla>, val zebra: Boolean = true) : Bloque
    data class Parrafo(val texto: String, val pequeno: Boolean = false, val negrita: Boolean = false) : Bloque
    /** Encabezado del comprobante: trabajador, días pagados y el sello («PAGADO · 12/12/2026», «ANULADO», «PENDIENTE»). */
    data class Destinatario(val trabajador: String, val dias: String, val sello: String, val selloTono: Tono) : Bloque
    data object SaltoPagina : Bloque
}

/** Ayudas para armar filas. */
internal fun c(texto: Any, negrita: Boolean = false, tono: Tono = Tono.NORMAL) = Celda(texto.toString(), negrita, tono)
internal fun b(texto: Any, tono: Tono = Tono.NORMAL) = Celda(texto.toString(), true, tono)
internal fun fila(vararg celdas: Celda, estilo: EstiloFila = EstiloFila.NORMAL) = FilaTabla(celdas.toList(), estilo)
