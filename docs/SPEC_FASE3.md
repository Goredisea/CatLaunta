# CatLaunta – Fase 3: experiencia tipo Niagara

Los pasos 1–7 de `docs/SPEC.md` ya están implementados. Esta fase **reemplaza** partes
del Paso 3 (lista completa apilada por secciones, swipe a la izquierda desde el home)
y añade categorías por páginas, búsqueda, gestos, ajustes e introducción.
**Si hay conflicto con `SPEC.md`, gana este archivo.**

Los pasos de esta fase se numeran 8–14 y se hacen en orden.

## Referencia visual

La captura original: reloj pixel arriba a la izquierda, widget de música, lista
vertical de favoritos (icono outline + label pixel), todo en crema sobre el wallpaper.
**El home no cambia de aspecto.** Por defecto no se añade ningún botón, barra ni icono
visible al home: todo lo nuevo (rail, búsqueda, menús) aparece solo cuando se invoca con un gesto.

## Qué se copia de Niagara (y qué no)

Se copia:
- Rail en el borde de la pantalla. Deslizar sobre él abre la lista de apps y navega por ella.
  En Niagara es el scroller alfabético; aquí es el **category rail**.
- Búsqueda de apps en vivo, abierta con un swipe (por defecto hacia abajo), con gestos configurables.
- Popup de acciones sobre un favorito.
- Búsqueda web como fila extra (DuckDuckGo o Google).
- Ajustes propios, app lanzable desde el menú de apps de otros launchers, e introducción inicial.

No se copia: icon packs, carpetas, respuestas a notificaciones, versión de pago.

## Principios

- Una mano: lo interactivo en la zona del pulgar; el rail puede ir a la izquierda o a la derecha.
- Todo configurable en ajustes; los valores por defecto están indicados en cada paso.
- Textos de UI en inglés, en `strings.xml`. Todo en fuente pixel.
- Paleta: crema `#EFE5C3` sobre transparente. Excepciones permitidas:
  - Scrim negro translúcido (alfa ~0.55, ajustable) detrás del drawer y de la búsqueda, para legibilidad.
  - Fondo sólido oscuro `#0D0D0D` en `SettingsActivity` y en la introducción (ahí no hay wallpaper detrás).
- Sin cards ni elevación. Filas separadas por una línea fina crema con alfa bajo.

## Modelo de navegación (MainActivity, único Activity del home)

Estado en el ViewModel (`StateFlow`):
`Home`, `Drawer(category)`, `Search(origin)`, más overlays: `HomeMenu`, `EditFavorites`.

Botón Atrás:
- `Search` → vuelve a su origen (`Home` o `Drawer`).
- `Drawer` → `Home`.
- Overlay → se cierra.
- `Home` → no hace nada (un launcher no sale).

`onNewIntent` con `CATEGORY_HOME` (el usuario pulsa Home estando dentro): cerrar todo y volver a `Home`.
Transiciones ≤ 200 ms, suaves, desactivables en ajustes.

---

## PASO 8 – Fundaciones: ajustes persistentes, SettingsActivity lanzable, menú del home

- `LauncherSettings` (data class) + `SettingsRepository` sobre DataStore (Preferences),
  con `Flow<LauncherSettings>`. **Una sola instancia de DataStore por archivo** (delegate a nivel
  superior), compartida por `MainActivity` y `SettingsActivity`. Tabla de claves y defaults:

  | Clave | Default |
  |---|---|
  | `maxFavorites` | 8 (rango 3–8) |
  | `showClock` / `showDate` / `showBattery` / `showMusicWidget` | true |
  | `clock24h` | true |
  | `railSide` | RIGHT (RIGHT / LEFT) |
  | `edgeSlideEnabled` | true |
  | `defaultCategory` | LAST_USED (o una categoría fija); se persiste como String |
  | `lastUsedCategory` | — (sin valor: primera categoría con apps) |
  | `showEmptyCategories` | true (atenuadas) |
  | `gestureSwipeUp` | APP_LIST (String) |
  | `gestureSwipeDown` | SEARCH (String) |
  | `gestureDoubleTap` | NONE (String) |
  | `haptics` | true |
  | `animations` | true |
  | `scrimAlpha` | 0.55 |
  | `fontScale` | MEDIUM |
  | `colorPreset` | CREAM |
  | `webSearchProvider` | DUCKDUCKGO (DUCKDUCKGO / GOOGLE / OFF) |
  | `searchContacts` | false |
  | `autoOpenSingleResult` | false |
  | `hiddenApps` | vacío (set de packageName) |
  | `onboardingDone` | false |

  Formato en DataStore: `gestureSwipeUp`, `gestureSwipeDown`, `gestureDoubleTap` y
  `defaultCategory` se persisten como **String** (nombre del enum); un valor
  desconocido o corrupto vuelve al default de su clave. `lastUsedCategory` guarda
  la última categoría usada en el drawer, también como String; si no tiene valor,
  la categoría inicial es la primera categoría con apps.

- `SettingsActivity` (Compose, tema propio) con `intent-filter` `MAIN` + `LAUNCHER`,
  `exported="true"`, label "CatLaunta". **No** es HOME. Es la "app" que aparece en el menú de apps
  de otros launchers y en Ajustes del sistema. En este paso muestra una pantalla provisional con el
  estado "default launcher / not default" y un botón "Set as default".
- Icono de la app: adaptive icon con foreground vectorial (silueta de gato en outline crema),
  fondo oscuro y capa `monochrome` (API 33+).
- Excluir `com.catlaunta` de las listas de apps (drawer, búsqueda, favoritos).
- Long-press en el home → menú pequeño (fuente pixel, sin card) con:
  `Edit favorites`, `Widgets`, `Wallpaper` (chooser de `ACTION_SET_WALLPAPER`) y `Settings`
  (lanza `SettingsActivity`).
- Implementar el estado de navegación y el manejo de Atrás descritos arriba (con la UI actual).

**Hecho cuando:** el icono de CatLaunta aparece en el menú de apps de otro launcher y abre
`SettingsActivity`; el long-press del home abre el menú; el estado de navegación y Atrás funcionan.

---

## PASO 9 – Drawer por categorías + category rail

Reemplaza la lista apilada con secciones del Paso 3.

### Página de categoría
- El drawer muestra **una sola categoría a la vez**. `LazyColumn` solo con las apps de la
  categoría activa, orden alfabético (`Collator`, sin distinguir mayúsculas).
- Header pequeño arriba: `CATEGORY NAME · N` (N = número de apps).
- Las categorías **no se mezclan**: no hay "All", no hay pager horizontal y no se cambia de
  categoría deslizando la lista hacia los lados. **Solo se cambia con el rail.**
- Se conserva el scroll de cada categoría mientras el drawer está abierto
  (un `LazyListState` por categoría); al cerrar el drawer se resetea.
- Categoría vacía: su icono sale atenuado en el rail y su página muestra `No apps here`.

### Category rail
- 6 iconos en columna, orden fijo: GAMES, UTILITIES, INTERNET, SYSTEM, MULTIMEDIA, OTHER.
- Vertical, pegado al borde (`railSide`), en la zona del pulgar (mitad inferior/central).
- Altura total del rail ≤ 200 dp (ver "Gotchas"). Franja táctil ancha (≥ 56 dp) aunque los iconos sean pequeños.
- Interacciones:
  1. **Tap** en un icono → selecciona esa categoría.
  2. **Scrub**: arrastrar el dedo a lo largo del rail mapea la posición Y del dedo a un índice de
     categoría de forma continua; la categoría cambia en vivo mientras el dedo se mueve, con un
     tick háptico ligero en cada cambio (si `haptics`). Al levantar el dedo se queda en esa categoría.
  3. Icono activo resaltado y ampliado, con un efecto "ola" suave (los vecinos se escalan menos),
     como el scroller de Niagara.
- Cambio de página: crossfade + leve desplazamiento vertical (≤ 150 ms); lista de la categoría nueva
  en su posición guardada.

### Abrir el drawer desde el home
- **Edge slide**: tocar y deslizar desde el borde del rail (franja de ~24 dp, sin icono visible en el home)
  hace que aparezca el rail y se abra el drawer **en la categoría que está bajo el dedo**; el scrub continúa
  sin levantar el dedo. Desactivable con `edgeSlideEnabled`.
- **Swipe up** (acción configurable en el Paso 11) → abre el drawer en `defaultCategory`.
- Se elimina el "swipe a la izquierda" del Paso 3.

### Dentro del drawer
- Tocar una app la lanza (igual que antes: `ACTION_MAIN` + `ComponentName` + `NEW_TASK | RESET_TASK_IF_NEEDED`).
- Long-press en una app → popup de acciones (Paso 11; mientras tanto, cambiar categoría).
- Icono de búsqueda pequeño abajo, en el lado opuesto al rail; tocarlo abre `Search(origin = Drawer)` (Paso 10).
- Atrás o tocar fuera de la lista → vuelve al home.

### Tests
- Función pura `railIndexForY(y, railTop, railHeight, itemCount)` con unit tests
  (extremos, límites entre iconos, valores fuera del rail).

**Hecho cuando:** desde el home puedo deslizar por el borde, el drawer se abre ya en la categoría
bajo el dedo, y puedo cambiar de categoría en vivo con el dedo sobre el rail y soltar para quedarme.
Las apps de otras categorías nunca aparecen en la página activa.

---

## PASO 10 – Búsqueda

### Apertura
- Swipe hacia abajo en el home (acción configurable) → `Search(origin = Home)`.
- Icono de búsqueda del drawer → `Search(origin = Drawer)`.
- El teclado se abre automáticamente (`FocusRequester` + IME). Opción para desactivarlo.

### Layout (una mano)
- El campo de texto va **abajo**, justo encima del teclado; los resultados crecen hacia arriba desde el campo.
- Scrim translúcido detrás. Sin cards. Fuente pixel, crema.

### Resultados
- Búsqueda en vivo mientras se escribe. Coincidencia sin distinguir mayúsculas ni acentos
  (`Normalizer` NFD y quitar diacríticos).
- Orden de relevancia:
  1. label igual a la consulta,
  2. label empieza por la consulta,
  3. alguna palabra del label empieza por la consulta,
  4. el label contiene la consulta,
  5. el `packageName` contiene la consulta (último).
  Desempate: favoritos primero, luego alfabético.
- Las apps ocultas no aparecen. `com.catlaunta` tampoco.
- Cada resultado muestra icono outline + label. Tocar lanza la app.
- Tecla Enter/Search del teclado → lanza el primer resultado.
- `autoOpenSingleResult` (default false): si solo hay un resultado, lo lanza solo.
- Última fila, si `webSearchProvider != OFF` y hay texto: `Search the web for "<texto>"`. Abre el navegador con
  una URL de búsqueda (DuckDuckGo o Google según ajuste). **Sin sugerencias web ni permiso INTERNET.**
- Sin resultados de apps: solo la fila de búsqueda web (o `No results` si está OFF).
- Atrás o vaciar y salir → vuelve a su origen.

### Tests
- `SearchRanker` (clase pura) con unit tests: cada nivel de relevancia, acentos, mayúsculas,
  desempates, apps ocultas.

**Hecho cuando:** deslizo hacia abajo, escribo "cam", veo la cámara arriba del campo, pulso Enter y se abre.

---

## PASO 11 – Gestos configurables, popup de apps y apps ocultas

### Gestos
- `enum GestureAction`: `SEARCH`, `APP_LIST`, `NOTIFICATIONS`, `OPEN_APP(packageName)`, `NONE`.
- Slots configurables en ajustes: **swipe up** (default `APP_LIST`), **swipe down** (default `SEARCH`),
  **double tap** (default `NONE`).
- Clasificación de gestos en una función pura `classifyGesture(dx, dy, velocity, thresholds)`
  con unit tests. Umbral de distancia ~64 dp y velocidad mínima.
- Ignorar gestos que empiecen en la zona de gestos del sistema (insets `systemGestures` abajo)
  y en la franja del edge slide.
- `NOTIFICATIONS`: mejor esfuerzo. Permiso `EXPAND_STATUS_BAR` + reflexión sobre `StatusBarManager`
  (API no pública). Si falla, no hace nada y los ajustes avisan "Not supported on this device".

### Popup de acciones de una app
Se abre con long-press (favoritos y drawer) o con swipe a la derecha sobre un favorito. Acciones:
- `Change category` (submenú con las 6 categorías + `Reset`),
- `Hide`,
- `Add to favorites` / `Remove from favorites`,
- `App info` (`ACTION_APPLICATION_DETAILS_SETTINGS`),
- `Uninstall` (`ACTION_DELETE`; requiere el permiso `REQUEST_DELETE_PACKAGES`).
Popup pequeño, fuente pixel, sin card (solo texto con línea fina).

### Apps ocultas
- Set de `packageName` en DataStore. Excluidas de favoritos, drawer y búsqueda.
- Se vuelven a mostrar desde Ajustes → Hidden apps.

**Hecho cuando:** cambio el gesto de swipe up a "Search" en ajustes y se refleja al instante en el home;
puedo ocultar una app desde el popup y desaparece de todas partes.

---

## PASO 12 – Pantalla de ajustes completa (`SettingsActivity`)

Filas de lista (etiqueta a la izquierda, valor a la derecha), agrupadas con headers pequeños.
Todo lee y escribe en `SettingsRepository`; el home reacciona por `Flow`.

- **General:** estado de launcher por defecto (con botón "Set as default"), `Replay intro`, `About` (versión).
- **Home:** `Favorites` (selector/orden de favoritos), `Max favorites` (3–8), mostrar reloj, mostrar fecha,
  mostrar batería, reloj 24 h / 12 h, `Music widget` (on/off + estado del acceso a notificaciones y botón para concederlo),
  `Widgets` (gestión del AppWidgetHost).
- **Categories:** `Rail side` (right/left), `Edge slide` (on/off), `Default category`
  (last used / una fija), `Show empty categories`, `Hidden apps`, `Reset manual categories`.
- **Gestures:** swipe up, swipe down, double tap (selector de `GestureAction`; con `OPEN_APP` abre un selector de app),
  `Haptics`.
- **Search:** `Web search` (DuckDuckGo / Google / Off), `Auto-open single result`, `Open keyboard automatically`.
  (`Search contacts` llega en el Paso 14.)
- **Appearance:** `Text color` (presets: Cream por defecto, White, Amber, Green; todo sale de un único token de color),
  `Font size` (S / M / L), `Animations` (on/off; útil en pantallas de bajo refresco), `Dim level` (scrim).

**Hecho cuando:** cada ajuste cambia el comportamiento del home sin reiniciar la app.

---

## PASO 13 – Introducción + launcher por defecto

### Cuándo se muestra
- La primera vez que se abre `SettingsActivity` (si `onboardingDone == false`).
- Si `MainActivity` arranca como home y `onboardingDone == false`, abre antes la introducción.
- Siempre se puede saltar (`Skip`) y repetir desde Ajustes → General → `Replay intro`.

### Pantallas (`HorizontalPager` con indicador de puntos, ~30 s en total)
1. **Welcome:** qué es CatLaunta (home minimal, apps por categoría) con el gato en pixel art.
2. **Favorites:** elegir los favoritos (checklist, máx. según `maxFavorites`).
3. **Categories:** animación en bucle de un dedo deslizando por el rail.
4. **Search & gestures:** swipe down = search, swipe up = app list, long-press = menu.
5. **Music widget (opcional):** botón para conceder el acceso a notificaciones, o `Skip`.
6. **Make it your home:** botón `Set as default`.

### Launcher por defecto
- Android 10+ (API 29+): `RoleManager.createRequestRoleIntent(RoleManager.ROLE_HOME)` con `ActivityResultContracts.StartActivityForResult`.
- Fallback: `Settings.ACTION_HOME_SETTINGS`; si no existe, lanzar un intent `MAIN` + `HOME` para que salga el selector.
- Comprobar si ya es el predeterminado con `resolveActivity(HOME, MATCH_DEFAULT_ONLY)` y comparar `packageName`.
  Si lo es, el botón cambia a `Done`.
- Al terminar: `onboardingDone = true` y, si es el launcher por defecto, abrir el home.

**Hecho cuando:** instalo la app en limpio, abro el icono de CatLaunta, paso la intro, la fijo como launcher
por defecto, pulso Home y aparece mi home.

---

## PASO 14 – Opcionales (solo si se piden)

- `Search contacts`: permiso `READ_CONTACTS` en tiempo de ejecución al activarlo; resultados de contactos
  tras los de apps.
- **Quick button** (estilo "Niagara button"): botón discreto abajo, desactivado por defecto; tap = acción
  configurable (default Search), swipe up = otra acción configurable.
- **Backup / restore** de ajustes, favoritos, categorías manuales y apps ocultas en un JSON (Storage Access Framework).
- Atajos de apps (`LauncherApps.getShortcuts`) en el popup de acciones.

---

## Gotchas de esta fase

- **Gesto Atrás del sistema vs borde:** en navegación por gestos, deslizar desde el borde dispara Atrás.
  Aplicar `Modifier.systemGestureExclusion()` a la franja del rail/edge slide (API 29+). El sistema limita
  la exclusión a **200 dp de alto por borde**, por eso el rail mide ≤ 200 dp. Con `edgeSlideEnabled = false`
  no se capta nada en el borde (hay usuarios de Niagara que piden poder desactivarlo por toques accidentales).
- **Swipe up vs gesto Home del sistema:** ignorar los toques que empiezan dentro de los insets de gestos del sistema.
- **Teclado:** `windowSoftInputMode="adjustResize"` con ventana transparente y `imePadding()` en el campo de búsqueda.
- **DataStore:** una sola instancia por archivo; si se declara dos veces, la app crashea.
- **Orden y búsqueda:** usar `Collator` y `Normalizer`; no comparar con `lowercase()` a pelo.
- **Fondo de SettingsActivity:** wallpaper no visible; usar el fondo oscuro sólido definido arriba.
- **Pruebas unitarias (JVM, sin Android):** `railIndexForY`, `SearchRanker`, `classifyGesture`, valores por defecto de `LauncherSettings`.
