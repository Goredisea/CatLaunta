# UI_REFERENCE.md — Especificación Visual Exacta (Estilo Retro DAP / Niagara)

Este documento define las medidas, proporciones, tipografía, paleta de colores y distribución espacial extraídas de la referencia visual del dispositivo (DAP minimalista con botones físicos) para que todos los componentes de **CatLaunta** mantengan total fidelidad estética.

---

## 1. Paleta de Colores y Atmósfera
- **Fondo de pantalla (Home):** Transparente (`windowShowWallpaper = true`), dejando ver el wallpaper del sistema.
- **Capa de oscurecido (Scrim):**
  - En Home: `homeDim = 0.25f` (`Color.Black.copy(alpha = 0.25f)`), suficiente para que el texto claro contraste sobre zonas luminosas sin apagar el wallpaper.
  - En Drawer / Búsqueda / Pop-ups: `overlayDim = 0.60f`.
- **Color principal de texto e iconos (Preset por defecto):** Blanco crema cálido `#EFE5C3` (`Cream`).
- **Color secundario (artista / subtítulos / notificaciones en línea):** `#EFE5C3` con opacidad del `80%` (`Color(0xCCEFE5C3)`).
- **Sombra paralela de texto (activada por defecto):**
  - `Shadow(color = Color.Black.copy(alpha = 0.70f), offset = Offset(3f, 3f), blurRadius = 4f)`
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
|   Mon, May 4 65%                    32.dp        |
|                                                  |
|         Slowburn                <-- Margen izq:  |
|         Cynthone, Sewerslvt -...    88.dp        |
|         ->  <<  >  >>  [=]      (Alineado con    |
|                                  texto de apps)  |
|                                                  |
|   (>)   Poweramp                <-- Icono 28.dp  |
|                                     en caja      |
|   (%)   Aves Libre                  36.dp +      |
|                                     20.dp gap    |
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
- **Margen izquierdo:** `32.dp`.
- **Hora (`10:55`):**
  - Tamaño: `42.sp` – `44.sp`.
  - Formato: `24h` o `12h` según ajuste, con dos puntos (`:`) pixelados centrados.
- **Sublínea (`Mon, May 4 65%`):**
  - Separación respecto a la hora: `6.dp`.
  - Tamaño: `15.sp` – `16.sp`.
  - Contenido en una sola fila: `<Día corto>, <Mes corto> <Día> <Batería>%` (actualizado en vivo mediante `BroadcastReceiver` de `ACTION_BATTERY_CHANGED`).

#### B. Bloque Intermedio: Reproductor Multimedia Integrado
- **Visible solo cuando:** Existe una sesión multimedia activa o pausada recientemente en `MediaSessionManager`.
- **Estilo de contenedor:** Sin tarjeta (`Card`), sin bordes y sin fondo sólido; flota directamente sobre el wallpaper.
- **Separación superior respecto a la fecha:** `24.dp`.
- **Alineación horizontal:** `paddingStart = 88.dp` (`32.dp` margen base + `36.dp` caja de icono + `20.dp` separación), de modo que el título de la canción quede verticalmente alineado con la primera letra de los nombres de las aplicaciones.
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
- **Margen izquierdo:** `32.dp`.
- **Margen derecho:** `48.dp` (reservado para el riel lateral invisible/táctil `SideRail` o `WaveAlphabetRail`).
- **Separación vertical entre filas:** `20.dp` – `22.dp`.
- **Anatomía de cada fila (`AppRow`):**
  - **Caja de icono:** Tamaño fijo `36.dp` x `36.dp`, contenido centrado con `ContentScale.Fit`.
  - **Estilo del icono:** Icono lineal monocromático de trazo fino (`1.5.dp` – `2.dp` de grosor) tintado en `#EFE5C3` (`BlendMode.SrcIn`).
    - *Regla anti-bloques:* Nunca renderizar fondos cuadrados sólidos de `AdaptiveIconDrawable`. Si el icono no proviene de un Icon Pack ni tiene capa monocromática/silueta limpia, dibujar la inicial de la app en fuente pixel dentro de un círculo fino de `1.5.dp`.
  - **Separación icono -> texto:** `20.dp`.
  - **Nombre de la app:** `18.sp`, fuente pixel legible, color `#EFE5C3` con sombra paralela, `maxLines = 1`, `overflow = TextOverflow.Ellipsis`.
  - **Notificación en línea (opcional):** Si la app tiene una notificación activa, mostrar `1` línea de vista previa en `13.sp` (`#EFE5C3` al `75%`) justo debajo del nombre de la app (`2.dp` de separación).

---

## 4. Ventanas Flotantes y Riel Lateral
- **Pop-up de App (al deslizar a la derecha sobre un favorito):**
  - Fondo oscuro semitransparente `Color.Black.copy(alpha = 0.88f)`.
  - Borde fino continuo de `1.5.dp` en color `#EFE5C3`, esquinas rectas o ligeramente redondeadas (`4.dp` para mantener estética retro).
  - Tipografía pixelada en todas sus opciones (`Notifications`, `Shortcuts`, `Actions`).
- **Riel Lateral (`SideRail`):**
  - Ubicado en el borde derecho (`paddingEnd = 8.dp`), protegido con `Modifier.systemGestureExclusion()`.
  - Soporta modo `ALPHABET` (Wave A–Z con burbuja flotante pixelada) y modo `CATEGORIES` (6 iconos lineales pixelados en `#EFE5C3`).
