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
- **Le parcours Create PDF sur mobile est terminé.** Il prend en charge le texte mis en forme, les images, les formes, les liens, la gestion des pages, les modèles, les orientations portrait et paysage et le zoom à deux doigts dans l’éditeur. L’aperçu permet d’enregistrer le PDF via l’explorateur de dossiers de Dockly. Une mise en page portrait dédiée aux tablettes est prévue ultérieurement.
- Conversion hors ligne de DOCX, XLSX et PPTX en PDF avec LibreOfficeKit, avec aperçu avant l'enregistrement.
- Contrats distincts pour les moteurs PDF et la conversion Office.

## Pas encore disponible

- Lecture et édition générale des documents Office, notamment DOC, XLS et PPT.
- Historique persistant, favoris et indexation réelle des fichiers.
- Compression PDF, numérisation, signature et protection des documents.
- Mise en page verticale dédiée aux tablettes pour Create PDF.
- Validation de conversions Office représentatives.
- APK public ou version stable.

L'estimation de 15 % reflète les fondations et outils déjà implémentés par rapport à une vision produit plus large. Create PDF est terminé pour les mobiles, mais cela ne signifie pas que le produit entier est prêt à être publié.

## Développement

Prérequis : JDK 17, Android SDK Platform 36, Android Build Tools et un appareil ou émulateur avec l'API 26 ou ultérieure.

```bash
./gradlew test
./gradlew assembleDebug
```

Ces commandes génèrent un APK de développement local pour les tests. Aucun APK n'est actuellement publié comme artefact de distribution.

## Confidentialité et sécurité

- Les documents sont traités localement.
- La sélection de documents utilise le Storage Access Framework. L’exportation PDF demande l’accès au stockage partagé pour parcourir les dossiers et enregistrer depuis Dockly.
- Aucune publicité, aucun traqueur et aucun compte obligatoire.
- Les identifiants et les clés API ne doivent pas être ajoutés au dépôt.
- Le contenu actif et les macros des documents ne sont pas exécutés.
- Les documents originaux ne sont pas modifiés pendant leur lecture.

## Licence

Dockly est distribué sous la [Mozilla Public License 2.0](LICENSE).

## Autres langues

- [English](README.md)
- [Español](README.es.md)
