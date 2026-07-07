# Choisto Player

Lecteur de musique Android natif pour streamer ta bibliothèque depuis un serveur
**Navidrome** (API compatible Subsonic). Lecture en streaming avec cache, téléchargements
hors-ligne, navigation/recherche de la bibliothèque, et playlists.

- **100 % Kotlin + Jetpack Compose (Material 3)**
- **Media3 / ExoPlayer** avec `MediaLibraryService` (lecture en arrière-plan, contrôles écran
  verrouillé, base prête pour Android Auto)
- **Auth Subsonic par token salé** — le mot de passe en clair n'est jamais stocké ni transmis
- minSdk 26 (Android 8.0), compileSdk/targetSdk 36

## Prérequis

1. **Android Studio** (version récente, qui embarque le SDK Android + l'émulateur).
   Au premier ouverture, Android Studio installera automatiquement le SDK Android 36 et les
   build-tools nécessaires si besoin.
2. Un **JDK 17** (fourni avec Android Studio — rien à installer en général).
3. Un serveur **Navidrome** accessible depuis le téléphone/émulateur.

## Ouvrir et lancer

1. `File > Open` → sélectionne le dossier `choisto-player`.
2. Laisse Gradle se synchroniser (le wrapper télécharge Gradle 8.14.5 automatiquement).
3. Branche un téléphone (débogage USB activé) **ou** crée un émulateur (API 26+).
4. Clique sur **Run ▶**.

En ligne de commande (depuis le dossier du projet) :

```bash
./gradlew assembleDebug        # construit l'APK debug
./gradlew installDebug         # installe sur l'appareil/émulateur connecté
```

> ⚠️ **Émulateur + serveur sur ta machine** : depuis l'émulateur, `localhost` désigne
> l'émulateur lui-même. Pour joindre un Navidrome qui tourne sur ton PC, utilise
> `http://10.0.2.2:<port>`. Depuis un vrai téléphone, utilise l'IP/URL réelle du serveur.

## Première connexion

Au lancement, saisis :
- **URL du serveur** : ex. `http://mon-serveur:4533` (ou `https://musique.mondomaine.com`)
- **Nom d'utilisateur** et **mot de passe** Navidrome

L'app valide la connexion via `ping`, puis stocke `(url, utilisateur, salt, token)` chiffrés
par une clé de l'**Android Keystore** (le mot de passe en clair n'est jamais conservé).

## ⚠️ Sécurité : HTTP vs HTTPS

L'app autorise le HTTP en clair (le serveur est saisi à l'exécution, donc l'hôte n'est pas
connu à la compilation). L'auth par token n'envoie jamais le mot de passe en clair, **mais** :

- en HTTP simple, le couple salt+token et le flux audio circulent en clair ;
- les tokens Subsonic **n'expirent pas** : un token capturé peut être rejoué indéfiniment.

➡️ **Recommandation forte** : place Navidrome derrière un reverse proxy avec un certificat
HTTPS (Let's Encrypt via Caddy/Nginx + un DNS dynamique), surtout si le serveur est exposé
sur internet via une redirection de port.

## Architecture (résumé)

DI manuel via `AppContainer` (construit une fois dans `ChoistoApplication`). Pas de framework
DI, pas de couche use-case — adapté à une app perso.

```
data/network   Client Subsonic (Retrofit + OkHttp), interceptor d'auth, DTOs, builder d'URL
data/auth      Génération de token, stockage chiffré (DataStore + Android Keystore)
data/local     Room (miroir des métadonnées des téléchargements)
data/repository Auth / Library / Search / Playlist
playback       PlaybackService (MediaLibraryService), caches Media3 à deux niveaux, PlayerController
download       DownloadManager Media3 (DownloadService + DownloadTracker)
ui             Compose : login, bibliothèque, recherche, playlists, téléchargements, lecture, réglages
```

**Cache à deux niveaux** : un cache de téléchargements permanent (lecture seule à la lecture) +
un cache de streaming LRU (~500 Mo). Les deux partagent une clé de cache basée sur l'**id de la
chanson** (et non l'URL, qui contient le token) — un morceau téléchargé est donc toujours lu
depuis le disque, jamais re-streamé.

## Vérifier que ça marche (par phase)

- **Auth** : connexion au vrai serveur ; un mauvais mot de passe affiche une erreur claire ;
  relancer l'app saute l'écran de login ; la déconnexion y ramène.
- **Bibliothèque + lecture** : parcourir albums/artistes (doit correspondre à l'UI web de
  Navidrome) ; lancer un titre ; vérifier les contrôles sur l'écran verrouillé ; la lecture
  survit au balayage de l'app. Teste via le vrai chemin réseau, pas seulement en Wi-Fi local.
- **Recherche + playlists** : la recherche renvoie artistes/albums/titres ; créer/éditer/
  supprimer une playlist depuis l'app et vérifier le reflet dans l'UI web de Navidrome.
- **Téléchargements + hors-ligne** : télécharger un album ; mode avion → les titres téléchargés
  se lisent, les autres échouent proprement ; supprimer un téléchargement libère l'espace.

## Choix de versions (et pourquoi)

- **Kotlin 2.3.21 + KSP 2.3.9** : KSP n'a pas encore publié de build pour Kotlin 2.4.0 ; ce
  couple est le plus récent qui fonctionne ensemble (KSP est requis par Room).
- **AGP 8.13.2 + Gradle 8.14.5** : on reste sur la branche AGP 8.x (la 9.x est très récente).
- **Media3 1.10.1**, **Room 2.8.4** (branche 2.x, pas la réécriture 3.0), **Compose BOM 2026.06.00**,
  **Retrofit 3.0.0 / OkHttp 5.4.0**, **Coil 3.5.0**.

### Si la synchro Gradle échoue

- *« dependency requires compileSdk 37 »* (ou similaire) : monte `compileSdk` et `targetSdk` à
  la valeur demandée dans `app/build.gradle.kts` (Android Studio installera la plateforme).
- Android Studio peut proposer une mise à jour de l'AGP : tu peux accepter, le projet reste
  compatible.
