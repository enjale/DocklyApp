# Dockly

**All your documents. One app.**

Dockly es un visor nativo de documentos y kit de herramientas PDF para Android, orientado al trabajo privado y sin conexión. El proyecto utiliza Kotlin y Jetpack Compose para reunir en una sola aplicación la visualización de documentos, la gestión de archivos, los favoritos y las herramientas PDF.

> **Estado del desarrollo:** Dockly continúa en construcción y representa aproximadamente el **15% de la visión planificada del proyecto**. Es una estimación general del alcance, no una medida de preparación para lanzamiento. Aún no hay un APK público ni una versión estable.

## Progreso actual

- Base nativa de Android con Kotlin y Jetpack Compose.
- Sistema visual Dockly con apariencias clara, oscura y Liquid Glass, un dock compartido y componentes Compose reutilizables.
- Pantallas nativas Home, Files, Favorites, PDF Tools y Settings. Files y Favorites todavía muestran contenido de ejemplo.
- Selección local de documentos mediante Android Storage Access Framework.
- Visualización de PDF y vistas previas dentro de la app mediante `PdfRenderer` de Android.
- **El flujo de Create PDF para móviles está completo.** Incluye texto con formato, imágenes, formas, enlaces, gestión de páginas, plantillas, orientación vertical u horizontal y zoom con dos dedos en el editor. La vista previa permite guardar con el explorador de carpetas de Dockly. La adaptación vertical específica para tablets queda para una fase posterior.
- Conversión sin conexión de DOCX, XLSX y PPTX a PDF mediante LibreOfficeKit, con vista previa antes de guardar.
- Contratos separados para los motores de PDF y conversión de Office.

## Todavía no disponible

- Visualización y edición general de documentos Office, incluidos DOC, XLS y PPT.
- Historial persistente, favoritos y catálogo real de archivos.
- Compresión de PDF, escaneo, firma y protección de documentos.
- Adaptación vertical específica para tablets del creador Create PDF.
- Validación de la conversión de archivos Office representativos.
- APK público o versión estable.

El 15% refleja bases y herramientas implementadas frente a una visión de producto más amplia. Create PDF está completo para móviles, aunque eso no significa que el producto completo esté listo para publicarse.

## Desarrollo

Requisitos: JDK 17, Android SDK Platform 36, Android Build Tools y un dispositivo o emulador con API 26 o superior.

```bash
./gradlew test
./gradlew assembleDebug
```

Estos comandos generan un APK local de desarrollo para pruebas. Actualmente no existe un APK publicado como artefacto de lanzamiento.

## Privacidad y seguridad

- Los documentos se procesan localmente.
- La selección de documentos usa Storage Access Framework. El exportador de PDF pide acceso al almacenamiento compartido para explorar carpetas y guardar desde Dockly.
- No hay publicidad, rastreadores ni cuentas obligatorias.
- No se deben incluir credenciales ni API keys en el repositorio.
- No se ejecuta contenido activo ni macros de documentos.
- Los documentos originales no se modifican durante la visualización.

## Licencia

Dockly se distribuye bajo la [Mozilla Public License 2.0](LICENSE).

## Otros idiomas

- [English](README.md)
- [Français](README.fr.md)
