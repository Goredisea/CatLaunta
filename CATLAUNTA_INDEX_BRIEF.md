# CatLaunta: índice alfabético tipo Niagara (brief para OpenCode)

Este brief es autocontenido: incluye el diagnóstico, los valores medidos, el código y los criterios de aceptación. Los números salen de medir fotogramas de dos grabaciones de pantalla del mismo teléfono (1080×2363 px, tomado como 420 dpi = 2.625 px/dp, o sea 411×900 dp):

- **Video 1 = objetivo**: Niagara Launcher.
- **Video 2 = estado actual**: CatLaunta.

No hace falta ver los videos para implementarlo. La imagen `referencia_niagara_vs_actual.png` (ponla en `docs/reference/`) sirve de apoyo visual si el modelo acepta imágenes.

---

## 0. Prompt de arranque (pegar en OpenCode)

> Lee este brief completo, además de `AGENTS.md` y `docs/SPEC.md`. Tu tarea es hacer que el índice alfabético lateral de CatLaunta se vea y se comporte como el de Niagara, aplicando los cambios de las secciones 5, 6 y 7 sobre `SideRail.kt`, `HomeScreen.kt` y `build.gradle.kts`, con los valores medidos del brief. Sigue el protocolo de la sección 4, haz un commit por sección y no pidas confirmación entre pasos. Termina cuando pasen los checks de la sección 9 o estén marcados "no verificado en dispositivo". Si `AGENTS.md` contradice el estilo de código del brief, gana `AGENTS.md`. Si contradice un número medido, gana el brief.

---

## 1. Contexto y alcance

El índice lateral de CatLaunta ya existe (`WaveRail` en `SideRail.kt`, modo `SideRailMode.WAVE`) y la arquitectura es buena. Se conserva:

- Lectura del estado del dedo en `graphicsLayer`, sin recomposición al arrastrar.
- Catálogo único en el drawer con filas ocultas mediante `retainItemSpace`.
- FAB oculto mientras se arrastra.
- Háptico por letra.
- `systemGestureExclusion` en la franja táctil.
- Auto-ocultado del rail en el home.

Lo que se cambia es la **forma, el tamaño y la física** del índice, más tres ajustes del drawer.

| Prioridad | Contenido |
|---|---|
| **P0** | `SideRail.kt`: celda de 17 dp, curva en campana, burbuja, arrastre vertical de la columna |
| **P1** | `HomeScreen.kt`: scrim del drawer, posición de la cabecera del grupo, altura de fila |
| **P2** | Margen izquierdo de la lista, color del FAB |
| **Rendimiento** | `build.gradle.kts`: R8 y shrink en release, Baseline Profile |

**No tocar**: `CategoryRail` y el modo `CATEGORIES`, favoritos, widgets, widget de música, búsqueda, footer y gear del drawer, swipe-right para cerrar el drawer, `AppRow`, `PixelGlyphs.kt`.

---

## 2. Diagnóstico: por qué se ve distinto al de Niagara

| Diferencia observada | Dónde está en el código | Causa | Arreglo |
|---|---|---|---|
| Letras separadas ~32 dp; el índice ocupa el 77 % de la pantalla | `SideRail.kt`: `val cell = railSpan / entries.size` | La celda es el alto del rail ÷ N letras | Celda **fija de 17 dp**, columna anclada abajo |
| Curva casi recta, bulto de ~50 dp y estrecho | `basePullPx = 50.dp`, `extraCapPx`, `waveRadiusPx = 82.dp` | Gaussiana de radio fijo con empuje de 50–100 dp | Amplitud que depende de la X del dedo (hasta ~320 dp) y ancho `σ² = R·A` |
| Burbuja lejos de la curva | burbuja con `.offset(x = (-38).dp)` más su propio empuje | Su posición no depende del ápice de la curva | Burbuja a **33 dp a la izquierda del ápice** |
| Burbuja lavanda con glifo oscuro | `palette.pinkAccent`, `0xFFA89CE6`, tint `0xFF1A1B26` | Estilo propio | Azul `#0A508F`, glifo blanco |
| Letras grises y pequeñas | alpha 0.72/0.85, 10 sp, resaltado ×1.25 | Estilo propio | Alpha 1, 13 sp, sin escala mientras se arrastra |
| El índice no se desplaza verticalmente | `alphabetIndexAt` (proporcional a toda la altura) más `alphabetDriftAt` (joystick) | El dedo recorre ~32 dp por letra | Una letra por cada 17 dp de dedo; al pasar un extremo la columna entera sigue al dedo |
| Fondo del drawer muy oscuro | `HomeScreen.kt` → `DrawerPage`: `Color(0xFF0D1322).copy(alpha = 0.72f)` | Scrim fijo | **0.40** |
| Cabecera del grupo pegada arriba (8 % del alto) | `scrollToItem(target)` más `contentPadding top = statusTop + 8.dp` | La cabecera cae al borde superior | `scrollToItem(target, -offset)` para que caiga al **28,6 %** |
| Filas de ~28 dp en el drawer | `AppRow`: `iconSize + 2·appItemSpacingDp` (ajuste del usuario) | Valor por defecto | Subir el valor por defecto hasta que la fila mida 38 dp |

Ya coincide con Niagara y no se cambia: ★ abre el home, `#` agrupa lo que no es letra, el último slot (⚙) lleva al footer, solo se muestran las letras que tienen apps, el catálogo se aísla en el grupo activo mientras se arrastra, y al soltar las demás filas se funden sin mover la letra elegida.

---

## 3. Valores medidos (objetivo)

| Parámetro | Valor | Fracción |
|---|---|---|
| Celda por letra | **17 dp** | 1,89 % del alto |
| Centro de las letras en reposo | a **27 dp** del borde derecho de la pantalla (hoy 21) | 0,935 W |
| Letras | blanco, **alpha 1** también en reposo | n/a |
| Tamaño de letra | cap-height ≈ 10 dp, o sea ≈ **13 sp** en tu fuente (hoy 10 sp ≈ 7,5 dp) | n/a |
| Ápice de la curva | columna de letras a **75 dp a la izquierda del dedo** | 0,182 W |
| Amplitud `A` | `max(0, restX − apexX)`, con `apexX = max(fingerX − 75 dp, 61 dp de pantalla)` | n/a |
| Ancho de la campana | `σ² = R·A` con **R = 70 dp** | n/a |
| Burbuja | Ø **40 dp**, centro a **33 dp a la izquierda del ápice**, mínimo 28 dp del borde izquierdo de la pantalla, Y = Y del dedo | n/a |
| Color de la burbuja | `#0A508F`, glifo blanco (también ★ y ⚙) | n/a |
| Scrim del drawer | ≈ **0.40** con tu color `0xFF0D1322`. El p90 de luminancia del fondo baja al 68 % del home (hoy al 40 %) | n/a |
| Cabecera del grupo durante el arrastre | al **28,6 %** del alto (hoy 8,1 %): desplazamiento de **0,205·H** | 0,205 H |
| Fila del drawer | **38 dp** | 4,2 % H |

**Comportamiento vertical (clave)**:

- Los slots son estáticos y el dedo cambia de letra cada 17 dp.
- Si el dedo pasa de la primera o la última celda, **la columna entera es arrastrada** con él y se queda desplazada hasta soltar.
- Al soltar vuelve con un spring.

Sobre la curva: `σ² = R·A` significa curvatura constante en el ápice, de modo que el ancho de la campana crece con la raíz de la amplitud. Dos fotogramas distintos dan R ≈ 57–70 dp, y se usa 70. Si la campana queda estrecha, sube R; si queda ancha, bájalo.

---

## 4. Protocolo de trabajo

1. **Leer**: `AGENTS.md`, `docs/SPEC.md`, `gradle/libs.versions.toml`, `LauncherSettings` (defaults de `appItemSpacingDp` e `iconSizeDp`) y los cuatro archivos a modificar.
2. **Buscar usos de lo que se va a borrar**: `rg -n "alphabetIndexAt|alphabetDriftAt|inwardDistance" app/src`. Si algún test las usa, actualízalo.
3. **Baseline**: `./gradlew :app:testDebugUnitTest :app:lintDebug`. Guarda el resultado.
4. **P0** (sección 5) más sus tests (sección 8) → commit `rail: niagara geometry`.
5. **P1** (sección 6) → commit `drawer: scrim + header offset + row height`.
6. **Rendimiento** (sección 7) → commit `build: release minify`.
7. **Verificar** con la sección 9.

Reglas duras:

- **Sin dependencias runtime nuevas.**
- **Ningún estado del dedo se lee en composición.** Se lee en `graphicsLayer`, en `Modifier.offset { }` o dentro del gesto. Si arrastrar recompone `WaveRail`, está mal.
- No cambiar las firmas públicas de `SideRail` ni de `WaveRail`.

---

## 5. P0: cambios en `SideRail.kt`

Reemplaza todo desde `internal fun alphabetIndexAt` hasta el final de `WaveRail`. **No toques** `SideRail`, `CategoryRail`, `RAIL_HOME` ni `RAIL_END`.

Añade estos imports:

```kotlin
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
```

### 5.1 Constantes y funciones puras (testeables)

```kotlin
// Medidas de Niagara (dispositivo de referencia 411×900 dp). Ver brief §3.
private const val RAIL_CELL_DP = 17f
private const val GLYPH_EXTRA_LEFT_SHIFT_DP = 6f              // centra las letras a 27 dp del borde (hoy 21)
private const val GLYPH_CENTER_FROM_STRIP_END_DP = 21f        // 15 (mitad de la columna de 30 dp) + 6
private const val WAVE_FINGER_TO_APEX_DP = 75f
private const val WAVE_APEX_TO_BUBBLE_DP = 33f
private const val WAVE_RADIUS_DP = 70f                        // R: σ² = R·A
private const val BUBBLE_MIN_CENTER_X_DP = 28f
private const val BUBBLE_SIZE_DP = 40f
private val RailBubbleColor = Color(0xFF0A508F)

/** Slot bajo el dedo. El slot i cubre [top + i·cell, top + (i+1)·cell). */
internal fun railSlotAt(y: Float, top: Float, cell: Float, count: Int): Int {
    if (count <= 1 || cell <= 0f) return 0
    return Math.floor(((y - top) / cell).toDouble()).toInt().coerceIn(0, count - 1)
}

/**
 * Arrastre del índice: si el dedo pasa del primer o del último slot, la columna entera
 * lo sigue y se queda desplazada (no vuelve sola hasta soltar). Devuelve el nuevo shift.
 */
internal fun railShiftAt(y: Float, top: Float, cell: Float, count: Int, previous: Float): Float {
    val first = top + previous
    val last = first + count * cell
    return when {
        y < first -> previous + (y - first)
        y > last -> previous + (y - last)
        else -> previous
    }
}

/** Amplitud de la curva (px): cuánto se desplaza el ápice hacia la izquierda desde la X de reposo. */
internal fun railBendAmplitude(fingerX: Float, restX: Float, apexOffset: Float, apexMinX: Float): Float =
    (restX - maxOf(fingerX - apexOffset, apexMinX)).coerceAtLeast(0f)

/** Desplazamiento a la izquierda de un glifo a distancia vertical [distanceY] del dedo. */
internal fun railWavePull(distanceY: Float, amplitude: Float, radius: Float): Float {
    if (amplitude < 0.5f) return 0f
    val sigma2 = radius * amplitude
    return amplitude * exp(-(distanceY * distanceY) / (2f * sigma2))
}
```

### 5.2 Estado del arrastre

```kotlin
@Stable
private class ScrubState {
    var active by mutableStateOf(false)
    var fingerY by mutableFloatStateOf(0f)      // Y del dedo en el rail, acotada a [0, altura]
    var amp by mutableFloatStateOf(0f)          // amplitud de la curva en px
    var selectedIndex by mutableIntStateOf(0)
    var drift by mutableFloatStateOf(0f)        // desplazamiento vertical de la columna
    var frozenHeight = 0f                       // campo simple (no estado): altura del rail al tocar
    var stripLeftPx = 0f                        // campo simple: X de la franja en la ventana
}
```

### 5.3 `WaveRail`

Se conservan `pullAnim` (spring al entrar, tween de 120 ms al soltar) y el `drift` animado (snap mientras se arrastra, spring al soltar), porque ya funcionan.

```kotlin
@Composable
private fun WaveRail(
    letters: List<String>,
    selectedLetter: String?,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
    onScrubbingChanged: (Boolean) -> Unit = {},
    onScrubFinished: () -> Unit = {},
    includeEnd: Boolean = false,
) {
    val palette = LocalLauncherPalette.current
    val fonts = LocalLauncherFonts.current
    val entries = remember(letters, includeEnd) {
        buildList {
            addAll(listOf(RAIL_HOME, "#") + letters.filter { it != "#" }.distinct().sorted())
            if (includeEnd) add(RAIL_END)
        }
    }
    val currentOnSelect by rememberUpdatedState(onSelect)
    val currentOnScrubbingChanged by rememberUpdatedState(onScrubbingChanged)
    val currentOnScrubFinished by rememberUpdatedState(onScrubFinished)
    val haptics = LocalHapticFeedback.current
    val density = LocalDensity.current
    val scrub = remember { ScrubState() }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxHeight()
            .width(48.dp)
            .onGloballyPositioned { scrub.stripLeftPx = it.positionInWindow().x },
    ) {
        val railSpan = if (maxHeight.value.isFinite() && maxHeight > 1.dp) maxHeight else 480.dp
        val touchHeightPx = with(density) { railSpan.toPx() }
        val cell = minOf(RAIL_CELL_DP.dp, railSpan / entries.size)
        val cellPx = with(density) { cell.toPx() }
        val stripWidthPx = with(density) { 48.dp.toPx() }
        val restXPx = stripWidthPx - with(density) { GLYPH_CENTER_FROM_STRIP_END_DP.dp.toPx() }
        val apexOffsetPx = with(density) { WAVE_FINGER_TO_APEX_DP.dp.toPx() }
        val apexToBubblePx = with(density) { WAVE_APEX_TO_BUBBLE_DP.dp.toPx() }
        val apexMinWindowPx = with(density) { (BUBBLE_MIN_CENTER_X_DP + WAVE_APEX_TO_BUBBLE_DP).dp.toPx() }
        val waveRadiusPx = with(density) { WAVE_RADIUS_DP.dp.toPx() }
        val bubbleHalfPx = with(density) { (BUBBLE_SIZE_DP / 2f).dp.toPx() }

        val pullAnim = remember { Animatable(0f) }
        LaunchedEffect(scrub.active) {
            if (scrub.active) {
                pullAnim.animateTo(1f, spring(dampingRatio = 0.86f, stiffness = 700f))
            } else {
                pullAnim.animateTo(0f, tween(durationMillis = 120))
            }
        }
        val drift by animateFloatAsState(
            targetValue = if (scrub.active) scrub.drift else 0f,
            animationSpec = if (scrub.active) snap() else spring(dampingRatio = 0.8f, stiffness = 500f),
            label = "alphabetDrift",
        )

        // La altura del rail se CONGELA al tocar: al abrirse el drawer con la primera letra el rail
        // se encoge (por el FAB) y, si la columna se anclara a la altura viva, saltaría bajo el dedo.
        fun layoutHeight(): Float = if (scrub.active) scrub.frozenHeight else touchHeightPx
        fun restTop(): Float = layoutHeight() - entries.size * cellPx

        // Glifos. Todo el estado del dedo se lee en graphicsLayer (fase de dibujo): arrastrar no recompone.
        Column(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .offset(x = (-GLYPH_EXTRA_LEFT_SHIFT_DP).dp)
                .width(30.dp)
                .graphicsLayer { translationY = restTop() + drift },
        ) {
            entries.forEachIndexed { index, entry ->
                // El resaltado solo existe en reposo; durante el arrastre todas las letras son iguales (Niagara).
                val highlighted = !scrub.active && entry == (selectedLetter ?: RAIL_HOME)
                Box(
                    modifier = Modifier
                        .size(width = 30.dp, height = cell)
                        .graphicsLayer {
                            val centerY = restTop() + drift + (index + 0.5f) * cellPx
                            translationX = -railWavePull(
                                distanceY = centerY - scrub.fingerY,
                                amplitude = scrub.amp * pullAnim.value,
                                radius = waveRadiusPx,
                            )
                            val scale = if (highlighted) 1.25f else 1f
                            scaleX = scale
                            scaleY = scale
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    when (entry) {
                        RAIL_END -> GearGlyphIcon(tint = palette.text, modifier = Modifier.size(12.dp))
                        RAIL_HOME -> StarOutlineGlyph(tint = palette.text, modifier = Modifier.size(12.dp))
                        else -> Text(
                            text = entry,
                            color = palette.text,                 // alpha 1 también en reposo (hoy 0.72)
                            fontFamily = fonts.body,
                            fontSize = 13.sp,                     // hoy 10 sp
                            lineHeight = 14.sp,
                            fontWeight = if (highlighted) FontWeight.Bold else FontWeight.Medium,
                            style = TextStyle(shadow = LocalLauncherShadow.current),
                        )
                    }
                }
            }
        }

        // Burbuja: centro = ápice − 33 dp, Y = Y del dedo. Aparece y se desvanece con la curva.
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .size(BUBBLE_SIZE_DP.dp)
                .graphicsLayer {
                    val p = pullAnim.value.coerceIn(0f, 1f)
                    val centerX = restXPx - scrub.amp * p - apexToBubblePx * p
                    translationX = centerX - (stripWidthPx - bubbleHalfPx)
                    translationY = scrub.fingerY - bubbleHalfPx
                    alpha = p
                    val s = 0.85f + p * 0.15f
                    scaleX = s
                    scaleY = s
                }
                .background(RailBubbleColor, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            val key = entries[scrub.selectedIndex.coerceIn(0, entries.lastIndex)]
            when (key) {
                RAIL_END -> GearGlyphIcon(tint = Color.White, modifier = Modifier.size(22.dp))
                RAIL_HOME -> StarOutlineGlyph(tint = Color.White, modifier = Modifier.size(22.dp))
                else -> Text(
                    text = key,
                    color = Color.White,
                    fontFamily = fonts.body,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    style = TextStyle(shadow = LocalLauncherShadow.current),
                )
            }
        }

        // Valores vivos para el gesto. La clave de pointerInput debe seguir siendo Unit: si cambiara
        // a mitad del gesto (el rail se encoge al abrir el drawer) se cancelaría el arrastre.
        val currentEntries by rememberUpdatedState(entries)
        val currentCellPx by rememberUpdatedState(cellPx)
        val currentTouchHeightPx by rememberUpdatedState(touchHeightPx)

        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .fillMaxHeight()
                .width(48.dp)
                .systemGestureExclusion()
                .pointerInput(Unit) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        var lastIndex = -1
                        var scrubbingNotified = false
                        scrub.frozenHeight = currentTouchHeightPx
                        scrub.drift = drift
                        scrub.active = true
                        try {
                            var change = down
                            while (true) {
                                if (!change.pressed) {
                                    change.consume()
                                    break
                                }
                                val n = currentEntries.size
                                val cellNow = currentCellPx
                                val h = scrub.frozenHeight
                                val top = h - n * cellNow
                                val y = change.position.y.coerceIn(0f, h)

                                scrub.drift = railShiftAt(y, top, cellNow, n, scrub.drift)
                                scrub.fingerY = y
                                scrub.amp = railBendAmplitude(
                                    fingerX = change.position.x,
                                    restX = restXPx,
                                    apexOffset = apexOffsetPx,
                                    apexMinX = apexMinWindowPx - scrub.stripLeftPx,
                                )
                                val index = railSlotAt(y, top + scrub.drift, cellNow, n)
                                if (index != lastIndex) {
                                    lastIndex = index
                                    scrub.selectedIndex = index
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    currentOnSelect(currentEntries[index])
                                    if (!scrubbingNotified) {
                                        scrubbingNotified = true
                                        currentOnScrubbingChanged(true)
                                    }
                                }
                                change.consume()
                                val next = awaitPointerEvent().changes
                                    .firstOrNull { it.id == down.id } ?: break
                                change = next
                            }
                        } finally {
                            scrub.active = false
                            currentOnScrubbingChanged(false)
                            currentOnScrubFinished()
                        }
                    }
                },
        )
    }
}
```

Notas para el agente:

- `scrub.inwardDistance` desaparece y lo sustituye `scrub.amp`. Borra todas las referencias.
- `stripLeftPx` y `frozenHeight` son campos simples a propósito. Se leen solo en el gesto y en `graphicsLayer`, no necesitan observarse.
- `restTop()`, `layoutHeight()` y `drift` se leen dentro de lambdas de `graphicsLayer`, así que arrastrar sigue sin recomponer `WaveRail`. La recomposición solo ocurre al cambiar de letra, como hoy.
- Si el compilador se queja de las funciones locales dentro del `BoxWithConstraints`, conviértelas en `val restTop: () -> Float = { ... }`.

---

## 6. P1: cambios en `HomeScreen.kt`

### 6.1 Scrim del drawer (`DrawerPage`, línea ~886)

```kotlin
// ANTES
.background(Color(0xFF0D1322).copy(alpha = 0.72f)),
// DESPUÉS
.background(Color(0xFF0D1322).copy(alpha = DRAWER_SCRIM_ALPHA)),
```

A nivel de archivo: `private const val DRAWER_SCRIM_ALPHA = 0.40f`.

El degradado superior (`0.9f` → transparente, 80 dp) se deja igual: Niagara también desvanece las filas bajo la barra de estado.

### 6.2 Cabecera del grupo al 28,6 % mientras se arrastra

Junto a `val sectionHighlightThreshold = ...` (ahí ya existe `val density = LocalDensity.current`), añade:

```kotlin
// Niagara coloca la cabecera del grupo activo al 28,6 % del alto; hoy cae al 8,1 %.
// Un scrollOffset negativo deja ese hueco por encima de la cabecera. Las filas de arriba siguen
// ocultas (retainItemSpace) y al soltar se funden justo ahí ("la letra activa no se mueve").
val scrubHeaderOffsetPx = with(density) {
    (LocalConfiguration.current.screenHeightDp * 0.205f).dp.roundToPx()
}
```

Import: `androidx.compose.ui.platform.LocalConfiguration`.

Cambios en `jumpToDrawer` y `onRailLetter`:

```kotlin
// ANTES
fun jumpToDrawer(sectionKey: String) { ... drawerListState.scrollToItem(target) ... }
// DESPUÉS
fun jumpToDrawer(sectionKey: String, scrollOffsetPx: Int = 0) { ... drawerListState.scrollToItem(target, scrollOffsetPx) ... }

// en onRailLetter:
// ANTES
jumpToDrawer(key)
// DESPUÉS
jumpToDrawer(key, -scrubHeaderOffsetPx)
```

`onSelectCategory` sigue llamando a `jumpToDrawer("cat:...")` sin offset (modo categorías, sin cambios).

Comportamiento esperado:

- Para el primer grupo (índice 0) el offset negativo se recorta y la cabecera queda arriba, como en Niagara.
- Para los últimos grupos, el tope natural del final de la lista deja la cabecera más abajo (por eso "W" aparece más abajo en el video). Tu app ya se comporta así.
- **Verificar en dispositivo** que `scrollToItem` con offset negativo funciona así. Si no, el fallback es dejar el offset en 0 (la cabecera queda al 8 %, aceptable).

### 6.3 Altura de fila del drawer (ajuste, no código)

Niagara usa **38 dp** por fila; en tu drawer salen ≈ 28 dp porque `AppRow` mide `iconSize + 2·verticalPadding` con los valores de `LauncherSettings`. Sube el valor por defecto de `appItemSpacingDp` hasta que `iconSizeDp + 2·appItemSpacingDp ≈ 38`. Es un valor por defecto, así que respeta lo que cada usuario ya haya elegido.

### 6.4 P2 (opcional): margen izquierdo

En los fotogramas, el icono de Niagara está a ≈ 53 dp del borde y el tuyo a ≈ 31 dp (el texto a ≈ 84 dp frente a ≈ 60 dp). `DrawerPage` usa `contentPadding start = 24.dp`; con ≈ 46 dp queda igual. El home tiene un desfase parecido. Es estético y no afecta al índice.

### 6.5 P2 (opcional): color del FAB

El video de Niagara usa un acento azul (`#0A508F`) en la burbuja y en el FAB. En este brief solo cambia la burbuja (`RailBubbleColor`). Tu FAB es lavanda `#A8B5E0` con icono oscuro. Si quieres paridad total, cambia el FAB a ese azul con icono blanco, o define un acento en `LauncherPalette` y úsalo en ambos sitios.

---

## 7. Rendimiento: `build.gradle.kts`

Tu `release` tiene `isMinifyEnabled = false`, y el README manda a compilar `assembleDebug`. En un launcher esto pesa más que cualquier micro-optimización: **Compose en debug va varias veces más lento**, y sin R8 el arranque en frío es peor.

```kotlin
buildTypes {
    release {
        isMinifyEnabled = true
        isShrinkResources = true
        signingConfig = signingConfigs.getByName("debug")   // uso personal: firma con la keystore de debug
        proguardFiles(
            getDefaultProguardFile("proguard-android-optimize.txt"),
            "proguard-rules.pro",
        )
    }
}
```

Después de activarlo, **prueba la APK release** con notificaciones (previews), widget de música (`androidx.media`), apertura de la app de reloj y calendario, y los ajustes (DataStore). Si algo se rompe, añade la regla `-keep` mínima en `proguard-rules.pro` para esa clase.

Siguientes pasos, en orden de impacto:

1. **Instalar siempre `assembleRelease`**, no debug. Actualiza el README.
2. **Baseline Profile**: añade `androidx.profileinstaller` y un módulo `baselineprofile` con la plantilla de Android Studio ("Baseline Profile Generator"). Es la mejora más grande para el arranque en frío de un launcher.
3. Con los reportes de métricas del compilador de Compose, comprueba que `HomeScreen` y `DrawerPage` se pueden saltar al recomponer. Tienen listas largas de parámetros y dependen de que `LauncherSettings` sea estable.

---

## 8. Tests (JUnit 4, ya existe `testImplementation(libs.junit)`)

Archivo `app/src/test/java/com/catlaunta/ui/components/SideRailGeometryTest.kt`. Todos los valores van en dp (las funciones son agnósticas a la unidad mientras R y las demás medidas usen la misma). Los vectores salen de fotogramas de referencia:

```kotlin
package com.catlaunta.ui.components

import org.junit.Assert.assertEquals
import org.junit.Test

class SideRailGeometryTest {
    private val cell = 17f
    private val n = 24
    private val top = 308f           // 716 dp de rail − 24·17

    @Test fun slot_mapping_moves_one_letter_per_17dp() {
        assertEquals(0, railSlotAt(top + 1f, top, cell, n))
        assertEquals(1, railSlotAt(top + 17f + 1f, top, cell, n))
        assertEquals(23, railSlotAt(top + 23 * cell + 1f, top, cell, n))
        assertEquals(23, railSlotAt(10_000f, top, cell, n))     // clamp
        assertEquals(0, railSlotAt(-10_000f, top, cell, n))
    }

    @Test fun overshoot_drags_the_column_and_it_stays() {
        val s = railShiftAt(y = 10f, top = top, cell = cell, count = n, previous = 0f)
        assertEquals(-298f, s, 0.01f)                           // la primera celda queda bajo el dedo
        assertEquals(s, railShiftAt(200f, top, cell, n, s), 0.001f)   // volver al medio no lo mueve
        val s2 = railShiftAt(y = 716f + 20f, top = top, cell = cell, count = n, previous = 0f)
        assertEquals(20f, s2, 0.01f)
    }

    // Dedo cerca del borde derecho (fotograma de referencia 1)
    @Test fun bend_finger_near_edge() {
        val amp = railBendAmplitude(fingerX = 23f, restX = 27f, apexOffset = 75f, apexMinX = -296f)
        assertEquals(79f, amp, 1f)
        assertEquals(amp, railWavePull(0f, amp, 70f), 0.01f)
        assertEquals(52f, railWavePull(68f, amp, 70f), 3f)
        assertEquals(0f, railWavePull(400f, amp, 70f), 0.5f)
    }

    // Dedo a la izquierda, curva muy abierta (fotograma de referencia 2)
    @Test fun bend_finger_far_left() {
        val amp = railBendAmplitude(fingerX = -227f, restX = 27f, apexOffset = 75f, apexMinX = -296f)
        assertEquals(323f, amp, 1f)
        assertEquals(130f, railWavePull(203f, amp, 70f), 5f)
    }

    @Test fun no_bend_when_finger_is_right_of_rest() {
        assertEquals(0f, railBendAmplitude(fingerX = 200f, restX = 27f, apexOffset = 75f, apexMinX = -296f), 0.001f)
        assertEquals(0f, railWavePull(0f, 0f, 70f), 0.001f)
    }
}
```

---

## 9. Verificación y criterios de aceptación

Comandos:

```bash
./gradlew :app:testDebugUnitTest :app:lintDebug :app:assembleRelease
adb install -r app/build/outputs/apk/release/app-release.apk
adb shell settings put system show_touches 1                    # punto táctil, como en los videos
adb shell input swipe 1040 900 1040 1900 600                    # arrastre a lo largo del borde derecho
adb shell dumpsys gfxinfo com.catlaunta reset                   # luego 10 swipes y:
adb shell dumpsys gfxinfo com.catlaunta | grep -A5 "Janky"
adb exec-out screencap -p > shot.png
```

Si el agente no tiene SDK ni dispositivo, debe pasar los tests unitarios y declarar "no verificado en dispositivo".

Criterios de aceptación:

- [ ] `testDebugUnitTest` pasa, con los tests de la sección 8.
- [ ] En el drawer en reposo, las letras miden 17 dp por letra, son blancas y opacas (alpha 1, 13 sp), y la última (⚙) queda a ≈ 84 % del alto con el FAB visible (el caso del video). Sin FAB queda más abajo, porque el rail termina más abajo.
- [ ] Al arrastrar, las letras forman una campana suave. El ápice queda ≈ 75 dp a la izquierda del dedo y la burbuja ≈ 33 dp más a la izquierda, con tope de 28 dp al borde de pantalla.
- [ ] Burbuja azul `#0A508F` con glifo blanco, también para ★ y ⚙.
- [ ] El dedo cambia de letra cada ≈ 17 dp (hoy ≈ 32 dp).
- [ ] Al pasar de ★ o ⚙ la columna entera sigue al dedo y **no vuelve hasta soltar**. Al soltar regresa con spring.
- [ ] Al abrir el drawer con la primera letra desde el home, la columna **no salta** bajo el dedo (la altura se congela).
- [ ] El fondo del drawer se ve claramente (scrim 0.40, no casi negro).
- [ ] Al arrastrar a un grupo intermedio, su cabecera queda cerca del 28 % del alto. Al soltar, las filas ocultas se funden en su sitio y la letra no se mueve.
- [ ] Sin cambios en: FAB oculto al arrastrar, háptico por letra, `systemGestureExclusion`, modo `CATEGORIES`, auto-ocultado del rail en el home, footer/gear, swipe-right para cerrar el drawer.
- [ ] Ningún cambio provoca recomposición de `WaveRail` por movimiento del dedo (solo al cambiar de letra).
- [ ] Jank ≤ 5 % de frames en 10 swipes con la APK release.
- [ ] La APK release con minify activo funciona (notificaciones, música, ajustes).

Entregable final del agente: resumen con archivos tocados, resultado de `testDebugUnitTest` y `lintDebug`, resultado de `gfxinfo` (o "no verificado en dispositivo") y cualquier valor recalibrado, indicando cuál y por qué.

---

## 10. Límites de la medición

- Todo sale de fotogramas de grabaciones a 1–2 fps, con ±5 % de precisión (hasta ±15 dp en los extremos de la curva).
- No medible en video: tiempos exactos de los springs (se conservan los actuales), tamaño exacto de la fuente (ajusta `13.sp` hasta que la mayúscula mida ≈ 10 dp), tamaño del glifo de ★/⚙ (12 dp es estimación) y tamaño de la letra de la burbuja (se deja en 15 sp).
- Se asumió 420 dpi. Si tu teléfono es otro, las fracciones de la sección 3 son la referencia.
- Con otro número de letras se asume anclaje inferior fijo. Es lo más probable, pero no está confirmado.
- El offset negativo de `scrollToItem` (sección 6.2) se verifica en dispositivo.
- `LocalConfiguration.screenHeightDp` puede excluir las barras del sistema, así que la cabecera puede quedar ±3 % del alto respecto al objetivo. Es aceptable.
