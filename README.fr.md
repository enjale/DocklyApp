# Dockly

**All your documents. One app.**

Dockly est une visionneuse native de documents et une boîte à outils PDF pour Android, conçue pour un usage privé et hors ligne. Le projet utilise Kotlin et Jetpack Compose afin de réunir dans une seule application la lecture de documents, la gestion des fichiers, les favoris et les outils PDF.

> **État du développement :** Dockly est toujours en cours de développement et représente environ **15 % de la vision prévue du projet**. Il s'agit d'une estimation globale du périmètre, et non du niveau de préparation à la publication. Aucun APK public ni aucune version stable ne sont disponibles pour le moment.

## Avancement actuel

- Base Android native avec Kotlin et Jetpack Compose.
- Système visuel Dockly avec les apparences claire, sombre et Liquid Glass, un dock partagé et des composants Compose réutilisables.
- Écrans natifs Home, Files, Favorites, PDF Tools et Settings. Files et Favorites affichent encore des exemples.
- Sélection locale des documents avec Android Storage Access Framework.
- Lecture des PDF et aperçus dans l'application avec `PdfRenderer` d'Android.
- Création de PDF avec texte modifiable et mise en forme, images, formes, liens, pages et modèles, puis enregistrement via le sélecteur système.
- Conversion hors ligne de DOCX, XLSX et PPTX en PDF avec LibreOfficeKit, avec aperçu avant l'enregistrement.
- Contrats distincts pour les moteurs PDF et la conversion Office.

## Pas encore disponible

- Lecture et édition générale des documents Office, notamment DOC, XLS et PPT.
- Historique persistant, favoris et indexation réelle des fichiers.
- Compression PDF, numérisation, signature et protection des documents.
- Validation complète sur appareil de l'éditeur PDF, de la fidélité des exports et de conversions Office représentatives.
- APK public ou version stable.

L'estimation de 15 % reflète les fondations et outils déjà implémentés par rapport à une vision produit plus large. Elle ne signifie pas que toutes les fonctions ont été validées sur appareil ou sont prêtes à être publiées.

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
