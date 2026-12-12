<p align="center">
  <img src="docs/assets/logo.webp" width="560" alt="CatLaunta">
</p>

<p align="center">
  Launcher Android minimalista, ligero y rápido.<br>
  Lista de favoritos sobre tu wallpaper, búsqueda instantánea y gestos configurables.
</p>

<p align="center">
  <a href="https://github.com/Goredisea/CatLaunta/releases">Descargar</a>
  ·
  <a href="https://github.com/Goredisea/CatLaunta/releases">Releases</a>
</p>

## Características

- **Home** — reloj, multimedia y favoritos sobre el wallpaper del sistema.
- **Drawer** — todas tus apps por letra o categoría, con riel lateral de ola alfabética.
- **Búsqueda** — instantánea, con sugerencias, calculadora, contactos y web.
- **Notificaciones en línea** — vistas previas tocables en tus favoritos, sin abrir cada app.
- **Gestos configurables** — swipe up/down, doble tap y lanzamiento con clip-reveal.
- **Backup local** — exporta e importa toda tu configuración en un JSON, sin nube.

## Descarga

La última versión está en [Releases](https://github.com/Goredisea/CatLaunta/releases/latest).
Instala el APK sobre la versión anterior; no necesitas desinstalar.

## Compilación

Requisitos: JDK 17 y Android SDK 35.

```bash
./gradlew assembleRelease testDebugUnitTest
```

La build `release` (con R8) es la recomendada para uso diario: en un launcher, la versión debug de Compose penaliza el arranque y la fluidez.

## Licencia

MIT — consulta el archivo [LICENSE](LICENSE). El código y los archivos del repositorio son abiertos.
