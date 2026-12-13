# Dockly

**All your documents. One app.**

Dockly es un visor nativo de documentos y kit de herramientas PDF para Android, orientado al trabajo privado y sin conexión. El proyecto utiliza Kotlin y Jetpack Compose para reunir en una sola aplicación la visualización de documentos, la gestión de archivos, los favoritos y las herramientas PDF.

> **Estado del desarrollo:** Dockly continúa en construcción y actualmente representa aproximadamente el **2% de la visión planificada del proyecto**. Todavía no hay un APK público porque la aplicación sigue en desarrollo y no se ha publicado una versión estable.

## Progreso actual

- Base nativa de Android con Kotlin y Jetpack Compose.
- Sistema visual Dockly con temas claro, oscuro y Liquid Glass en evolución.
- Dock de navegación personalizado y componentes Compose reutilizables.
- Pantallas iniciales Home, Files, Favorites, PDF Tools y Settings.
- Selección local de archivos mediante Android Storage Access Framework.
- Lectura inicial de PDF mediante `PdfRenderer` de Android.
- Contratos base para futuros motores documentales.

## Todavía no disponible

- Renderizado de documentos Office: DOC, DOCX, XLS, XLSX, PPT y PPTX.
- Historial persistente de documentos recientes y favoritos.
- Creación, edición, conversión y compresión avanzada de PDF.
- Escaneo, firma y protección de documentos.
- APK público o versión estable.

Las funciones que no aparecen como disponibles no deben interpretarse como funcionalidades terminadas.

## Desarrollo

Requisitos: JDK 17, Android SDK Platform 36, Android Build Tools y un dispositivo o emulador con API 26 o superior.

```bash
./gradlew test
./gradlew assembleDebug
```

Estos comandos generan un APK local de desarrollo para pruebas. Actualmente no existe un APK publicado como artefacto de lanzamiento.

## Privacidad y seguridad

- Los documentos se procesan localmente.
- Se utiliza Storage Access Framework en lugar de permisos amplios de almacenamiento.
- No hay publicidad, rastreadores ni cuentas obligatorias.
- No se deben incluir credenciales ni API keys en el repositorio.
- No se ejecuta contenido activo ni macros de documentos.
- Los documentos originales no se modifican durante la visualización.

## Licencia

Dockly se distribuye bajo la [Mozilla Public License 2.0](LICENSE).

## Otros idiomas

- [English](README.md)
- [Français](README.fr.md)
