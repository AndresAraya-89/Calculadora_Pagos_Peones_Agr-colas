package com.finca.pagopeones.data

/**
 * Acceso mínimo a SQLite. Así la misma lógica ([Planilla]) corre en el celular (SQLiteDatabase)
 * y en las pruebas de la computadora (sqlite-jdbc), sin emulador.
 * Los parámetros pueden ser String, Long, Int, Double o null.
 */
interface Bd {
    fun ejecutar(sql: String, vararg args: Any?)

    /** Ejecuta un INSERT y devuelve el id de la fila nueva. */
    fun insertar(sql: String, vararg args: Any?): Long

    fun <T> consultar(sql: String, vararg args: Any?, leer: (Fila) -> T): List<T>

    /** Todo o nada: si el bloque falla, no queda ningún cambio. */
    fun <T> transaccion(bloque: () -> T): T

    fun <T> uno(sql: String, vararg args: Any?, leer: (Fila) -> T): T? = consultar(sql, *args, leer = leer).firstOrNull()

    fun entero(sql: String, vararg args: Any?): Long? = uno(sql, *args) { it.enteroONulo(0) }
}

/** Una fila de un resultado; las columnas se cuentan desde 0. */
interface Fila {
    fun textoONulo(i: Int): String?
    fun enteroONulo(i: Int): Long?
    fun texto(i: Int): String = textoONulo(i) ?: error("Columna $i vacía")
    fun entero(i: Int): Long = enteroONulo(i) ?: error("Columna $i vacía")
    fun logico(i: Int): Boolean = entero(i) == 1L
}
