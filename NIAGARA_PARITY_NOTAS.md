# CatLaunta ↔ Niagara: parche de paridad (calibrado)

Aplica sobre la rama `v4-minimal` (commit `6ebdbd1` o posterior):

```bash
git apply --check niagara-parity.patch && git apply niagara-parity.patch
```

No lo compilé: en mi entorno no hay Android SDK. Son cambios de constantes y valores por defecto, más los tests actualizados. Compila y prueba antes de dar nada por bueno.

---

## 1. Corrección de una medida

El brief anterior convertía píxeles del video a dp con **2.625 px/dp**. Calibrando con valores conocidos de tu app en esos mismos videos, la conversión correcta es **≈ 2.29 px/dp**:

| Elemento (código) | Medido en el video | px/dp |
|---|---|---|
| FAB de 54 dp | 122 px | 2.27 |
| Margen del FAB de 18 dp | 42 px | 2.33 |
| Fila del home (24 + 2·3.88 + 2·5.64 = 43.04 dp) | 98.9 px | 2.30 |
| Fila del drawer (24 + 2·3.88 = 31.76 dp) | 73.5 px | 2.31 |

La captura nativa (1208×2644 px, *Smallest width* 420 dp → 2.876 px/dp) mide el FAB en 53.9 dp, es decir, **escala 1.0**: la app no aplica ningún `uiScale` (el ajuste existe pero no se usa en la pantalla real). En los tres videos (Niagara incluido) las barras del sistema también salen ~11 % más pequeñas que en la captura, así que ese factor viene de las condiciones de captura, no del launcher. Como Niagara y CatLaunta se grabaron en las mismas condiciones, la comparación entre ambos es válida, pero los dp corregidos son ~15 % mayores que los del brief anterior.

## 2. Qué cambia el parche

| Archivo | Cambio | Antes → después |
|---|---|---|
| `SideRail.kt` | celda por letra | 17 → **19.5 dp** |
| | ápice de la curva respecto al dedo | 75 → **86 dp** |
| | burbuja respecto al ápice | 33 → **38 dp** |
| | radio de la campana (`σ² = R·A`) | 70 → **80 dp** |
| | burbuja: diámetro / mínimo al borde | 40 → **46 dp** / 28 → **32 dp** |
| | centro de las letras | 27 → **31 dp** del borde derecho |
| | glifos ★/⚙ y letra de la burbuja | 12/22 dp, 15 sp → **14/25 dp, 17 sp** |
| `LauncherSettings.kt` | `appItemSpacingDp` | 7 → **10** (fila del drawer = 44 dp, como Niagara) |
| | `favoriteItemSpacingDp` | 5.64 → **0** (fila del home = 44 dp; Niagara ≈ 43) |
| | `textColorPreset` | CREAM → **PURE_WHITE** |
| | `clockTopOffsetDp` / `favoritesTopSpacingDp` | 193.58 → **185.6** / 15.34 → **7.3** |
| `Clock.kt` | reloj `PIXEL_8BIT` | 44/52 sp → **33/39 sp** (dígitos de 28 dp) |
| `HomeScreen.kt` | margen izquierdo de home y drawer | 24 → **48 dp** (icono de Niagara a 48.5 dp) |
| | FAB: color / icono / margen derecho / margen inferior | `#A8B5E0` → **`#0A508F`**; icono → blanco; 18 → **58 dp**; +18 dp más arriba |
| | separación del rail al borde inferior (drawer con FAB) | 84 → **102 dp** |
| `AppRow.kt` | hueco icono–texto | 20 → **24 dp** |
| `build.gradle.kts` | `versionCode` / `versionName` | 28 → **29** / 1.0.11 → **1.0.12** |
| `SideRailGeometryTest.kt` | vectores recalculados con las constantes nuevas | (verificados con un port a Python) |

El parche **no** toca `gradle.properties`.

## 3. Importante: los valores por defecto no pisan lo guardado

`textColorPreset`, los espaciados y los offsets del reloj son **valores por defecto**. Si alguna vez moviste esos ajustes en el editor de tema, DataStore conserva tu valor y el parche no lo cambia. En ese caso, en el editor de tema pon: color de texto **Pure White**, App spacing **10**, Favorite spacing **0**, Clock top **185.6**, Favorites top **7.3**.

## 4. Cómo comprobar que lo nuevo es lo que corre

```bash
./gradlew :app:testDebugUnitTest :app:assembleRelease
adb install -r app/build/outputs/apk/release/app-release.apk     # debe decir Success
adb shell dumpsys package com.catlaunta | grep -E "versionName|lastUpdateTime"   # versionName=1.0.12
```

Si `adb install` responde `INSTALL_FAILED_UPDATE_INCOMPATIBLE`, la firma no coincide con la instalada. Exporta primero tu backup local, haz `adb uninstall com.catlaunta`, instala y restaura.

## 5. Qué mirar en el siguiente video

Graba el home y el drawer arrastrando el índice, con carga de batería parecida (> 50 %). Debe verse:

- Burbuja **azul** con glifo blanco, letras blancas y compactas.
- Una campana amplia que se curva hacia el dedo.
- El fondo del drawer claramente visible, y la cabecera del grupo cerca del 28 % del alto.
- Filas del home y del drawer con la misma altura.
- FAB azul, más metido hacia el centro y algo más arriba.

## 6. Incertidumbres

- **Fuente del reloj**: Niagara usa otra fuente pixel más estrecha. El parche solo iguala la altura de los dígitos (28 dp).
- **Posición vertical del home** (`clockTopOffsetDp`, `favoritesTopSpacingDp`): son valores iniciales calculados a partir de fracciones del alto. Ajústalos viendo el video.
- **Margen izquierdo 48 dp**: sale de la posición del borde del icono en Niagara. Si recorta nombres largos, bájalo a 44.
- **Posición del FAB y separación del rail**: salen de un solo fotograma de Niagara.
- Sigue pendiente de verificar en dispositivo el `scrollToItem` con offset negativo (cabecera al 28 %).

## 7. Pendiente (no incluido en el parche)

- Keystore de release propia (hoy se firma con la de debug de la máquina).
- Suavizar el salto de la columna al soltar cuando el gesto empieza en el home.
- `collectAsState` → `collectAsStateWithLifecycle` (32 usos).
- Baseline Profile.
- `gradle.properties` con `-Xmx1024m` sin commitear: si R8 se queda sin memoria, vuelve a 2048m.
