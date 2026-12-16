package com.finca.pagopeones.data

import java.sql.Connection
import java.sql.DriverManager
import java.sql.ResultSet
import java.sql.Types

/** [Bd] sobre SQLite en la computadora (sqlite-jdbc), para probar sin emulador. */
class JdbcBd(val conexion: Connection) : Bd {

    override fun ejecutar(sql: String, vararg args: Any?) {
        conexion.prepareStatement(sql).use { st -> enlazar(st, args); st.execute() }
    }

    override fun insertar(sql: String, vararg args: Any?): Long {
        ejecutar(sql, *args)
        return conexion.createStatement().use { it.executeQuery("SELECT last_insert_rowid()").use { r -> r.next(); r.getLong(1) } }
    }

    override fun <T> consultar(sql: String, vararg args: Any?, leer: (Fila) -> T): List<T> =
        conexion.prepareStatement(sql).use { st ->
            enlazar(st, args)
            st.executeQuery().use { r ->
                val fila = FilaJdbc(r)
                buildList { while (r.next()) add(leer(fila)) }
            }
        }

    override fun <T> transaccion(bloque: () -> T): T {
        if (!conexion.autoCommit) return bloque()   // transacción anidada: la maneja la de afuera
        conexion.autoCommit = false
        try {
            val r = bloque()
            conexion.commit()
            return r
        } catch (e: Throwable) {
            conexion.rollback()
            throw e
        } finally {
            conexion.autoCommit = true
        }
    }

    private fun enlazar(st: java.sql.PreparedStatement, args: Array<out Any?>) {
        args.forEachIndexed { i, a ->
            when (a) {
                null -> st.setNull(i + 1, Types.NULL)
                is Int -> st.setLong(i + 1, a.toLong())
                is Long -> st.setLong(i + 1, a)
                is Double -> st.setDouble(i + 1, a)
                is Boolean -> st.setLong(i + 1, if (a) 1 else 0)
                else -> st.setString(i + 1, a.toString())
            }
        }
    }

    companion object {
        /** Base nueva en memoria con el esquema de la versión actual y las llaves foráneas encendidas. */
        fun nueva(): JdbcBd {
            val c = DriverManager.getConnection("jdbc:sqlite::memory:")
            c.createStatement().use { st -> Esquema.CREAR.forEach(st::execute); st.execute("PRAGMA foreign_keys = ON") }
            return JdbcBd(c)
        }
    }
}

private class FilaJdbc(private val r: ResultSet) : Fila {
    override fun textoONulo(i: Int): String? = r.getString(i + 1)
    override fun enteroONulo(i: Int): Long? = r.getLong(i + 1).let { if (r.wasNull()) null else it }
}
