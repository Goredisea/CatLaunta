# CatLaunta

Launcher de Android (Kotlin + Jetpack Compose, minSdk 26, paquete `com.catlaunta`)
estilo Niagara Launcher, pero con **categorías** en lugar del índice alfabético A–Z.

- Fondo transparente: se ve el wallpaper del sistema. Color único crema `#EFE5C3`.
- Toda la UI usa la fuente pixel VT323 (`res/font/vt323.ttf`).
- Reloj con fecha en inglés y porcentaje de batería en vivo.
- Apps agrupadas por categoría (arte lateral derecho con las 6 categorías),
  favoritos editables (máx. 8), iconos monocromos outline.
- Widget de música transparente vía `NotificationListenerService` + sesiones de media.
- Widgets de terceros vía `AppWidgetHost` (flujo de bind estándar de Android).

La especificación completa, por pasos, está en [`docs/SPEC.md`](docs/SPEC.md).

## Probar en el celular

1. Descarga el APK de la última release: <https://github.com/Goredisea/CatLaunta/releases>
2. Instálalo (permite orígenes desconocidos si Android lo pide).
3. Pulsa **Home** y elige **CatLaunta** (o en *Aplicaciones predeterminadas → App de inicio*).
4. En el primer arranque pide acceso a notificaciones para el widget de música
   (puede volver a pedirse desde el modo de edición: long-press en el home).

Compilar desde el código:

```bash
./gradlew assembleDebug testDebugUnitTest
# APK: app/build/outputs/apk/debug/app-debug.apk
```

## Gestos

- **Swipe a la izquierda** en el home → lista completa de apps.
- **Long-press** en el home → editar favoritos y widgets.
- **Long-press** en una app de la lista → cambiar su categoría (se guarda).
- Botón **Atrás** → vuelve al home.
