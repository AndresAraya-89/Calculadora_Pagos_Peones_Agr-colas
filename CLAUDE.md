# Planilla de Campo (Cal_HorasLaborales) — versión 2

Nombre de la app desde la 2.0: **Planilla de Campo** (la 1.0 se llamaba «Pago de Peones»). Logo: **el sol sobre los lomillos** (decisión 2026-12-15, ERS RP-10; fuentes SVG en `Documentacion/Logo/`: `logo.svg`, `icono-adaptable-dibujo.svg` (dentro de la zona segura de 66 dp) e `icono-monocromo.svg`; fondo del ícono adaptable #17633A). Bajo el ícono Android puede mostrar «Planilla de…». Los comprobantes llevan el nombre de la sociedad, no el de la app.

App móvil **local (offline) para Android** que calcula cuánto pagarle a cada peón agrícola por jornada, según las horas trabajadas y el esfuerzo (jornada normal o dura), en colones costarricenses (₡).
Dueños: sociedad de 3 hermanos con una finca en Costa Rica. Los precios se acuerdan entre los 3 en reunión.

La **versión 1.0** (2026-11-04) es una calculadora simple: XML + SharedPreferences, sin base de datos. La **versión 2** convierte el proyecto en un proyecto formal y escalable, con la **misma metodología y las mismas tecnologías** que el proyecto de referencia `C:\Users\User\Desktop\Calculos_Ventas` (decisión de empresa: todas las apps con el mismo stack para especializarnos en él). Los requisitos originales de la v1 están en `Documentacion/Requisitos v1.0 (CLAUDE.md original).md`.

> Las secciones marcadas **(POR CONFIRMAR)** son propuestas mías que el usuario todavía no ha aprobado. No se programan hasta confirmarlas.

## Reglas de cálculo vigentes (v1, todos los valores editables)
| Parámetro | Valor por defecto |
|---|---|
| Horas de una jornada base | 8 |
| Precio por hora normal | ₡1 200 |
| Reconocimiento por jornada dura | ₡2 000 |
| Hora extra en jornada normal | ₡1 300 |
| Hora extra en jornada dura | ₡2 000 |

1. **Normal (= 8 h):** 8 × 1 200 = ₡9 600
2. **Dura (= 8 h):** 8 × 1 200 + 2 000 = ₡11 600
3. **Normal con extras (> 8 h):** 8 × 1 200 + extras × 1 300 (10 h → ₡12 200)
4. **Dura con extras (> 8 h):** 8 × 1 200 + extras × 2 000 (10 h → ₡13 600). El reconocimiento **no** se suma; interruptor «Sumar reconocimiento en jornada dura con extras», apagado por defecto.
5. **Menos de 8 h:** horas × precio por hora normal, sin reconocimiento (interruptor en Configuración para sumarlo en jornada dura).
- El usuario solo elige **Normal** o **Dura** y escribe las horas; la app detecta sola las extras (más de la jornada base).
- Se aceptan medias horas (9.5). Botones + y − de 0.5 en 0.5.
- Validación: horas vacías, ≤ 0 o > 16 no se aceptan.

### Redondeo del total
Por defecto al millar más cercano: últimos 3 dígitos < 500 baja, ≥ 500 sube (9 600 → 10 000; 11 600 → 12 000; 12 200 → 12 000; 12 500 → 13 000; 13 600 → 14 000; 7 200 → 7 000).
Configurable: activar/desactivar, unidad (₡100, ₡500, ₡1 000) y modo (más cercano, siempre arriba, siempre abajo).

### Casos de prueba obligatorios (no se pueden romper)
Normal 8 h → 9 600 → **10 000** · Dura 8 h → 11 600 → **12 000** · Normal 10 h → 12 200 → **12 000** · Dura 10 h → 13 600 → **14 000** · Subtotal 12 500 → **13 000** · Normal 6 h → 7 200 → **7 000**.

## Convenciones
- Idioma de UI, código de dominio, documentación y commits: **español (Costa Rica)**. Todas las respuestas al usuario también van en español.
- Montos: `₡12 000` (miles separados con espacio, sin decimales en colones). Horas: punto decimal, en medias horas.
- Fechas: en pantalla `dd/mm/aaaa` (12/12/2026); en BD `aaaa-mm-dd`.
- Todo local: sin backend, sin cuentas en línea, sin internet (las cuentas de usuario son locales en cada celular). Sin permisos especiales salvo los que una función nueva justifique y el usuario apruebe.
- Todo registro lleva `uuid` (nunca cambia); el `id` numérico es solo local.
- UI: botones grandes, alto contraste (legible al sol), uso con una sola mano.
- Compartir con el `Intent` nativo (`ACTION_SEND`), sin librerías extra.
- El cálculo **nunca** vive en la UI: siempre en el módulo `core`, con pruebas.

## Stack (alineado con Calculos_Ventas)
| Tema | v1.0 (actual) | v2 (objetivo) |
|---|---|---|
| UI | Vistas XML + AppCompat + ViewBinding, 3 Activities | **Jetpack Compose** (Material 3), una Activity + ViewModel con navegación por pila de pantallas |
| Datos | SharedPreferences | **SQLite** con `SQLiteOpenHelper` (sin Room/KSP), `Esquema.kt` con el SQL y migraciones vN→vN+1 que nunca borran datos |
| Cálculo | `PayCalculator` (Double) dentro de `app` | Módulo **`core`** en Kotlin puro (JVM), sin Android, con `BigDecimal`; preparado para iPhone vía Kotlin Multiplatform |
| Acceso | PIN opcional en texto plano en SharedPreferences | **Cuentas locales con usuario y contraseña** (ERS 1.6): huella **PBKDF2 con sal** en la tabla `usuarios`, bloqueo tras 5 intentos fallidos / 5 min; el PIN desaparece |
| Pruebas | JUnit 4 en `app` | `kotlin("test")` (JUnit 5) en `core`; JUnit 4 + `sqlite-jdbc` en `app` para probar el esquema y las migraciones en la JVM |
| Versiones | Gradle 8.4, AGP 8.3.2, Kotlin 1.9.23, Java 8, compileSdk 34 | Gradle 9.9.3, AGP 9.5.3, Kotlin 2.4.21, Java 17, compileSdk/targetSdk 37, Compose BOM 2026.09.00 |
| Android mínimo | 7.0 (minSdk 24) | 8.0 (minSdk 26, incluye 8.1), confirmado (ERS 1.15) |
| Paquete | `com.finca.pagopeones` | se mantiene. La v1 instalada en el celular es el APK debug de GitHub Actions (llave de depuración no conservada): la 2.0 **no** se instala encima; se desinstala la v1 (decisión 2026-12-12, RT-08). Desde la 2.0, firma release y actualizaciones encima |
| Release | R8 + shrinkResources, meta APK < 2 MB | firma con `keystore.properties` fuera de git; APKs en `entrega/PlanillaDeCampo-vX.Y.apk`; APK lo más liviano posible: sin librerías innecesarias, R8 + shrinkResources; referencia < 10 MB (RNF-11; pasarse un poco no impide la entrega) |
| CI | GitHub Actions compila un APK debug en cada push a `main` | **(POR CONFIRMAR)** si se conserva |

- Migración desde la v1 (Módulo 10, RF-53..55): **descartada** (decisión 2026-12-12): la v1 solo calculaba el monto y se desinstala; la 2.0 arranca con la tarifa N.º 1 en los valores por defecto (iguales a los de la v1).
- JDK: el de Android Studio (`C:\Program Files\Android\Android Studio\jbr`).

## Estructura y comandos (v2, rama Desarrollo)
```
core/   Kotlin puro (com.finca.pagopeones.core): Calculo, Jornada (reparto, descripción, cuadre), Periodo, Formato, Seguridad (PBKDF2), Catalogo (datos iniciales y UUID v5), Informes (ResumenPlanilla, DatoPago/DatoJornada), Documento (bloques de un PDF) y Plantillas (las 3 plantillas, Comprobante, texto breve)
app/    Android: data/ (Esquema.kt generado, Bd + Planilla = repositorio, PlanillaDb, PdfPlanilla dibuja el DocumentoPdf, ImagenComprobante el PNG, Archivos comparte con FileProvider), ui/ (pantallas Compose), PlanillaViewModel, MainActivity
Documentacion/   ERS, HU, CU, Modelo de Dominio, Procesos y Diagramas/
entrega/         APKs firmados por versión (fuera de git)
```
- Pruebas: `$env:JAVA_HOME="C:\Program Files\Android\Android Studio\jbr"; .\gradlew.bat :core:test :app:testDebugUnitTest`
- APK debug: `.\gradlew.bat :app:assembleDebug` → `app/build/outputs/apk/debug/app-debug.apk`
- APK de entrega (firmado con la llave de la empresa, la misma de Calculos_Ventas; Gradle lee el archivo, nunca se abre ni se copia): `.\gradlew.bat :app:assembleRelease "-Pfirma=C:\Users\User\Desktop\Calculos_Ventas\keystore.properties"` → copiar `app/build/outputs/apk/release/app-release.apk` a `entrega/PlanillaDeCampo-vX.Y.apk` y verificar con `apksigner verify --print-certs` (mismo certificado SHA-256 que los APK de Calculos_Ventas). Sin `-Pfirma` se usa `keystore.properties` de la raíz si existe; si no, sale sin firmar.
- `Esquema.kt` **no se edita a mano**: se genera desde el SQL de la ERS con `python Documentacion/Herramientas/generar_esquema.py`.
- La lógica de la base de datos vive en `Planilla` sobre la interfaz `Bd`, para probarla en la JVM con sqlite-jdbc (`JdbcBd` en las pruebas) sin emulador.
- El CI de GitHub Actions (`.github/workflows/build-apk.yml`) sigue siendo el de la v1 (Gradle 8.4, android-34): fallará cuando la v2 llegue a `main` si no se actualiza o se quita (POR CONFIRMAR).
- El usuario no usa el emulador (su computadora es lenta): validar con pruebas y build; él revisa la app en el celular.

## Metodología de trabajo (la de Calculos_Ventas)
1. **Documentar antes de programar.** Cada cambio de alcance entra primero en la documentación, el usuario la revisa y después se implementa. Si una regla no está clara, se pregunta antes de programar.
2. **Documentos** (carpeta `Documentacion/`, formato `.docx`), cada uno con su historial de versiones:
   - **ERS** (IEEE 830): Introducción, Descripción General, Requisitos Específicos por módulo, Requisitos No Funcionales y Apéndices (ejemplos numéricos, estructura JSON, modelo de datos con sus migraciones, trabajo futuro).
   - **Historias de Usuario**, por módulo.
   - **Casos de Uso**: actores, diagrama general (CU-00) y casos expandidos.
   - **Modelo de Dominio**: catálogo de clases, relaciones y diagrama.
   - **Procesos**: operativos, de apoyo y de gestión (P1, P2, …).
3. **Identificadores con numeración estable** (los nuevos siempre al final, nunca se renumera): RF (funcionales), RN (negocio), RP (presentación), RT (técnicos), RNF (no funcionales), HU, CU, P.
4. **Diagramas** en `Documentacion/Diagramas/` (Casos de Usos, Modelo de Dominio, Procesos, Bases de Datos, C4 niveles 1–4), dibujados con scripts propios en Python (Pillow) en estilo PlantUML/draw.io; no se ejecuta el jar de PlantUML.
5. **Portadas:** «Elaborado por: Andrés Araya Agüero» y la fecha (mes, año).
6. Los documentos que el usuario ya editó a mano se corrigen **editando el XML del .docx**, nunca regenerándolos.
7. **Versiones enlazadas:** cada entrega cita su documentación (ej. «ERS 2.1, HU v3, CU 1.2; app 2.1») y el `versionName`/`versionCode` sube en cada APK.
8. **Ramas de git:** `main` (estable), `Desarrollo` (código), `Documentacion` (documentos). Commits en español que digan qué RF/versión cubren.
9. **Ejemplos numéricos reales** en el Apéndice A de la ERS, y cada uno con su prueba en `core`.

## Alcance v2 (ERS 1.15, en revisión con el usuario)
Fuente de verdad: `Documentacion/ERS.docx` (87 RF, RN-01..42, RT-01..11, RP-01..11, RNF-01..11; Apéndice E sin puntos abiertos desde la 1.15).
Diagrama entidad-relación: `Documentacion/Diagramas/Bases de Datos/Diagrama entidad-relacion.png`, generado desde el SQL de la ERS con `python Documentacion/Herramientas/diagrama_bd.py Documentacion/Herramientas/generar_ers.py "Documentacion/Diagramas/Bases de Datos/Diagrama entidad-relacion.png"` (regenerarlo cuando cambie el esquema; la ERS lo inserta en el Apéndice C). Archivo de la base: `planilla_campo.db`.
Prototipo de pantallas (canvas, verde y blanco): https://claude.ai/artifact/VyYEoQcTz4H1Prtz9Xbi7U
Módulos: 1 Inicio · 2 Registro y cálculo de la jornada · 3 Historial · 4 Trabajadores · 5 Cultivos y actividades · 6 Tarifas · 7 Compartir e informes · 8 Ayuda · 9 Administración y seguridad · 10 Migración desde la 1.0 (descartado, RF-53..55 sin renumerar) · 11 Cuentas de usuario y acceso (RF-68..77).

Decisiones del usuario (2026-12-12):
- Cada cálculo se guarda en SQLite como **jornada**: trabajador + fecha (hoy por defecto; «Cambiar fecha» permite un día anterior, nunca futuro) + tipo (Normal/Dura **para todo el día**) + **horas del día** (empiezan en 8 h; botón rápido «8 h» y + / −, sin botón de 10 h) + una o varias **labores** (lote + actividad + horas) + **descripción del día** (automática) + nota opcional.
- **Horas por labor**: la suma de las labores = horas del día. El pago se calcula sobre el total del día (extras sobre las 8 h) y el total se **reparte** entre las labores en proporción a sus horas (costo por cultivo).
- **Actividades = catálogo compartido**, con estado activo/inactivo. Cada una es **general** (`actividades.general = 1`: todos los cultivos, también los futuros) o **propia** de los cultivos marcados en `cultivo_actividades` (RN-25).
- Trabajador: id, nombre, apellidos, teléfono **opcional** (solo dato de contacto; no se muestra al registrar jornadas ni en la lista, solo en el detalle), fecha de registro (automática), estado activo/inactivo. Sin cédula por ahora.
- Cultivo = la **especie** (Ñame, Camote…; en la finca le dicen «tipo de cultivo»): id, nombre, descripción, estado, **sin columna tipo**; los iniciales (Tiquisque, Ayote, Camote, Ñame) con los **mismos nombres y UUID fijos que Calculos_Ventas** (UUID v5, ERS Apéndice C.2).
- **Lote** = cada siembra de un cultivo (Ñame 1, Ñame 2, Camote 1): pertenece a un cultivo, nombre único, **fecha de siembra** (opcional si no se sabe; la app muestra la edad del lote), la descripción puede decir el sector. Las labores citan el lote; las actividades se asocian al cultivo y valen para todos sus lotes. Los lotes se crean en la app (UUID v4), no hay iniciales. Se llaman **lotes** (confirmado).
- Nueva jornada (decisión 2026-12-12, ERS 1.1): se eligen las horas del día; la app muestra «Asignadas X de Y · faltan/sobran» y no guarda hasta que cuadren; las labores se agrupan por lote; la **descripción del día se arma sola** (RN-23): «Camote 1: abonar (2 h) y fumigar (4 h). Ñame 1: cargar (4 h).»; el texto libre pasa a ser «nota adicional».
- **Una sola jornada por trabajador y día** (confirmado, RN-12, UNIQUE (trabajador_id, fecha)); esa jornada se divide en labores de varios lotes y actividades.
- **Jornadas (historial), ERS 1.3:** botón desplegable de periodo (Hoy, Semana = lunes a domingo (confirmado: a veces se trabaja el domingo por cosechas o fuerza mayor), Mes, Todo, Rango de fechas desde–hasta, puede abarcar varios meses) y desplegable de trabajador. **Informe de planilla en PDF** (ERS 1.12, RF-79..80, RN-39, RT-10, RP-11; uso gerencial de los socios): filtros de periodo, trabajador (todos o uno) y estado de pago; resumen, por trabajador, costo por cultivo y lote, por grupo de actividades y detalle de jornadas; vista previa en la app y se comparte como PDF (PdfDocument + PdfRenderer nativos, FileProvider, sin librerías ni permisos), más un texto breve. **3 plantillas fijas de PDF** (ERS 1.13, RF-84) que se llenan con los datos de SQLite; los filtros solo escogen los datos: (1) informe general (con un periodo de más de una semana agrega gasto por semana y por trabajador × semana, pagos del periodo y anexo de detalle por trabajador con interruptor), (2) estado de cuenta de un trabajador, (3) comprobante de pago. Ejemplos de un mes con 6 trabajadores en `Documentacion/Ejemplos/` (script `Documentacion/Herramientas/generar_informes_ejemplo.py` con `informes_ejemplo_datos.json`). **Comprobante de pago** por trabajador y periodo (una fila por jornada con fecha y monto; total = suma de los totales ya redondeados, RN-27), que se comparte **como imagen PNG** (Bitmap de Compose + FileProvider, sin permisos), PDF (RF-81) o texto. El encabezado lleva el nombre de la **sociedad**: «Hermanos Araya» (RF-67, editable en Administración confirmando la contraseña; cada pago guarda el nombre con que se emitió). El domingo se paga con la **misma tarifa** (RN-42, confirmado). Corregir una jornada la recalcula con **su tarifa original** (RF-20, confirmado: si se trabajó a ₡1 200 la hora, se corrige a ₡1 200 aunque después cambien los precios).
- **Búsqueda «¿Cuánto se le debe a…?»** (ERS 1.4, RF-64, RN-28): sugerencias mientras se escribe (cada palabra = inicio de una palabra del nombre, sin tildes ni mayúsculas, incluye inactivos) con lo pendiente del periodo; al elegir se abre su comprobante.
- **Pagos** (ERS 1.4, RF-63, RF-65, RF-66, RN-29, RN-30): en Costa Rica «cancelar» = pagar, pero en el botón se dice «Ejecutar pago» (ERS 1.6; antes «Marcar como pagado») y las confirmaciones usan «No, volver» (nunca «Cancelar»). El comprobante se puede solo ver, compartir o marcar como pagado; al pagar se guarda en `comprobantes` (número, `pagado_en`) + `comprobante_jornadas`, y esas jornadas pasan a **pagadas** (el estado se deduce, sin columna en `jornadas`). Un comprobante nuevo solo incluye jornadas pendientes; lo que se le debe = suma de pendientes. Un disparador impide una jornada en dos pagos vigentes. Anular pago confirmando la contraseña (queda `anulado_en` y motivo, no se borra). Jornada pagada no se corrige ni elimina sin anular el pago. Filtro Todas / Pendientes / Pagadas. JSON: `estado_pago`, `comprobante_uuid` y lista `comprobantes`.
- **Actividades iniciales** (lista definitiva de los socios, 2026-12-15, ERS 1.11 Apéndice C.3; UUID v5 `empresa:actividad:<nombre en minúscula>`; grupos `empresa:grupo-actividad:<nombre en minúscula>`): **32 en 8 grupos** (tabla `grupos_actividad`, `actividades.grupo_id`, RN-38, RF-78; el selector de labores las muestra por grupo y tiene «+ Nueva actividad» para crear una en el momento). Preparación de terreno: Mecanizar (arar con maquinaria), Lomillar, Alistar terreno. Semilla: Seleccionar semilla (ñame, tiquisque), Pelar semilla (ñame), Picar semilla (ñame, tiquisque, camote), Cortar semilla (camote), Curar semilla (ñame, tiquisque), Preparar y ensacar semilla (tiquisque). Siembra: Hacer huecos (tiquisque), Sembrar semilla, Enterrar semilla. Control de maleza: Sellar (paraquat + sellador, producto Zeus), Limpiar con guadaña, Limpiar con machete. Manejo del cultivo: Aporcar (tiquisque), Abonar, Aplicar insecticida, Aplicar fungicida, Aplicar foliar, Regar (camote), Juntar varillas (ñame). Cosecha: Buscar y arrancar (tiquisque), Cortar ayote (ayote), Cosechar, Seleccionar producto, Pesar, Cargar y acomodar sacos. Transporte: Jalar semilla o producto, Transportar peones. Supervisión: Supervisar trabajo, Supervisar venta. Las que no dicen cultivo son generales (20); propias 12. Ejemplo real del 07/12: «Camote 1: abonar (2 h) y aplicar insecticida (4 h). Ñame 1: cargar y acomodar sacos (4 h).»
- Fecha: hoy por defecto o un día anterior elegido; `registrada_en` siempre la pone el sistema; se **muestra dd/mm/aaaa**; en BD y JSON va ISO `aaaa-mm-dd`.
- Paleta de la app: **verde y blanco** (logo: verde #17633A, blanco y verde claro #8FD19E). Los documentos .docx conservan el formato (azul) de la ERS de Calculos_Ventas.
- **Pagos como constancia** (ERS 1.13, RF-82, RF-83, RN-40; pedido del usuario: si un peón reclama «esa semana no me la pagaste», enseñarle el comprobante): pantalla **Pagos realizados** (todos los pagos con quién los firmó) y **estado de cuenta** por trabajador, semana por semana, con cada día pagado (N.º, fecha, hora, quién) o pendiente. Un pago **nunca se borra ni se modifica**, solo se anula; `comprobante_jornadas` guarda copia de lo pagado (fecha, tipo, horas, descripción, monto) y disparadores lo protegen (`comprobantes_sin_borrar`, `comprobantes_solo_anular`, `comprobante_jornadas_fijas`, `jornada_pagada_sin_borrar/_sin_cambios`).
- **JSON retirado de la 2.0** (decisión 2026-12-15, ERS 1.12): «por el momento no sirve para nada»; RF-44 y RF-46 quedan retirados (sin renumerar), sin tabla `respaldos`, y la estructura JSON del Apéndice B queda como propuesta para el futuro sistema central (Apéndice D). Se conservan los UUID en todo registro y el UUID y nombre del dispositivo, para conectarlo después. **Copia de seguridad** (ERS 1.14, RF-85..87, RN-41, RT-11): botón semanal en Administración que genera la base completa con `VACUUM INTO` y la comparte con ACTION_SEND a una carpeta privada de Google Drive (la app sigue **sin permiso de internet**; Drive la sube cuando hay señal); aviso en el Inicio a los 7 días; «Restaurar desde una copia» en la primera apertura y en Administración (contraseña del administrador general de la copia; reemplaza, no mezcla); Auto Backup de Android como extra; tabla `respaldos`. Reparto al colón **confirmado** (RN-11): los socios prefieren la trazabilidad completa.
- **Prioridad del usuario (2026-12-15): primero que la app funcione 100 % local.** Mejora futura (Apéndice D, no se programa ahora): sincronizar con una base de datos web en un servidor (plan gratuito por definir) cuando haya internet al llegar a la casa, sin dejar de guardar local (en el campo no hay señal), y respaldar esa base del servidor en Google Drive, en otro ambiente.
- **Cuentas e inicio de sesión** (ERS 1.6–1.8, Módulo 11, RF-68..77, RN-31..37): sin sesión iniciada no se usa **nada** de la app. Usuario + contraseña (mínimo 8, letras y números, PBKDF2 con sal, nunca en el JSON). **Las 3 cuentas vienen con la app** (UUID v5 fijos `empresa:usuario:<usuario>`, ERS C.5): Andrés Araya Agüero (`andres`, administrador general, el encargado de TI), Iván Araya (`ivan`) y Edward Araya (`edward`), personales; en el celular **no se crean cuentas** (un socio nuevo = nueva versión de la app). Cada socio usa su propio celular. **Configuración inicial presencial** (decisión 2026-12-15, RF-68, RN-37), una sola vez por celular y con Andrés presente: (1) se genera la contraseña temporal de Andrés, entra con ella y crea la suya; (2) se muestra el código de recuperación de ese celular (uno por celular); (3) «¿De quién es este celular?» (Iván / Edward / Andrés), Andrés verifica que sea la persona correcta; (4) se genera la temporal del dueño, entra con ella y crea la suya (RF-77). Solo se activan ahí la cuenta de Andrés y la del dueño; las demás quedan «sin activar» y solo Andrés las activa (RF-71), para que nadie firme a nombre de otro. Contraseña temporal: 10 caracteres al azar, letras y números, sin 0 O 1 l I (RN-36). Si un socio olvida la suya, le presta el celular a Andrés, que la restablece con otra temporal (y desbloquea) y se repite el cambio obligatorio. Todas las cuentas tienen las mismas funciones; Andrés además restablece, activa y desactiva cuentas (nunca se borran). El PIN se elimina: las acciones delicadas (tarifa, eliminar jornada, ejecutar/anular pago, nombre de la sociedad) piden la contraseña de quien tiene la sesión. La sesión se bloquea tras **60 minutos sin uso**. **Firma del pago = nombre completo + usuario de la cuenta, confirmada con su contraseña** (no firma dibujada; el trabajador no firma, se le envía la imagen): «Pagado por: Andrés Araya Agüero (andres) · fecha y hora». Auditoría: `registrada_por`/`modificada_por` en jornadas, `creada_por` en tarifas, `pagado_por`/`pagado_por_nombre`/`pagado_por_usuario`/`anulado_por` en comprobantes, `usuarios.activada_en`, `dispositivo.dueno_id` y tabla `bitacora` que no se edita ni se borra (triggers).

Modelo de datos (BD v1, ERS Apéndice C): `usuarios`, `bitacora`, `dispositivo`, `trabajadores`, `cultivos`, `lotes`, `actividades`, `cultivo_actividades`, `tarifas` (historial inmutable; cada jornada guarda su `tarifa_id`), `jornadas` (con `horas`, `descripcion` automática y `nota`), `labores` (`lote_id` + `actividad_id`, con un trigger que valida que la actividad sea del cultivo del lote, y `monto` del reparto), `resultados_jornada`, `comprobantes` (pagos), `comprobante_jornadas`, `grupos_actividad`, `respaldos`, `seguridad`.

## Documentación: cómo se genera
- `Documentacion/ERS.docx` se genera con `Documentacion/Herramientas/generar_ers.py`, que usa como machote la ERS de Calculos_Ventas (estilos, portada, tablas, pie de página): `python Documentacion/Herramientas/generar_ers.py Documentacion/ERS.docx` (sin `-I`, para que encuentre python-docx).
- Mientras el usuario no edite el .docx a mano, los cambios se hacen en el script y se regenera. **Desde que lo edite a mano**, se corrige editando el XML del .docx, nunca regenerándolo.
- Para revisar cómo se ve: convertir a PDF con Word (COM) en el scratchpad y renderizar páginas con PyMuPDF (`fitz`).
- **Documentos de análisis (v1, basados en la ERS 1.15):** `Historias de Usuario.docx` (HU v1: 87 historias, HU-xx = RF-xx), `Casos de Uso.docx` (CU 1.0: CU-01..CU-26 y CU-00), `Modelo de Dominio.docx` (1.0) y `Procesos.docx` (1.0: P1–P11; operativos P1–P3, apoyo P4–P8 y P11, gestión P9–P10). Se regeneran todos, con sus diagramas, con `python Documentacion/Herramientas/generar_documentacion.py`. Las fuentes de datos son `datos_casos_uso.py`, `datos_procesos.py` y `diagrama_dominio.py` (CLASES, RELACIONES); las historias están en `generar_historias.py`; el formato común (machote de la ERS de Calculos_Ventas, portada, historial, tablas) en `doc_comun.py`; las primitivas de dibujo en `dibujo_comun.py`.
- Diagramas: `Diagramas/C4/` (`diagramas_c4.py`, niveles 1–4), `Diagramas/Casos de Usos/` (`diagramas_casos_uso.py`), `Diagramas/Modelo de Dominio/Modelo_Dominio.png` (`diagrama_dominio.py`), `Diagramas/Procesos/` (`diagramas_procesos.py`) y `Diagramas/Bases de Datos/` (`diagrama_bd.py`).
- Si el usuario tiene abierto un .docx en Word (existe `~$…docx`), no se regenera ese documento ni se cierra Word.
