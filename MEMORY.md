# MEMORY — Planilla de Campo (Cal_HorasLaborales; antes «Pago de Peones»)

## Proyecto
App Android sin internet para calcular y registrar el pago diario de los peones agrícolas de la finca de una sociedad de 3 hermanos en Costa Rica. Se paga por jornada según horas trabajadas y esfuerzo (Normal o Dura), en colones.

## Por qué
- Pagar **rápido y sin errores**, con las mismas reglas para los 3 hermanos.
- Los precios se cambian solo en reunión de los 3: por eso la app muestra la fecha del último cambio, guarda el historial de tarifas y pide la contraseña de la cuenta para cambiarlas.
- Desde la v2 el proyecto es **formal y va a crecer**; se usan la metodología y el stack de `Calculos_Ventas` para que todas las apps de la empresa tengan la misma tecnología.
- **Sistema central (futuro):** más adelante una API cargará los datos a un sistema central de la empresa junto con los de Calculos_Ventas. Por eso todo registro lleva identificador único. El JSON se retiró de la 2.0 (ERS 1.12) porque hoy nadie lo recibe.
- **Uso gerencial:** los socios quieren saber cuánto se gastó en mano de obra (en un peón, en un mes, por cultivo): para eso es el informe de planilla en PDF, que prefieren «mil veces» sobre el texto.

## Historial
- **2026-12-15 · Incremento 2 y entrega de la app 2.0 (rama Desarrollo, sin commit):** pagos (ejecutar con firma y contraseña, anular con motivo), comprobante como imagen PNG, PDF o texto (y WhatsApp si hay teléfono), «¿Cuánto se le debe a…?», filtro Todas/Pendientes/Pagadas, Pagos realizados, estado de cuenta semana por semana, informes con las 3 plantillas de PDF y vista previa, texto breve, Administración (sociedad y nombre del celular), bitácora y ayuda con ejemplos en vivo. **Sin copia de seguridad** (el usuario la dejó fuera de este incremento: RF-85..87 pendientes). Firmado con la misma llave de Calculos_Ventas (decisión del usuario). `entrega/PlanillaDeCampo-v2.0.apk`, 1.6 MB; 50 pruebas (39 core + 11 base de datos). Antes de instalarla hay que desinstalar la 1.0 (RT-08).
- **2026-12-15 · Inicio de la programación v2 (incremento 1, rama Desarrollo, sin commit):** build migrado a Gradle 9.9.3 / AGP 9.5.3 / Kotlin 2.4.21 / Compose; módulo `core` (cálculo, redondeo, reparto, descripción del día, periodos, formato, contraseñas, catálogo con UUID fijos) y la base de datos con el SQL de la ERS (`Esquema.kt` generado con `generar_esquema.py`); pantallas de configuración inicial, sesión, inicio, nueva jornada, jornadas, trabajadores, cultivos y lotes, actividades, tarifas, mi cuenta y cuentas. 42 pruebas (32 core + 10 base de datos) y APK release de 1.5 MB. El usuario pidió avanzar «con proyectitos pequeños» y después unificar la base de datos con Cuentas_Siembra, Siembra (Django) y Calculos_Ventas en un sistema general. Siguiente incremento: pagos y comprobantes; después informes PDF, copia de seguridad y bitácora.
- **2026-12-15 · Documentación de análisis v1:** Historias de Usuario v1 (87 HU, una por RF), Casos de Uso 1.0 (26 CU, CU-00 general), Modelo de Dominio 1.0 (24 clases), Procesos 1.0 (P1–P11) y diagramas C4 niveles 1–4, todos a partir de la ERS 1.15 y generados con scripts propios (`Documentacion/Herramientas/generar_documentacion.py`). Pendiente: que el usuario los revise y dé el visto bueno para programar en la rama Desarrollo.
- **2026-12-15 · ERS 1.15:** se cierran los puntos abiertos: corrección con la tarifa original, domingo con la misma tarifa, Android 8.0 (el usuario dijo «8.5», que no existe), APK lo más liviano posible (más de 10 MB es tolerable). Primer diagrama entidad-relación (17 tablas).
- **2026-12-15 · ERS 1.14:** reparto al colón confirmado (prefieren trazabilidad; las diferencias de ₡100-200 al cierre no importan). Copia de seguridad semanal de la base completa a Google Drive con el menú de compartir (sin internet en la app) y restaurar desde la copia. El usuario quiere **primero la app 100 % local**; la sincronización con una base de datos web y sus copias en Drive son mejora futura. Descartó GitHub para datos.
- **2026-12-15 · ERS 1.13:** los pagos quedan como constancia permanente (pantalla Pagos realizados y estado de cuenta por trabajador) para responder reclamos de semanas «no pagadas». Tres plantillas fijas de PDF (informe general, estado de cuenta, comprobante) que se llenan con los datos de la base; el usuario lo pidió así: «da igual los filtros, deberían existir las planillas y se cargan con los datos». Ejemplo de un mes con 6 trabajadores.
- **2026-12-15 · ERS 1.12:** se quita el JSON de Compartir (pasa a trabajo futuro); Compartir pasa a ser «Informes»: informe de planilla en **PDF** con filtros de periodo, trabajador y estado de pago, vista previa y envío por WhatsApp; el comprobante también en PDF. Ejemplos en `Documentacion/Ejemplos/`.
- **2026-12-15 · ERS 1.11:** lista definitiva de **32 actividades en 8 grupos** (20 generales, 12 propias); crear actividades nuevas en el momento debe estar «a mano» (botón «+ Nueva actividad» en el selector de labores).
- **2026-11-04 · v1.0:** calculadora (Normal/Dura + horas), desglose, total redondeado, compartir, Configuración con PIN opcional, manual. Kotlin + XML + SharedPreferences, sin BD. APK debug automático por GitHub Actions.
- **2026-12-12 · inicio v2:** se formaliza el proyecto y se migra al stack de Calculos_Ventas. Se actualizaron CLAUDE.md y MEMORY.md; se guardó la v1 en `Documentacion/Requisitos v1.0 (CLAUDE.md original).md`; se generó la **ERS 1.0** (`Documentacion/ERS.docx`) y el prototipo de pantallas: https://claude.ai/artifact/VyYEoQcTz4H1Prtz9Xbi7U
- **2026-12-15 · ERS 1.10:** los socios escogen el nombre **Planilla de Campo** y el logo del **sol sobre los lomillos** (los consideran los más significativos). Propuestas descartadas: Jornales, Pago de Peones, Jornal Araya; logos brote y colón, tubérculo, monograma HA. Página de propuestas: https://claude.ai/artifact/GXV1KZ1ET6sTiZJ58jv3E1
- **2026-12-15 · ERS 1.9:** lista real de 21 actividades de los socios (16 generales, 5 propias); el ejemplo del 07/12 pasa a «abonar y aplicar insecticidas… cargar».
- **2026-12-15 · ERS 1.8:** las 3 cuentas (Andrés, Iván, Edward) vienen con la app; cada celular se configura una vez en persona con el usuario: él activa su cuenta y la del dueño con contraseñas generadas. Solo el dueño se activa ahí; las demás, solo el administrador.
- **2026-12-15 · ERS 1.7:** respuestas sobre cuentas: las cuentas personales las crea solo el administrador general con una contraseña temporal generada; cambio obligatorio al primer ingreso y tras cada restablecimiento; bloqueo por inactividad de 60 min; la firma del pago lleva nombre completo y usuario; el trabajador no firma.
- **2026-12-12 · ERS 1.6:** inicio de sesión obligatorio con usuario y contraseña; administrador general (el usuario) y cuentas personales de los hermanos, cada uno en su celular; el pago se ejecuta y se firma con el nombre de la cuenta (auditoría de quién pagó qué comprobante); bitácora; el PIN desaparece.
- **2026-12-12 · ERS 1.5:** semana de lunes a domingo confirmada; comprobante con el nombre de la sociedad «Hermanos Araya».
- **2026-12-12 · ERS 1.4:** búsqueda «¿Cuánto se le debe a…?» con sugerencias; estado de pago de las jornadas; el comprobante se puede ver, compartir o marcar como pagado (y anular con PIN).
- **2026-12-12 · ERS 1.3:** historial con desplegable de periodo y rangos de fechas, informe general y comprobante de pago por trabajador como imagen; una jornada por día confirmada; migración desde la v1 descartada.
- **2026-12-12 · ERS 1.2:** respuestas de los socios (lotes con fecha de siembra, días anteriores, teléfono opcional, actividades generales y propias, la v1 se desinstala). Página explicativa del modelo de datos: https://claude.ai/artifact/3Q2XaKVgzarMb5g4RgTFys
- **2026-12-12 · ERS 1.1:** se rediseña «Nueva jornada» con el ejemplo real del 07/12 (2 h abonar + 4 h fumigar Camote 1, 4 h cargar Ñame 1 = 10 h → ₡12 000): horas del día, labores agrupadas por **lote**, descripción del día automática. Nueva tabla `lotes`; el cultivo pierde «tipo». Prototipo actualizado.

## Reglas de pago (resumen; el detalle está en CLAUDE.md y en la ERS)
- Jornada base 8 h a ₡1 200/h. Dura suma ₡2 000 de reconocimiento.
- Extras (más de 8 h): ₡1 300/h en normal, ₡2 000/h en dura; en dura con extras **no** se suma el reconocimiento (interruptor apagado).
- Menos de 8 h: horas × ₡1 200, sin reconocimiento (configurable).
- Total redondeado al millar más cercano (< 500 baja, ≥ 500 sube), configurable.
- Horas válidas: más de 0 y hasta 16 por día, en medias horas.

## Decisiones tomadas (2026-12-12)
- Mismo stack y metodología que Calculos_Ventas; SQLite como base local.
- Cada cálculo es una **jornada** guardada: trabajador, fecha (hoy o un día anterior elegido), tipo para todo el día, una o varias **labores** (cultivo + actividad + horas) y descripción.
- Horas **por labor**; el pago se calcula sobre el total del día y se reparte entre las labores según sus horas.
- Actividades en **catálogo compartido**: unas **generales** (todos los cultivos) y otras **propias** de cada cultivo.
- Trabajador: nombre, apellidos, teléfono opcional (solo contacto, no se muestra en jornadas), fecha de registro, estado. Sin cédula por ahora. Cultivo (= especie): nombre, descripción, estado.
- La finca tiene varias siembras del mismo cultivo (Ñame 1, Ñame 2): se modelan como **lotes** de ese cultivo, con fecha de siembra; el costo se ve por lote y por cultivo.
- Una jornada normalmente es de 8 h (pantalla: solo botón rápido «8 h» y + / −); a veces más con varias actividades en varios lotes; la descripción del día se concatena sola agrupando por lote.
- Cultivos iniciales con los mismos nombres y UUID fijos que Calculos_Ventas.
- Fecha mostrada `dd/mm/aaaa`; guardada en ISO.
- Paleta **verde y blanco**.
- Una sola jornada por trabajador y día (dividida en labores).
- Pago a los peones: se les envía un **comprobante de pago como imagen** (también se puede en PDF para archivar) (lo más rápido y habitual para ellos), con cada día trabajado, su monto y el total del periodo. Los informes generales son para los socios.
- «Cancelar» en la finca significa **pagar**: al pagar, las jornadas quedan pagadas y dejan de estar pendientes. En la app se escribe «Marcar como pagado» para no confundirlo con «cancelar = volver».
- La sociedad dueña de la finca se llama, por ahora, **Hermanos Araya**; ese nombre va en los comprobantes.
- Normalmente se trabaja de lunes a sábado (o a viernes), pero a veces también el domingo; la semana de los informes es de lunes a domingo.
- Informes por periodo: hoy, semana, mes, todo o rango libre (ej. 01/12 al 30/01).
- La lista de actividades la arman el usuario y uno de sus hermanos y la envían para cargarla en la base, en vez de digitarla.
- Migración desde la v1 descartada: la v1 no guardaba nada útil y se desinstala.
- Para usar la app hay que iniciar sesión. El usuario es el **administrador general** (controla la recuperación de contraseñas de sus hermanos); sus hermanos tienen **cuentas personales** con las mismas funciones. Cada uno usa su propio celular.
- Quien paga **firma con el nombre de su cuenta** (no con firma dibujada), para saber cuál hermano hizo cada pago y con qué comprobante. La firma lleva nombre completo y usuario: «Andrés Araya Agüero (andres)». El trabajador no firma; se le envía la imagen.
- Los socios son el usuario (Andrés Araya Agüero, administrador general y encargado de TI de la empresa), Iván Araya y Edward Araya. Sus cuentas vienen con la app. El usuario prefirió configurar en persona cada celular (una sola vez) para verificar que cada quien active su propia cuenta: como la app es local, no hay nube para crear o recuperar contraseñas. Si un hermano olvida la suya, le presta el celular al usuario y este la restablece.
- Bloqueo por inactividad de **60 minutos**: 10 eran muy pocos, porque a veces se sacan cuentas en papel con la app abierta.

## Decisiones pendientes (ERS, Apéndice E)
- Ninguna desde la ERS 1.15.
- Fecha de las portadas (se usó «Diciembre, 2026»).

Detalle técnico y convenciones: ver CLAUDE.md.
