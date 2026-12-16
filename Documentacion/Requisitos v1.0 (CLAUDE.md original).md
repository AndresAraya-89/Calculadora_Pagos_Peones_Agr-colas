# Proyecto: Calculadora de Pago Peones Agrícolas (Android)

## Contexto
Somos una sociedad de 3 hermanos con una finca en Costa Rica. Les pagamos a
nuestros peones agrícolas por jornada, según las horas trabajadas y el esfuerzo
realizado. Necesitamos una app **instalable** y lo más liviana posible para
celulares Android, que calcule rápido y sin errores cuánto pagarle a cada
trabajador, en colones costarricenses (₡).

## Requisitos técnicos
- **No debe ser una aplicación web.** Tiene que ser una app nativa de Android
  que se instale en el celular y funcione **100 % sin internet**.
- Lenguaje: **Kotlin**, con vistas nativas de Android (XML), **sin** Jetpack
  Compose y con el mínimo de librerías externas posible.
- Android 7.0 (API 24) o superior.
- Guarda la configuración con `SharedPreferences`.
- Para compartir, usa el `Intent` nativo de Android (`ACTION_SEND`), sin
  librerías extra.
- Activa R8 / minify y shrinkResources en release. Meta: un **APK menor a 2 MB**.
- Sin permisos especiales (ni internet, ni ubicación, ni almacenamiento).
- Interfaz en español, botones grandes y fáciles de tocar, texto legible al sol
  (alto contraste) y pensada para usar con una sola mano.
- Montos con formato costarricense: `₡12 000`.
- Proyecto de Gradle listo para abrir en Android Studio.
- Incluye instrucciones paso a paso para:
  - Generar el APK firmado en modo release.
  - Instalar el APK en el celular sin la Play Store (activar "Instalar apps
    desconocidas") y compartirlo por WhatsApp con los demás.

## Reglas de cálculo (valores por defecto, todos editables)
| Parámetro | Valor |
|---|---|
| Horas de una jornada base | 8 |
| Precio por hora normal | ₡1 200 |
| Reconocimiento por jornada dura | ₡2 000 |
| Hora extra en jornada normal | ₡1 300 |
| Hora extra en jornada dura | ₡2 000 |

### Tipos de jornada
1. **Normal (8 h):** 8 × 1 200 = ₡9 600
2. **Dura (8 h):** 8 × 1 200 + 2 000 = ₡11 600
3. **Normal con horas extra (más de 8 h):** 8 × 1 200 + extras × 1 300
   - Ejemplo con 10 h: 9 600 + 2 × 1 300 = ₡12 200
4. **Dura con horas extra (más de 8 h):** 8 × 1 200 + extras × 2 000
   - Ejemplo con 10 h: 9 600 + 2 × 2 000 = ₡13 600
   - Por ahora **no** se suma el reconocimiento de ₡2 000 en este caso.
     Agrega un interruptor en Configuración ("Sumar reconocimiento en jornada
     dura con extras") que esté apagado por defecto.

### Casos especiales
- **Menos de 8 horas:** se paga horas × precio por hora normal (sin
  reconocimiento). Debe poder cambiarse en Configuración.
- **Simplificación de la interfaz:** el usuario solo elige "Normal" o "Dura" y
  escribe las horas. La app detecta sola si hay horas extra (más de 8).
- Acepta medias horas (por ejemplo, 9.5).
- Valida los datos: no se aceptan horas negativas, vacías ni mayores a 16.

### Redondeo
El total se redondea al millar más cercano:
- Si los últimos 3 dígitos son **menores a 500**, se redondea hacia **abajo**.
- Si son **500 o más**, se redondea hacia **arriba**.

| Monto | Redondeado |
|---|---|
| 9 600 | 10 000 |
| 11 600 | 12 000 |
| 12 200 | 12 000 |
| 12 500 | 13 000 |
| 13 600 | 14 000 |

En Configuración se puede ajustar:
- Activar o desactivar el redondeo.
- La unidad de redondeo (₡100, ₡500, ₡1 000).
- El modo (más cercano, siempre hacia arriba, siempre hacia abajo).

## Módulos

### 1. Calculadora (pantalla principal)
- Selector de tipo de jornada: Normal / Dura.
- Campo de horas trabajadas, con botones + y − de 0.5 en 0.5.
- Muestra el **desglose**: horas base, horas extra, reconocimiento, subtotal
  y **total redondeado** (grande y destacado).
- Botón "Compartir" que envía el resumen por WhatsApp u otra app.

### 2. Configuración
- Edita todos los valores de la tabla de parámetros y las opciones de redondeo.
- Botón "Restaurar valores por defecto" (pide confirmación).
- Muestra la fecha de la última modificación, ya que los precios los cambiamos
  los 3 hermanos en reunión.
- Opcional: un PIN sencillo de 4 dígitos para evitar cambios accidentales.

### 3. Manual de usuario
- Explica en lenguaje sencillo cómo usar la app.
- Muestra las reglas y los precios **vigentes**, leídos de la configuración
  actual (no escritos a mano), con ejemplos calculados en vivo.
- Explica cómo funciona el redondeo con ejemplos.

## Pruebas obligatorias
Separa la lógica de cálculo en una clase de Kotlin pura (sin dependencias de
Android) y escribe pruebas unitarias con JUnit. Verifica al menos estos casos:
- Normal 8 h → 9 600 → **10 000**
- Dura 8 h → 11 600 → **12 000**
- Normal 10 h → 12 200 → **12 000**
- Dura 10 h → 13 600 → **14 000**
- Subtotal 12 500 → **13 000**
- Normal 6 h → 7 200 → **7 000**

## Entregables
1. El proyecto de Android Studio completo (Kotlin + Gradle), con ícono propio.
2. Las pruebas unitarias de la lógica de cálculo.
3. Un README con las instrucciones para compilar, firmar e instalar el APK.

Antes de programar, confirma conmigo cualquier regla que no esté clara.