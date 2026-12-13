# UI_REFERENCE.md — Especificación Visual Exacta (Estilo Retro DAP / Niagara)

Este documento define las medidas, proporciones, tipografía, paleta de colores y distribución espacial extraídas de la referencia visual del dispositivo (DAP minimalista con botones físicos) para que todos los componentes de **CatLaunta** mantengan total fidelidad estética.

---

## 1. Paleta de Colores y Atmósfera
- **Fondo de pantalla (Home):** Transparente (`windowShowWallpaper = true`), dejando ver el wallpaper del sistema.
- **Capa de oscurecido (Scrim):**
  - En Home: `homeDim` con tope `0.08f` sobre el wallpaper (sin degradados artificiales).
  - En Drawer: `Color(0xFF0D1322).copy(alpha = 0.40f)` (`DRAWER_SCRIM_ALPHA`), más degradado superior de desvanecido (80.dp).
  - En Búsqueda: velo opaco `#0B0E17`; en Pop-ups según `palette.sheet`.
- **Color principal de texto e iconos (Preset por defecto):** Blanco puro `#F5F7FA` (`Pure White`).
- **Color secundario (artista / subtítulos / notificaciones en línea):** `#EFE5C3` con opacidad del `80%` (`Color(0xCCEFE5C3)`).
- **Sombra paralela de texto (activada por defecto):**
  - `Shadow(color = Color.Black.copy(alpha = 0.65f), offset = Offset(3f, 3f), blurRadius = 4f)`
  - Se aplica a reloj, fecha, título de canción, artista y nombres de aplicaciones.

---

## 2. Tipografía Retro-Pixel
- **Fuente de Reloj (8-bit gruesa):** `Press Start 2P` (`res/font/press_start_2p.ttf`).
  - Proporción cuadrada, espaciado amplio entre dígitos (`letterSpacing = 2.sp`).
- **Fuente de Interfaz, Listas y Reproductor:** `Pixelify Sans` (`res/font/pixelify_sans.ttf`) o `VT323` (`res/font/vt323.ttf`).
  - Debe mantener bordes nítidos de estilo pixel art pero con alta legibilidad en listas y nombres largos.
- **Soporte de fuentes externas:** El usuario puede importar cualquier archivo `.ttf` desde Ajustes (copiado internamente a `filesDir/fonts/`).

---

## 3. Estructura Espacial de la Pantalla Principal (`HomeScreen`)

Todo el contenido respeta `WindowInsets.safeDrawing` / `systemBars` para no solaparse jamás con la barra de estado superior ni con la barra de navegación inferior.

```text
+--------------------------------------------------+

| [Status Bar Inset]                               |
|                                                  |
|   10:55                         <-- Margen izq:  |
|   Mon, May 4 65%                    48.dp        |
|                                                  |
|         Slowburn                <-- Margen izq:  |
|         Cynthone, Sewerslvt -...    96.dp        |
|         ->  <<  >  >>  [=]      (Alineado con    |
|                                  texto de apps)  |
|                                                  |
|   (>)   Poweramp                <-- Icono 24.dp  |
|                                     en caja      |
|   (%)   Aves Libre                  24.dp +      |
|                                     24.dp gap    |
|   [ ]   Material Files                           |
|                                                  |
|   (G)   Droid-ify                                |
|                                                  |
|   [A]   Aurora Store                             |
|                                                  |
|   [O]   Camera                                   |
|                                                  |
|   (*)   Settings                                 |
|                                                  |
| [Navigation Bar Inset]                           |
+--------------------------------------------------+
```

### Medidas Exactas por Bloque (de arriba hacia abajo):

#### A. Bloque Superior: Reloj, Fecha y Batería (`Clock.kt`)
- **Margen superior:** `WindowInsets.statusBars` + `24.dp`.
- **Margen izquierdo:** `48.dp`.
- **Hora (`10:55`):**
  - Tamaño: `33.sp` / línea `39.sp` en estilo `PIXEL_8BIT` (dígitos ≈ 28 dp); `PIXEL_LEGIBLE` 44/50.sp y `MINIMAL` 54/60.sp se mantienen.
  - Formato: `24h` o `12h` según ajuste, con dos puntos (`:`) pixelados centrados.
- **Sublínea (`Mon, May 4 65%`):**
  - Separación respecto a la hora: `6.dp`.
  - Tamaño: `15.sp` – `16.sp`.
  - Contenido en una sola fila: `<Día corto>, <Mes corto> <Día> <Batería>%` (actualizado en vivo mediante `BroadcastReceiver` de `ACTION_BATTERY_CHANGED`).

#### B. Bloque Intermedio: Reproductor Multimedia Integrado
- **Visible solo cuando:** Existe una sesión multimedia activa o pausada recientemente en `MediaSessionManager`.
- **Estilo de contenedor:** Sin tarjeta (`Card`), sin bordes y sin fondo sólido; flota directamente sobre el wallpaper.
- **Separación superior respecto a la fecha:** `24.dp`.
- **Alineación horizontal:** el título de la canción queda alineado con la primera letra de los nombres de las aplicaciones (margen `48.dp` + caja de icono `24.dp` + gap `24.dp` = `96.dp`).
- **Elementos internos:**
  1. **Título de la pista (`Slowburn`):** `18.sp`, color `#EFE5C3`, `maxLines = 1`, `basicMarquee()`.
  2. **Artista y Álbum (`Cynthone, Sewerslvt - Draining Love Story...`):** `13.sp`, color `#EFE5C3` al `80%`, `maxLines = 1`, `basicMarquee()`, separación `2.dp`.
  3. **Fila de 5 controles pixel art:** Separación superior `10.dp`, iconos de `20.dp` x `20.dp` en color `#EFE5C3`, espaciados horizontalmente por `16.dp`:
     - Icono 1: Modo reproducción (Aleatorio / Repetir).
     - Icono 2: Pista anterior (`<<`).
     - Icono 3: Play / Pausa (`>` / `||`).
     - Icono 4: Pista siguiente (`>>`).
     - Icono 5: Cola de reproducción / Abrir app de música.

#### C. Bloque Inferior: Lista de Aplicaciones Favoritas (`AppRow.kt`)
- **Separación superior respecto al reproductor:** `28.dp` (o `36.dp` respecto al reloj si no hay música activa).
- **Margen izquierdo:** `48.dp` (home y drawer).
- **Margen derecho:** `52.dp` (reservado para el riel lateral invisible/táctil `SideRail`).
- **Altura de fila:** `44.dp` — Drawer: icono `24.dp` + `2 × appItemSpacingDp (10)`; Home: icono `24.dp` + `2 × appItemSpacingDp (10)` + `2 × favoriteItemSpacingDp (0)`.
- **Anatomía de cada fila (`AppRow`):**
  - **Caja de icono:** `24.dp` por defecto (`iconSizeDp`), contenido centrado con `ContentScale.Fit`.
  - **Estilo del icono:** Icono lineal monocromático de trazo fino (`1.5.dp` – `2.dp` de grosor) tintado en `#EFE5C3` (`BlendMode.SrcIn`).
    - *Regla anti-bloques:* Nunca renderizar fondos cuadrados sólidos de `AdaptiveIconDrawable`. Si el icono no proviene de un Icon Pack ni tiene capa monocromática/silueta limpia, dibujar la inicial de la app en fuente pixel dentro de un círculo fino de `1.5.dp`.
  - **Separación icono -> texto:** `24.dp`.
  - **Nombre de la app:** `16.sp`, fuente pixel legible, color de texto del tema con sombra paralela, `maxLines = 1`, `overflow = TextOverflow.Ellipsis`.
  - **Notificación en línea (opcional):** Si la app tiene una notificación activa, mostrar `1` línea de vista previa en `12.sp` al `78%` justo debajo del nombre de la app (`2.dp` de separación); tocarla abre la notificación y una `×` discreta la descarta.

---

## 4. Ventanas Flotantes y Riel Lateral
- **Pop-up de App (al deslizar a la derecha sobre un favorito):**
  - Fondo oscuro semitransparente `palette.sheet.copy(alpha = 0.92f)`.
  - Borde fino continuo de `1.5.dp` en color `#EFE5C3`, esquinas rectas o ligeramente redondeadas (`6.dp` para mantener estética retro).
  - Tipografía pixelada en todas sus opciones (`Notifications`, `Shortcuts`, `Actions`).
- **Riel Lateral (`SideRail`):**
  - Ubicado en el borde derecho, protegido con `Modifier.systemGestureExclusion()`. En el Drawer termina a `navBottom + 102.dp` para no solaparse con el FAB de búsqueda.
  - Modo `WAVE` (geometría calibrada contra Niagara, ver `NIAGARA_PARITY_NOTAS.md`):
    - Celda fija de **19.5.dp** por letra; centro de las letras a **31.dp** del borde derecho.
    - Letras blancas, **alpha 1**, **13.sp**; glifos ★/⚙ de **14.dp**.
    - Curva en campana `σ² = R·A` con **R = 80.dp**; ápice a **86.dp** a la izquierda del dedo, siguiendo su X sin perder el seguimiento.
    - Burbuja de **46.dp** en azul **`#0A508F`** con glifo blanco a **17.sp**, centrada **38.dp** a la izquierda del ápice (mínimo 32.dp desde el borde izquierdo).
    - Al pasar los extremos (★ o ⚙) la columna entera sigue al dedo y se queda desplazada hasta soltar.
  - Modo `CATEGORIES`: 6 iconos lineales de categoría.
  - **FAB de búsqueda:** círculo de 54.dp en azul `#0A508F` con icono blanco, a `end = 58.dp` y `bottom = navBottom + 36.dp`; se oculta mientras se arrastra el índice alfabético.
