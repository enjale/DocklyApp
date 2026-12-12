# Dockly

**All your documents. One app.**

Dockly es una suite documental nativa para Android, gratuita, de código abierto, sin publicidad y orientada al trabajo completamente offline. Su objetivo es reunir en una sola aplicación la visualización de documentos, la gestión de archivos y las herramientas PDF, manteniendo el procesamiento en el dispositivo.

El proyecto utiliza Kotlin, Jetpack Compose y Material Design 3. No utiliza WebView para construir la interfaz y no envía documentos a servidores externos.

## Estado del proyecto

Dockly se encuentra en la fase `0.1.0-alpha`.

Estimamos que está construido aproximadamente el **2 % de la visión del proyecto**. La versión actual cubre la base de Android y la apertura local de PDF.

### Disponible actualmente

- Proyecto Android nativo con Kotlin y Jetpack Compose.
- Arquitectura inicial preparada para separar UI, dominio, almacenamiento y motores documentales.
- Sistema visual Dockly con temas Light, Dark y Liquid Glass en evolución.
- Pantalla Home nativa basada en la especificación visual del prototipo HTML.
- Dock de navegación personalizado.
- Selección de archivos mediante Android Storage Access Framework.
- Lector PDF funcional basado en `android.graphics.pdf.PdfRenderer`.
- Navegación inicial entre Home, Files, Favorites, PDF Tools y Settings.
- Manejo inicial de carga y errores al abrir documentos PDF.
- Contratos base para futuros motores documentales.

### Todavía no disponible

- Renderizado de DOC, DOCX, XLS, XLSX, PPT y PPTX.
- Integración de LibreOfficeKit.
- Historial persistente de documentos recientes.
- Favoritos persistentes.
- Creación y edición avanzada de PDF.
- Conversión Office → PDF.
- Escaneo, firma, protección y compresión de documentos.
- Búsqueda documental completa.
- Verificación visual automatizada en dispositivos y emuladores.

Las herramientas no implementadas no deben interpretarse como funcionalidades terminadas.

## Objetivo

La visión de Dockly es ofrecer una aplicación documental universal para Android que permita:

- visualizar documentos Office, PDF, OpenDocument, TXT y CSV;
- trabajar con archivos sin conexión;
- conservar la estructura original de los documentos siempre que el motor lo permita;
- gestionar recientes, favoritos y ubicaciones autorizadas;
- crear, organizar y transformar documentos PDF;
- funcionar correctamente en dispositivos de gama baja y media;
- evitar publicidad, rastreadores, telemetría y cuentas obligatorias.

La fidelidad visual respecto a Microsoft Office dependerá del motor documental utilizado y será evaluada mediante pruebas técnicas. No se garantiza una fidelidad absoluta.

## Tecnología

- Kotlin nativo.
- Jetpack Compose.
- Material Design 3 como base funcional.
- Gradle Kotlin DSL.
- Gradle Version Catalog.
- Coroutines para la lectura y el renderizado fuera del hilo principal.
- DataStore para preferencias.
- Android Storage Access Framework.
- Android `PdfRenderer` para la primera implementación PDF.
- Android NDK y CMake previstos para futuras integraciones nativas.

## Arquitectura

La arquitectura se está construyendo progresivamente para evitar módulos vacíos y complejidad prematura.

- `app`: configuración de la aplicación y Activity principal.
- `ui`: pantallas Compose y componentes visuales.
- `ui/design`: tokens, paletas, tipografía, fondos y componentes Dockly.
- `engine/api`: contratos independientes para motores documentales.
- `viewer`: estado y renderizado inicial de PDF.
- `settings`: preferencias locales mediante DataStore.

## Requisitos de desarrollo

- JDK 17.
- Android SDK Platform 36.
- Android Build Tools.
- Un dispositivo Android API 26 o superior para ejecutar la aplicación.

La ruta del Android SDK puede configurarse mediante `ANDROID_HOME`, `ANDROID_SDK_ROOT` o un archivo local `local.properties`. Este último está ignorado por Git y no debe subirse.

## Compilar y probar cuando se publique el código

Este README presenta el proyecto. Cuando el código fuente esté disponible en el repositorio, podrás compilar la versión de desarrollo desde la raíz:

```bash
./gradlew test
./gradlew assembleDebug
```

El APK de desarrollo se genera en:

```text
app/build/outputs/apk/debug/app-debug.apk
```

Para instalarlo en un dispositivo conectado:

```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

Comprueba la conexión con:

```bash
adb devices
```

## Privacidad y seguridad

- Procesamiento local de documentos.
- Sin permisos de almacenamiento amplios; se utiliza SAF.
- Sin publicidad.
- Sin telemetría ni rastreadores.
- Sin cuentas obligatorias.
- Sin credenciales incluidas en el código fuente.
- No se ejecutan macros ni contenido activo de documentos Office.
- Los documentos originales no se modifican durante la visualización.

Mantén las credenciales y la configuración local fuera del repositorio.

## Investigación de motores documentales

LibreOfficeKit es el candidato principal para la futura visualización de Office, pero todavía no se integra en la aplicación. Antes de adoptarlo se deben validar compilación Android, ABI, licencias, tamaño del binario, consumo de memoria, fuentes, tiempos de renderizado y aislamiento del procesamiento.

## Licencia

Dockly se distribuye bajo la licencia [Mozilla Public License 2.0](LICENSE).
