# CatLaunta

Un launcher minimalista para Android inspirado en [Niagara Launcher](https://niagaralauncher.app):
una sola lista vertical con reloj, favoritos y todas las apps ordenadas alfabéticamente,
más la "wave alphabet" en el borde derecho.

Este repositorio contiene el **primer hito: la interfaz**. La base de datos de apps,
favoritos, ajustes y el guardado en DataStore ya funcionan; las notificaciones,
widgets, carpetas y el calendario quedan para siguientes hitos.

## Qué incluye

- **Home en una sola página**
  - Reloj grande, fecha y batería (se actualizan en vivo).
  - Favoritos arriba, con iconos grandes y una pista cuando todavía no hay ninguno.
  - Todas las apps agrupadas por letra, con encabezados de sección.
  - Fondo transparente: se ve el wallpaper del sistema, con un degradado suave
    para que el texto se lea sobre cualquier fondo.
- **Wave alphabet (borde derecho)**
  - Letra activa que se acerca al dedo, burbuja de vista previa y háptica.
  - Toque o arrastre para saltar de sección; la estrella superior vuelve a favoritos.
  - La sección resaltada se sincroniza también al hacer scroll normal.
- **Búsqueda**
  - Se abre con el icono de lupa, desde el menú o deslizando hacia abajo cuando
    la lista está arriba del todo.
  - Filtra por nombre o paquete y autofocaliza el teclado.
- **Acciones de app**
  - Pulsación larga sobre cualquier app: abrir, añadir/quitar de favoritos,
    información, ocultar o desinstalar.
- **Editor de favoritos**
  - Añadir/quitar con la estrella y reordenar con flechas.
- **Ajustes**
  - Mostrar/ocultar reloj, fecha y batería; 12/24 h.
  - Tema oscuro o claro, iconos monocromos e intensidad del oscurecido del wallpaper.
  - Lista de apps ocultas con opción de restaurar.
  - Acceso a los ajustes de launcher predeterminado.
- **Integración con el sistema**
  - Declarado como `HOME` en el manifest (minSdk 26, targetSdk 35).
  - Recarga la lista cuando se instala, desinstala o cambia una app.
  - Iconos de apps renderizados y cacheados en memoria.

## Compilar

El proyecto usa JDK 17, AGP 8.7.3, Kotlin 2.0.21 y Compose BOM 2024.10.01.

```bash
export JAVA_HOME=/tmp/opencode/jdk-17.0.21.1+2
./gradlew assembleDebug
```

APK generado:

```
app/build/outputs/apk/debug/app-debug.apk
```

Instalar en un dispositivo/emulador conectado:

```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

Después, abre **CatLaunta** desde el cajón de apps y pulsa
**Set as default launcher** (o ve a Ajustes del sistema → Aplicaciones →
Aplicación de inicio).

## Estructura

```
app/src/main/java/com/catlaunta/
├── data/
│   ├── AppRepository.kt        # carga de apps, iconos en color o monocromos
│   ├── IconCache.kt            # rasterizado y caché LRU
│   ├── PackageChangedReceiver.kt
│   └── SettingsRepository.kt   # DataStore: favoritos, ocultas y ajustes
├── model/
│   ├── AppInfo.kt
│   └── LauncherSettings.kt
└── ui/
    ├── MainActivity.kt         # entrada HOME
    ├── LauncherViewModel.kt
    ├── LauncherScreen.kt       # scrim, navegación entre pantallas y sheets
    ├── HomeScreen.kt           # lista Niagara + favoritos + secciones
    ├── SearchOverlay.kt
    ├── FavoritesEditorScreen.kt
    ├── SettingsActivity.kt
    ├── SettingsScreen.kt
    ├── Clock.kt / ClockFormatter.kt
    ├── components/
    │   ├── AppRow.kt
    │   ├── WaveAlphabetRail.kt
    │   ├── AppActionSheet.kt
    │   ├── WidgetMenuSheet.kt
    │   └── DimSlider.kt
    └── theme/Theme.kt
```

## Referencias usadas

- `grace--launcher` (Galaxy-rio): geometría de la wave alphabet, filas y fade.
- `victoria-launcher` (adelmonte): estructura de home/lista y scrubber.
- `openLauncher` (bonfiglioalessio): filas, rail y hojas de acciones.
- Web oficial de Niagara Launcher para el comportamiento de producto.

## Siguientes pasos sugeridos

1. Notificaciones: listener, puntos por app y vista previa en la fila.
2. Widgets: `AppWidgetHost` y pilas de widgets.
3. Carpetas y pop-ups de apps.
4. Calendario/tiempo integrados en la cabecera.
5. Arrastrar y soltar favoritos y apps (además de las flechas actuales).
6. Iconos por app, packs de iconos y fuentes/reloj configurables.
