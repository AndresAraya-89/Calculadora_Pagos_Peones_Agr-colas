"""Genera app/src/main/java/com/finca/pagopeones/data/Esquema.kt con el SQL del Apéndice C.1 de la ERS
(copiado tal cual de generar_ers.py), para que el código y la documentación nunca difieran.

Uso (desde la raíz del proyecto): python Documentacion/Herramientas/generar_esquema.py
"""
import os

RAIZ = os.path.abspath(os.path.join(os.path.dirname(__file__), "..", ".."))
ERS = os.path.join(RAIZ, "Documentacion", "Herramientas", "generar_ers.py")
SALIDA = os.path.join(RAIZ, "app", "src", "main", "java", "com", "finca", "pagopeones", "data", "Esquema.kt")

src = open(ERS, encoding="utf-8").read()
i = src.index('CODIGO("""CREATE TABLE usuarios')
sql = src[i + len('CODIGO("""'):src.index('""".split', i)]

# Separa las sentencias: los disparadores terminan en «END;» y tienen «;» por dentro
stmts, cur = [], []
for line in sql.split("\n"):
    cur.append(line)
    junto = "\n".join(cur)
    disparador = junto.lstrip().startswith("CREATE TRIGGER")
    if (disparador and line.rstrip().endswith("END;")) or (not disparador and line.rstrip().endswith(";")):
        stmts.append(junto.strip().rstrip(";"))
        cur = []
assert not "".join(cur).strip(), cur

out = ["package com.finca.pagopeones.data", "",
       "/**",
       " * Esquema de la base de datos local planilla_campo.db, versión 1 (ERS Apéndice C.1).",
       " * El SQL se copia tal cual de la ERS con Documentacion/Herramientas/generar_esquema.py: si cambia allá, se vuelve a generar.",
       " * Las migraciones futuras (vN → vN+1) se agregan al final y nunca borran datos.",
       " */",
       "object Esquema {",
       "    const val VERSION = 1",
       '    const val ARCHIVO = "planilla_campo.db"',
       "",
       "    val CREAR: List<String> = listOf("]
for s in stmts:
    out.append('        """')
    out += ["        " + l.replace("$", '${"$"}') for l in s.split("\n")]
    out.append('        """.trimIndent(),')
out += ["    )", "",
        "    /** Tablas en el orden en que se crean (17). */",
        '    val TABLAS: List<String> = CREAR.mapNotNull { Regex("""^CREATE TABLE (\\w+)""").find(it)?.groupValues?.get(1) }',
        "}", ""]
open(SALIDA, "w", encoding="utf-8", newline="\n").write("\n".join(out))
print(len(stmts), "sentencias:", SALIDA)
