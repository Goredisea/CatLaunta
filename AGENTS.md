# CatLaunta

Launcher de Android (Kotlin + Jetpack Compose, minSdk 26, paquete `com.catlaunta`)
estilo Niagara Launcher, pero con categorías en lugar del índice alfabético A–Z.

La especificación completa está en `docs/SPEC.md`, dividida en 7 pasos.
Si algo de este archivo contradice la spec, gana `docs/SPEC.md`.

## Reglas de trabajo

- Trabaja SOLO en el paso que te pida. No adelantes funciones de pasos posteriores.
- Al empezar un paso nuevo, primero propón el plan de archivos (qué creas y qué
  modificas) y las decisiones dudosas. Espera mi OK antes de escribir código.
- Al terminar un paso ejecuta `./gradlew assembleDebug testDebugUnitTest`.
  No digas "listo" si no compila o si fallan los tests: corrige y repite.
- Termina cada paso con un resumen corto de qué debo probar a mano en el
  emulador o dispositivo (no puedes ver la pantalla).
- No inventes APIs de Android. Si dudas de una firma, de su nivel de API mínimo
  o de si existe, dilo explícitamente en vez de adivinar.
- No añadas librerías de terceros sin preguntarme. Permitidas sin preguntar:
  Compose BOM, androidx lifecycle/viewmodel, DataStore, JUnit y kotlinx-coroutines-test.
- No hagas commits ni toques el historial de git; los commits los hago yo.
- No cambies la estructura de Gradle ni las versiones del proyecto base salvo
  que sea imprescindible, y avísame si lo haces.

## Arquitectura

- Paquetes: `data/`, `model/`, `ui/` (con `ui/theme` y `ui/components`).
- MVVM: ViewModel + `StateFlow`. Composables lo más stateless posible.
- Nada de inyección de dependencias con frameworks (sin Hilt/Koin); inyección manual.
- Los strings de la UI van en `strings.xml` y están en INGLÉS.

## Estética (aplica a toda la UI)

- Un único color: crema `#EFE5C3` sobre fondo transparente. El wallpaper del
  sistema se ve detrás de todo.
- Sin cards, sin elevación, sin sombras, sin fondos en labels.
- TODO el texto usa la fuente pixel del tema (archivo TTF en `res/font`).
- Iconos monocromos estilo outline (stroke, sin fill), tintados en crema.

## Gotchas de Android que debes respetar

- Fondo: el tema de la Activity usa `windowShowWallpaper=true` y ventana
  transparente. Compose no debe pintar un fondo opaco.
- Visibilidad de paquetes (API 30+): declarar `<queries>` con el intent
  `ACTION_MAIN` + `CATEGORY_LAUNCHER`.
- El receiver de `PACKAGE_ADDED/REMOVED/CHANGED` y el de `ACTION_BATTERY_CHANGED`
  se registran de forma dinámica en código (no en el manifest), con
  `<data scheme="package">` para los de paquetes.
- `AdaptiveIconDrawable.getMonochrome()` existe solo en API 33+: protégelo con
  `Build.VERSION.SDK_INT`.
- Música: `NotificationListenerService` declarado en el manifest con el permiso
  `BIND_NOTIFICATION_LISTENER_SERVICE`. Su `ComponentName` se pasa a
  `MediaSessionManager.getActiveSessions()`.
- Widgets de terceros: `BIND_APPWIDGET` NO se puede conceder a una app normal.
  Se usa `AppWidgetManager.bindAppWidgetIdIfAllowed()` y, si devuelve `false`,
  se lanza `AppWidgetManager.ACTION_APPWIDGET_BIND` para que el usuario acepte.
- Lanzar apps: `Intent(ACTION_MAIN)` + `ComponentName(package, activityName)` +
  flags `FLAG_ACTIVITY_NEW_TASK or FLAG_ACTIVITY_RESET_TASK_IF_NEEDED`.

## Pruebas

- La lógica pura (`CategoryResolver`, formateo de fecha, etc.) debe poder
  probarse con unit tests de JVM, sin depender de clases de Android.
- Las comprobaciones en pantalla las hago yo; tú me dices qué mirar.
