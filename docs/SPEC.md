# CatLaunta – Especificación

Launcher de Android en Kotlin + Jetpack Compose, minSdk 26, paquete `com.catlaunta`.
Estilo Niagara Launcher, pero con **categorías** en vez de índice alfabético.

Se construye en 7 pasos, en orden. Cada paso debe compilar y pasar sus tests
antes de empezar el siguiente.

## Decisiones generales

- Nombre de la app: **CatLaunta**.
- Idioma de la UI: **inglés** (fecha, headers de categoría, menús).
  La fecha usa `Locale.ENGLISH` fijo, no el idioma del sistema. Ejemplo: `Mon, May 4`.
- Color único: crema `#EFE5C3` sobre transparente. El wallpaper del sistema se ve detrás.
- Sin cards, sin elevación, sin sombras.
- Arquitectura: ViewModel + StateFlow. Paquetes `data/`, `model/`, `ui/`.
- Persistencia: DataStore (Preferences).

---

## PASO 1 – Base del launcher + datos + robustez

### Base launcher
- `MainActivity` con intent-filter `ACTION_MAIN` + `CATEGORY_HOME` + `CATEGORY_DEFAULT`,
  `launchMode="singleTask"`, `clearTaskOnLaunch="true"`.
- Tema con wallpaper del sistema de fondo (`windowShowWallpaper`, ventana transparente).
- Obtener las apps instaladas con
  `PackageManager.queryIntentActivities(Intent(ACTION_MAIN).addCategory(CATEGORY_LAUNCHER), 0)`.
- Añadir `<queries>` en el manifest para visibilidad de paquetes (API 30+).
- Modelo `AppInfo(label, icon, packageName, activityName, category)`
  (en este paso `category` puede venir con un valor provisional; se resuelve en el Paso 2).

### Robustez
- `BroadcastReceiver` registrado dinámicamente para `PACKAGE_ADDED`, `PACKAGE_REMOVED`
  y `PACKAGE_CHANGED` (con `dataScheme="package"`) que refresque la lista.
- Caché de iconos en memoria (por `packageName`).
- ViewModel con `StateFlow<List<AppInfo>>` (o un `UiState` que lo contenga).
- Carga de apps fuera del hilo principal.

### Hecho cuando
- La app se instala, aparece como opción de Home al pulsar el botón Home, y lista
  las apps (aunque la UI sea provisional). Instalar/desinstalar una app actualiza la lista.

---

## PASO 2 – Categorización automática

- `enum class Category`: `GAMES`, `UTILITIES`, `INTERNET`, `SYSTEM`, `MULTIMEDIA`, `OTHER`.
  Cada una con un icono vectorial monocromo propio (vector drawable, stroke, sin fill):
  - GAMES → gamepad
  - UTILITIES → wrench (llave)
  - INTERNET → globe
  - SYSTEM → gear
  - MULTIMEDIA → play
  - OTHER → grid
- Mapeo de `ApplicationInfo.category` (API 26):
  - `CATEGORY_GAME` → GAMES
  - `CATEGORY_AUDIO`, `CATEGORY_VIDEO`, `CATEGORY_IMAGE` → MULTIMEDIA
  - `CATEGORY_PRODUCTIVITY` → UTILITIES
  - `CATEGORY_SOCIAL`, `CATEGORY_NEWS`, `CATEGORY_MAPS` → INTERNET
  - `CATEGORY_UNDEFINED` → heurística por `packageName` / keywords
    (ej. `browser`, `chrome`, `firefox` → INTERNET; `settings`, `systemui`, `launcher` → SYSTEM; etc.)
  - Cualquier otra cosa → OTHER
- Prioridad de resolución: **override manual > `ApplicationInfo.category` > heurística > OTHER**.
- Override manual: long-press sobre una app → menú para cambiar su categoría.
  Se persiste en DataStore, clave = `packageName`.
- Clase `CategoryResolver` con unit tests. Para que sea testeable en JVM, debe recibir
  datos simples (el int de categoría, el `packageName`, el mapa de overrides) y no
  depender de clases de Android.
- Tests mínimos: cada mapeo de categoría, varias heurísticas, precedencia del override,
  fallback a OTHER.

### Hecho cuando
- `./gradlew testDebugUnitTest` pasa con los tests de `CategoryResolver`.
- Cada `AppInfo` sale con su categoría resuelta y el override sobrevive a reiniciar la app.

---

## PASO 3 – UI estilo Niagara

### Home
- Reloj grande arriba (provisional en este paso; el reloj pixel final es el Paso 4).
- Lista vertical corta de **favoritos**, alineada a la izquierda. Configurable, máximo 8.
  Persistida en DataStore.
- Fondo = wallpaper del sistema (sin pintar nada opaco).
- Long-press en el home → modo de edición de favoritos (añadir, quitar, reordenar).

### Lista completa de apps
- Se abre con swipe desde el borde derecho (o drag vertical).
- Columna vertical con scroll suave (`LazyColumn`), agrupada por categoría,
  cada sección con un header pequeño.
- En el borde derecho, en lugar del scrollbar A–Z de Niagara: **columna fija con los 6
  iconos de categoría**. Tocar un icono hace scroll animado a esa sección. El icono activo
  (según la sección visible) se resalta.
- Tocar una app la lanza con `Intent(ACTION_MAIN)` + `ComponentName(package, activityName)`
  + flags `FLAG_ACTIVITY_NEW_TASK or FLAG_ACTIVITY_RESET_TASK_IF_NEEDED`.
- Long-press sobre una app → menú para cambiar su categoría (Paso 2).
- El botón/gesto Atrás cierra la lista y vuelve al home.

### Estética
- Minimal, iconos monocromos, animaciones suaves, diseño para una mano
  (elementos importantes en la mitad inferior / borde derecho).
- Opcional: ajuste para desactivar animaciones (por si el dispositivo es de bajo refresco).

### Hecho cuando
- Se puede navegar home → lista completa → saltar entre categorías → lanzar una app → volver.

---

## PASO 4 – Fuente pixel + reloj

### Fuente
- Fuente bitmap/pixel como TTF en `res/font` (VT323, Pixelify Sans o 04b_30).
  El archivo TTF lo añade el usuario; el nombre en minúsculas, p. ej. `vt323.ttf`.
- Aplicarla a TODO el texto del launcher (reloj, labels, headers, categorías, menús)
  mediante el `Typography` del tema.

### Reloj
- Arriba a la izquierda: `HH:mm` en formato 24 h, fuente pixel, ~56–64 sp,
  color crema `#EFE5C3`, fondo transparente.
- Línea inferior más pequeña con el formato `EEE, MMM d  NN%`, **en inglés**
  (ejemplo exacto: `Mon, May 4  65%`), donde `NN%` es el porcentaje de batería en vivo.
  - Fecha: `SimpleDateFormat`/`DateTimeFormatter` con `Locale.ENGLISH`.
  - Batería: `BroadcastReceiver` dinámico de `ACTION_BATTERY_CHANGED`.
    Porcentaje = `EXTRA_LEVEL * 100 / EXTRA_SCALE`.
- Se actualiza cada minuto (receiver de `ACTION_TIME_TICK` registrado dinámicamente,
  o un bucle de corrutina alineado al cambio de minuto). Debe parar al salir de pantalla.
- La función que da formato a la hora/fecha/batería debe ser pura y tener unit tests.

---

## PASO 5 – Iconos monocromos estilo line/outline

- Todos los iconos se muestran en color crema `#EFE5C3`, estilo line/outline.
- Orden de resolución del icono de cada app:
  1. **Vector propio** (stroke, sin fill) para apps comunes: reproductor de música,
     galería, archivos, tienda de apps, cámara, ajustes, navegador.
     Se asignan por `packageName` conocido y/o por categoría de la app
     (ej. Poweramp, Aves, Material Files, Droid-ify, Aurora Store, Camera, Settings).
  2. **Capa monochrome** del adaptive icon (`getMonochrome()`, solo API 33+),
     tintada en crema.
  3. **Fallback final**: silueta del icono original tintada en crema.
- Labels en fuente pixel, color crema, sin fondos ni sombras.
- La caché de iconos (Paso 1) guarda ya el resultado tintado.

---

## PASO 6 – Widget de música estilo Poweramp (transparente en el home)

### Layout (entre el reloj y los favoritos)
- Título centrado, fuente pixel.
- Segunda línea: `artista - álbum`, truncada con ellipsis.
- Fila de controles: shuffle, prev, play/pause, next, repeat (vectores crema, outline).
- Sin fondo, sin card.

### Datos reales
- `NotificationListenerService` + `MediaSessionManager.getActiveSessions(listenerComponent)`
  para obtener la `MediaSession` activa (sirve para Poweramp y cualquier reproductor).
- Escuchar cambios de sesiones activas
  (`addOnActiveSessionsChangedListener`).
- `MediaController.Callback`: `onMetadataChanged` (title / artist / album) y
  `onPlaybackStateChanged`.

### Controles
- Vía `MediaController.TransportControls`: `play`/`pause` (según estado), `skipToNext`,
  `skipToPrevious`.
- Shuffle y repeat: `setShuffleMode` / `setRepeatMode`. **Ojo:** verificar el nivel de API
  en el que existen en `TransportControls` (probablemente API 29+; con minSdk 26 hay que
  protegerlo con `Build.VERSION.SDK_INT` o usar `MediaControllerCompat` de `androidx.media`,
  que se permite añadir). No todos los reproductores soportan estos modos ni exponen su
  estado: si no se pueden aplicar o leer, atenuar el botón en vez de fallar.
- El icono play/pause cambia según el `PlaybackState`.

### Permiso
- En el primer arranque, si el acceso a notificaciones no está concedido, abrir
  `Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS`. No repetirlo en cada arranque
  (guardar en DataStore que ya se pidió) y dar una forma de volver a pedirlo.

### Visibilidad
- Si no hay sesión de media activa: **ocultar el widget por completo**.

---

## PASO 7 – AppWidgetHost genérico

- Un `AppWidgetHost` propio para poder fijar widgets oficiales de otras apps
  (ej. el de Poweramp) en el home.
- Flujo de bind:
  1. `host.allocateAppWidgetId()`.
  2. `AppWidgetManager.bindAppWidgetIdIfAllowed(id, provider)`.
  3. Si devuelve `false`: lanzar `AppWidgetManager.ACTION_APPWIDGET_BIND`
     (con `EXTRA_APPWIDGET_ID` y `EXTRA_APPWIDGET_PROVIDER`) y esperar el resultado.
     **No** se puede pedir `BIND_APPWIDGET` como permiso normal.
  4. Si el provider tiene actividad de configuración, lanzarla antes de mostrarlo.
  5. Mostrarlo con `host.createView(...)` dentro de un `AndroidView` en Compose.
- Picker simple con `getInstalledProviders()` accesible desde el modo de edición
  del home (long-press → "Add widget").
- `startListening()` al iniciar la pantalla y `stopListening()` al salir.
- Persistir los IDs de widgets en DataStore; al quitar uno, `deleteAppWidgetId`.
- Los widgets de terceros mantienen sus propios colores (excepción a la regla del color único).
