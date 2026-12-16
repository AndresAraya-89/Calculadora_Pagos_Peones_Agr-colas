package com.finca.pagopeones.data

import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import android.os.Build

/**
 * Base de datos SQLite local planilla_campo.db (sin internet). El SQL está en [Esquema];
 * la lógica de lo que se guarda, en [Planilla].
 */
class PlanillaDb(context: Context) : SQLiteOpenHelper(context, Esquema.ARCHIVO, null, Esquema.VERSION) {

    /** Las llaves foráneas se encienden al abrir (después de crear o migrar). */
    override fun onOpen(db: SQLiteDatabase) {
        db.setForeignKeyConstraintsEnabled(true)
    }

    override fun onCreate(db: SQLiteDatabase) {
        // onCreate corre dentro de una transacción: ahí no se pueden encender las llaves foráneas (se encienden en onOpen)
        Esquema.CREAR.forEach(db::execSQL)
        Planilla(AndroidBd(db)).cargarDatosIniciales(nombreCelular())
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        // Versión 1: todavía no hay migraciones. Cada una se agregará aquí y nunca borrará datos.
    }

    fun planilla(): Planilla = Planilla(AndroidBd(writableDatabase))

    private fun nombreCelular(): String = listOf(Build.MANUFACTURER, Build.MODEL)
        .filter { !it.isNullOrBlank() }.joinToString(" ").ifBlank { "Celular" }
        .replaceFirstChar { it.uppercase() }
}

/** [Bd] sobre la base de datos del celular. */
class AndroidBd(private val db: SQLiteDatabase) : Bd {

    override fun ejecutar(sql: String, vararg args: Any?) {
        if (args.isEmpty()) db.execSQL(sql) else db.execSQL(sql, args.map(::valor).toTypedArray())
    }

    override fun insertar(sql: String, vararg args: Any?): Long {
        val st = db.compileStatement(sql)
        try {
            args.forEachIndexed { i, a ->
                when (val v = valor(a)) {
                    null -> st.bindNull(i + 1)
                    is Long -> st.bindLong(i + 1, v)
                    is Double -> st.bindDouble(i + 1, v)
                    else -> st.bindString(i + 1, v.toString())
                }
            }
            return st.executeInsert()
        } finally {
            st.close()
        }
    }

    override fun <T> consultar(sql: String, vararg args: Any?, leer: (Fila) -> T): List<T> {
        require(args.none { it == null }) { "Las consultas no aceptan parámetros vacíos." }
        return db.rawQuery(sql, args.map { valor(it).toString() }.toTypedArray()).use { c ->
            val fila = FilaCursor(c)
            buildList { while (c.moveToNext()) add(leer(fila)) }
        }
    }

    override fun <T> transaccion(bloque: () -> T): T {
        db.beginTransaction()
        try {
            val r = bloque()
            db.setTransactionSuccessful()
            return r
        } finally {
            db.endTransaction()
        }
    }

    private fun valor(a: Any?): Any? = when (a) {
        is Int -> a.toLong()
        is Boolean -> if (a) 1L else 0L
        else -> a
    }
}

private class FilaCursor(private val c: Cursor) : Fila {
    override fun textoONulo(i: Int): String? = if (c.isNull(i)) null else c.getString(i)
    override fun enteroONulo(i: Int): Long? = if (c.isNull(i)) null else c.getLong(i)
}
