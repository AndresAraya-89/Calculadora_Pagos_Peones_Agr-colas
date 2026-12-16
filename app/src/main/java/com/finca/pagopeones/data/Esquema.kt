package com.finca.pagopeones.data

/**
 * Esquema de la base de datos local planilla_campo.db, versión 1 (ERS Apéndice C.1).
 * El SQL se copia tal cual de la ERS con Documentacion/Herramientas/generar_esquema.py: si cambia allá, se vuelve a generar.
 * Las migraciones futuras (vN → vN+1) se agregan al final y nunca borran datos.
 */
object Esquema {
    const val VERSION = 1
    const val ARCHIVO = "planilla_campo.db"

    val CREAR: List<String> = listOf(
        """
        CREATE TABLE usuarios (
            id INTEGER PRIMARY KEY AUTOINCREMENT,
            uuid TEXT NOT NULL UNIQUE,
            nombre_completo TEXT NOT NULL,
            usuario TEXT NOT NULL UNIQUE COLLATE NOCASE,
            rol TEXT NOT NULL CHECK (rol IN ('administrador', 'personal')),
            clave_hash TEXT,
            clave_sal TEXT,
            debe_cambiar_clave INTEGER NOT NULL DEFAULT 0 CHECK (debe_cambiar_clave IN (0, 1)),
            intentos_fallidos INTEGER NOT NULL DEFAULT 0,
            bloqueado_hasta TEXT,
            activo INTEGER NOT NULL DEFAULT 1 CHECK (activo IN (0, 1)),
            activada_en TEXT,
            ultimo_ingreso TEXT,
            CHECK ((clave_hash IS NULL) = (activada_en IS NULL) AND (clave_hash IS NULL) = (clave_sal IS NULL))
        )
        """.trimIndent(),
        """
        CREATE UNIQUE INDEX un_solo_administrador ON usuarios(rol) WHERE rol = 'administrador'
        """.trimIndent(),
        """
        CREATE TABLE trabajadores (
            id INTEGER PRIMARY KEY AUTOINCREMENT,
            uuid TEXT NOT NULL UNIQUE,
            nombre TEXT NOT NULL,
            apellidos TEXT NOT NULL,
            telefono TEXT CHECK (telefono IS NULL OR (length(telefono) = 8 AND telefono NOT GLOB '*[^0-9]*')),
            fecha_registro TEXT NOT NULL,
            activo INTEGER NOT NULL DEFAULT 1 CHECK (activo IN (0, 1))
        )
        """.trimIndent(),
        """
        CREATE TABLE cultivos (
            id INTEGER PRIMARY KEY AUTOINCREMENT,
            uuid TEXT NOT NULL UNIQUE,
            nombre TEXT NOT NULL UNIQUE,
            descripcion TEXT,
            foto TEXT,
            activo INTEGER NOT NULL DEFAULT 1 CHECK (activo IN (0, 1))
        )
        """.trimIndent(),
        """
        CREATE TABLE lotes (
            id INTEGER PRIMARY KEY AUTOINCREMENT,
            uuid TEXT NOT NULL UNIQUE,
            cultivo_id INTEGER NOT NULL REFERENCES cultivos(id),
            nombre TEXT NOT NULL UNIQUE,
            fecha_siembra TEXT,
            descripcion TEXT,
            activo INTEGER NOT NULL DEFAULT 1 CHECK (activo IN (0, 1))
        )
        """.trimIndent(),
        """
        CREATE TABLE grupos_actividad (
            id INTEGER PRIMARY KEY AUTOINCREMENT,
            uuid TEXT NOT NULL UNIQUE,
            nombre TEXT NOT NULL UNIQUE,
            orden INTEGER NOT NULL UNIQUE
        )
        """.trimIndent(),
        """
        CREATE TABLE actividades (
            id INTEGER PRIMARY KEY AUTOINCREMENT,
            uuid TEXT NOT NULL UNIQUE,
            grupo_id INTEGER NOT NULL REFERENCES grupos_actividad(id),
            nombre TEXT NOT NULL UNIQUE,
            descripcion TEXT,
            general INTEGER NOT NULL DEFAULT 0 CHECK (general IN (0, 1)),
            activo INTEGER NOT NULL DEFAULT 1 CHECK (activo IN (0, 1))
        )
        """.trimIndent(),
        """
        CREATE TABLE cultivo_actividades (
            cultivo_id INTEGER NOT NULL REFERENCES cultivos(id),
            actividad_id INTEGER NOT NULL REFERENCES actividades(id),
            activo INTEGER NOT NULL DEFAULT 1 CHECK (activo IN (0, 1)),
            PRIMARY KEY (cultivo_id, actividad_id)
        )
        """.trimIndent(),
        """
        CREATE TABLE tarifas (
            id INTEGER PRIMARY KEY AUTOINCREMENT,
            uuid TEXT NOT NULL UNIQUE,
            numero INTEGER NOT NULL UNIQUE,
            vigente_desde TEXT NOT NULL,
            horas_base TEXT NOT NULL CHECK (CAST(horas_base AS REAL) > 0 AND CAST(horas_base AS REAL) <= 16),
            precio_hora INTEGER NOT NULL CHECK (precio_hora > 0),
            reconocimiento_dura INTEGER NOT NULL CHECK (reconocimiento_dura >= 0),
            extra_normal INTEGER NOT NULL CHECK (extra_normal > 0),
            extra_dura INTEGER NOT NULL CHECK (extra_dura > 0),
            reconocimiento_dura_con_extras INTEGER NOT NULL DEFAULT 0 CHECK (reconocimiento_dura_con_extras IN (0, 1)),
            reconocimiento_menos_jornada INTEGER NOT NULL DEFAULT 0 CHECK (reconocimiento_menos_jornada IN (0, 1)),
            redondeo_activo INTEGER NOT NULL DEFAULT 1 CHECK (redondeo_activo IN (0, 1)),
            unidad_redondeo INTEGER NOT NULL DEFAULT 1000 CHECK (unidad_redondeo IN (100, 500, 1000)),
            modo_redondeo TEXT NOT NULL DEFAULT 'mas_cercano' CHECK (modo_redondeo IN ('mas_cercano', 'arriba', 'abajo')),
            nota TEXT,
            creada_por INTEGER REFERENCES usuarios(id)
        )
        """.trimIndent(),
        """
        CREATE TABLE jornadas (
            id INTEGER PRIMARY KEY AUTOINCREMENT,
            uuid TEXT NOT NULL UNIQUE,
            trabajador_id INTEGER NOT NULL REFERENCES trabajadores(id),
            tarifa_id INTEGER NOT NULL REFERENCES tarifas(id),
            fecha TEXT NOT NULL,
            tipo TEXT NOT NULL CHECK (tipo IN ('normal', 'dura')),
            horas TEXT NOT NULL CHECK (CAST(horas AS REAL) > 0 AND CAST(horas AS REAL) <= 16),
            descripcion TEXT NOT NULL,
            nota TEXT CHECK (nota IS NULL OR length(nota) <= 200),
            registrada_en TEXT NOT NULL,
            registrada_por INTEGER NOT NULL REFERENCES usuarios(id),
            modificada_en TEXT,
            modificada_por INTEGER REFERENCES usuarios(id),
            UNIQUE (trabajador_id, fecha)
        )
        """.trimIndent(),
        """
        CREATE TABLE labores (
            id INTEGER PRIMARY KEY AUTOINCREMENT,
            jornada_id INTEGER NOT NULL REFERENCES jornadas(id) ON DELETE CASCADE,
            lote_id INTEGER NOT NULL REFERENCES lotes(id),
            actividad_id INTEGER NOT NULL REFERENCES actividades(id),
            horas TEXT NOT NULL CHECK (CAST(horas AS REAL) > 0 AND CAST(horas AS REAL) * 2 = CAST(CAST(horas AS REAL) * 2 AS INTEGER)),
            monto INTEGER NOT NULL,
            UNIQUE (jornada_id, lote_id, actividad_id)
        )
        """.trimIndent(),
        """
        CREATE TRIGGER labores_actividad_del_cultivo BEFORE INSERT ON labores
        WHEN (SELECT general FROM actividades WHERE id = NEW.actividad_id) = 0
         AND NOT EXISTS (SELECT 1 FROM lotes l JOIN cultivo_actividades ca ON ca.cultivo_id = l.cultivo_id
                         WHERE l.id = NEW.lote_id AND ca.actividad_id = NEW.actividad_id)
        BEGIN SELECT RAISE(ABORT, 'actividad no asociada al cultivo del lote'); END
        """.trimIndent(),
        """
        CREATE TRIGGER labores_actividad_del_cultivo_upd BEFORE UPDATE OF lote_id, actividad_id ON labores
        WHEN (SELECT general FROM actividades WHERE id = NEW.actividad_id) = 0
         AND NOT EXISTS (SELECT 1 FROM lotes l JOIN cultivo_actividades ca ON ca.cultivo_id = l.cultivo_id
                         WHERE l.id = NEW.lote_id AND ca.actividad_id = NEW.actividad_id)
        BEGIN SELECT RAISE(ABORT, 'actividad no asociada al cultivo del lote'); END
        """.trimIndent(),
        """
        CREATE TABLE resultados_jornada (
            jornada_id INTEGER PRIMARY KEY REFERENCES jornadas(id) ON DELETE CASCADE,
            horas_base TEXT NOT NULL,
            horas_extra TEXT NOT NULL,
            monto_horas TEXT NOT NULL,
            monto_extra TEXT NOT NULL,
            reconocimiento INTEGER NOT NULL,
            subtotal TEXT NOT NULL,
            total INTEGER NOT NULL
        )
        """.trimIndent(),
        """
        CREATE INDEX idx_jornadas_fecha ON jornadas(fecha)
        """.trimIndent(),
        """
        CREATE INDEX idx_labores_jornada ON labores(jornada_id)
        """.trimIndent(),
        """
        CREATE INDEX idx_labores_lote ON labores(lote_id)
        """.trimIndent(),
        """
        CREATE INDEX idx_lotes_cultivo ON lotes(cultivo_id)
        """.trimIndent(),
        """
        CREATE TABLE comprobantes (
            id INTEGER PRIMARY KEY AUTOINCREMENT,
            uuid TEXT NOT NULL UNIQUE,
            numero INTEGER NOT NULL UNIQUE,
            trabajador_id INTEGER NOT NULL REFERENCES trabajadores(id),
            desde TEXT NOT NULL,
            hasta TEXT NOT NULL CHECK (hasta >= desde),
            dias INTEGER NOT NULL,
            horas TEXT NOT NULL,
            total INTEGER NOT NULL,
            sociedad TEXT NOT NULL,
            pagado_en TEXT NOT NULL,
            pagado_por INTEGER NOT NULL REFERENCES usuarios(id),
            pagado_por_nombre TEXT NOT NULL,
            pagado_por_usuario TEXT NOT NULL,
            anulado_en TEXT,
            anulado_por INTEGER REFERENCES usuarios(id),
            motivo_anulacion TEXT,
            CHECK ((anulado_en IS NULL) = (anulado_por IS NULL))
        )
        """.trimIndent(),
        """
        CREATE TABLE comprobante_jornadas (
            id INTEGER PRIMARY KEY AUTOINCREMENT,
            comprobante_id INTEGER NOT NULL REFERENCES comprobantes(id),
            jornada_id INTEGER REFERENCES jornadas(id) ON DELETE SET NULL,
            jornada_uuid TEXT NOT NULL,
            fecha TEXT NOT NULL,
            tipo_jornada TEXT NOT NULL,
            horas TEXT NOT NULL,
            descripcion TEXT NOT NULL,
            monto INTEGER NOT NULL,
            UNIQUE (comprobante_id, jornada_uuid)
        )
        """.trimIndent(),
        """
        CREATE INDEX idx_comprobante_jornadas_jornada ON comprobante_jornadas(jornada_id)
        """.trimIndent(),
        """
        CREATE TRIGGER pago_doble BEFORE INSERT ON comprobante_jornadas
        WHEN EXISTS (SELECT 1 FROM comprobante_jornadas cj JOIN comprobantes c ON c.id = cj.comprobante_id
                     WHERE cj.jornada_id = NEW.jornada_id AND c.anulado_en IS NULL)
        BEGIN SELECT RAISE(ABORT, 'la jornada ya está en un pago vigente'); END
        """.trimIndent(),
        """
        CREATE TRIGGER comprobantes_sin_borrar BEFORE DELETE ON comprobantes
        BEGIN SELECT RAISE(ABORT, 'un pago no se borra: se anula'); END
        """.trimIndent(),
        """
        CREATE TRIGGER comprobantes_solo_anular BEFORE UPDATE ON comprobantes
        WHEN OLD.anulado_en IS NOT NULL
          OR NEW.uuid IS NOT OLD.uuid OR NEW.numero IS NOT OLD.numero OR NEW.trabajador_id IS NOT OLD.trabajador_id
          OR NEW.desde IS NOT OLD.desde OR NEW.hasta IS NOT OLD.hasta OR NEW.dias IS NOT OLD.dias OR NEW.horas IS NOT OLD.horas
          OR NEW.total IS NOT OLD.total OR NEW.sociedad IS NOT OLD.sociedad OR NEW.pagado_en IS NOT OLD.pagado_en
          OR NEW.pagado_por IS NOT OLD.pagado_por OR NEW.pagado_por_nombre IS NOT OLD.pagado_por_nombre
          OR NEW.pagado_por_usuario IS NOT OLD.pagado_por_usuario
        BEGIN SELECT RAISE(ABORT, 'un pago solo se puede anular, una vez'); END
        """.trimIndent(),
        """
        CREATE TRIGGER comprobante_jornadas_sin_borrar BEFORE DELETE ON comprobante_jornadas
        BEGIN SELECT RAISE(ABORT, 'el detalle de un pago no se borra'); END
        """.trimIndent(),
        """
        CREATE TRIGGER comprobante_jornadas_fijas BEFORE UPDATE ON comprobante_jornadas
        WHEN NOT (NEW.jornada_id IS NULL AND OLD.jornada_id IS NOT NULL
                  AND NEW.comprobante_id = OLD.comprobante_id AND NEW.jornada_uuid = OLD.jornada_uuid
                  AND NEW.fecha = OLD.fecha AND NEW.tipo_jornada = OLD.tipo_jornada AND NEW.horas = OLD.horas
                  AND NEW.descripcion = OLD.descripcion AND NEW.monto = OLD.monto)
        BEGIN SELECT RAISE(ABORT, 'el detalle de un pago no se modifica'); END
        """.trimIndent(),
        """
        CREATE TRIGGER jornada_pagada_sin_borrar BEFORE DELETE ON jornadas
        WHEN EXISTS (SELECT 1 FROM comprobante_jornadas cj JOIN comprobantes c ON c.id = cj.comprobante_id
                     WHERE cj.jornada_id = OLD.id AND c.anulado_en IS NULL)
        BEGIN SELECT RAISE(ABORT, 'la jornada está pagada: primero se anula el pago'); END
        """.trimIndent(),
        """
        CREATE TRIGGER jornada_pagada_sin_cambios BEFORE UPDATE ON jornadas
        WHEN EXISTS (SELECT 1 FROM comprobante_jornadas cj JOIN comprobantes c ON c.id = cj.comprobante_id
                     WHERE cj.jornada_id = OLD.id AND c.anulado_en IS NULL)
        BEGIN SELECT RAISE(ABORT, 'la jornada está pagada: primero se anula el pago'); END
        """.trimIndent(),
        """
        CREATE TABLE dispositivo (
            id INTEGER PRIMARY KEY CHECK (id = 1),
            uuid TEXT NOT NULL UNIQUE,
            nombre TEXT NOT NULL,
            sociedad TEXT NOT NULL DEFAULT 'Hermanos Araya',
            dueno_id INTEGER REFERENCES usuarios(id),
            creado_en TEXT NOT NULL
        )
        """.trimIndent(),
        """
        CREATE TABLE seguridad (
            id INTEGER PRIMARY KEY CHECK (id = 1),
            recuperacion_hash TEXT NOT NULL,
            recuperacion_sal TEXT NOT NULL
        )
        """.trimIndent(),
        """
        CREATE TABLE respaldos (
            id INTEGER PRIMARY KEY AUTOINCREMENT,
            uuid TEXT NOT NULL UNIQUE,
            generado_en TEXT NOT NULL,
            generado_por INTEGER NOT NULL REFERENCES usuarios(id),
            archivo TEXT NOT NULL,
            tamano_bytes INTEGER NOT NULL,
            cantidad_jornadas INTEGER NOT NULL,
            cantidad_pagos INTEGER NOT NULL,
            huella_sha256 TEXT NOT NULL
        )
        """.trimIndent(),
        """
        CREATE TABLE bitacora (
            id INTEGER PRIMARY KEY AUTOINCREMENT,
            uuid TEXT NOT NULL UNIQUE,
            fecha_hora TEXT NOT NULL,
            usuario_id INTEGER NOT NULL REFERENCES usuarios(id),
            accion TEXT NOT NULL,
            registro_uuid TEXT,
            detalle TEXT
        )
        """.trimIndent(),
        """
        CREATE INDEX idx_bitacora_fecha ON bitacora(fecha_hora)
        """.trimIndent(),
        """
        CREATE TRIGGER bitacora_sin_cambios BEFORE UPDATE ON bitacora
        BEGIN SELECT RAISE(ABORT, 'la bitácora no se modifica'); END
        """.trimIndent(),
        """
        CREATE TRIGGER bitacora_sin_borrar BEFORE DELETE ON bitacora
        BEGIN SELECT RAISE(ABORT, 'la bitácora no se borra'); END
        """.trimIndent(),
    )

    /** Tablas en el orden en que se crean (17). */
    val TABLAS: List<String> = CREAR.mapNotNull { Regex("""^CREATE TABLE (\w+)""").find(it)?.groupValues?.get(1) }
}
