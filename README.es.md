# Dockly

Dockly es un visor de documentos y kit de herramientas PDF para Android, gratuito, de código abierto y orientado al uso sin conexión. Su lema es **All your documents. One app.**

El repositorio está en la fase fundacional `0.1.0-alpha`. La compilación actual incluye una pantalla Material 3, selección mediante Storage Access Framework y un lector PDF real basado en `PdfRenderer`. El renderizado de Office aún no está implementado.

Requisitos: JDK 17, Android SDK Platform 36 y herramientas de compilación Android. Ejecuta `./gradlew test` y `./gradlew assembleDebug` desde la raíz.

Consulta la [arquitectura](docs/ARCHITECTURE.md), la [hoja de ruta](docs/ROADMAP.md) y la [evaluación de motores](docs/DOCUMENT_ENGINES.md).
