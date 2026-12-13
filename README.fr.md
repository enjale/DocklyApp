# Dockly

**All your documents. One app.**

Dockly est une visionneuse native de documents et une boîte à outils PDF pour Android, conçue pour un usage privé et hors ligne. Le projet utilise Kotlin et Jetpack Compose afin de réunir dans une seule application la lecture de documents, la gestion des fichiers, les favoris et les outils PDF.

> **État du développement :** Dockly est toujours en cours de développement et représente actuellement environ **2 % de la vision prévue du projet**. Aucun APK public n'est encore disponible, car l'application est en développement et aucune version stable n'a été publiée.

## Avancement actuel

- Base Android native avec Kotlin et Jetpack Compose.
- Système visuel Dockly avec les thèmes clair, sombre et Liquid Glass en évolution.
- Dock de navigation personnalisé et composants Compose réutilisables.
- Premiers écrans Home, Files, Favorites, PDF Tools et Settings.
- Sélection locale des fichiers avec Android Storage Access Framework.
- Lecture PDF initiale avec `PdfRenderer` d'Android.
- Contrats de base pour les futurs moteurs documentaires.

## Pas encore disponible

- Lecture des documents Office DOC, DOCX, XLS, XLSX, PPT et PPTX.
- Historique persistant des documents récents et des favoris.
- Création, édition, conversion et compression avancées de PDF.
- Numérisation, signature et protection des documents.
- APK public ou version stable.

Les fonctions qui ne sont pas indiquées comme disponibles ne doivent pas être considérées comme terminées.

## Développement

Prérequis : JDK 17, Android SDK Platform 36, Android Build Tools et un appareil ou émulateur avec l'API 26 ou ultérieure.

```bash
./gradlew test
./gradlew assembleDebug
```

Ces commandes génèrent un APK de développement local pour les tests. Aucun APK n'est actuellement publié comme artefact de distribution.

## Confidentialité et sécurité

- Les documents sont traités localement.
- Storage Access Framework est utilisé à la place de permissions de stockage étendues.
- Aucune publicité, aucun traqueur et aucun compte obligatoire.
- Les identifiants et les clés API ne doivent pas être ajoutés au dépôt.
- Le contenu actif et les macros des documents ne sont pas exécutés.
- Les documents originaux ne sont pas modifiés pendant leur lecture.

## Licence

Dockly est distribué sous la [Mozilla Public License 2.0](LICENSE).

## Autres langues

- [English](README.md)
- [Español](README.es.md)
