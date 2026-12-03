# Pourquoi ce fork

**Date du fork : décembre 2026.** Il répond à un besoin précis : faire tourner l'application sur un
téléphone **32 bits** d'une part, et rendre son usage **fluide** sur du matériel ancien d'autre part.

## 1. La version du Play Store ne s'installe pas sur un appareil 32 bits

L'application publiée (1.6.4, juillet 2026) est bâtie avec **React Native** et n'embarque que
`lib/arm64-v8a`. Sur un appareil 32 bits, l'installation échoue avec :

```
INSTALL_FAILED_NO_MATCHING_ABIS: Failed to extract native libraries
```

Le présent code, lui, est bâti avec **Capacitor/Ionic** : tout est du JavaScript servi à la WebView,
**sans aucune bibliothèque native**. Il compile donc pour `armeabi-v7a` et s'installe sans histoire.
C'est la seule branche du projet qui reste utilisable sur ce type d'appareil.

Matériel de référence sur lequel tout a été mesuré : **OnePlus One (A0001), Android 11 / LineageOS
18.1, Snapdragon 801 (msm8974), Adreno 330, 3 Go de RAM, écran 1080x1920, WebView Chrome 122.**

## 2. Quatre corrections, mesurées sur 99 packs

Le téléphone servait de « boîte à histoires » avec 99 packs installés. Dans cet état, la version
d'origine mettait **46 à 48 secondes** à afficher la première couverture, et le glissement entre les
histoires saccadait à **42 %** des images.

| Correction | Pourquoi | Gain mesuré |
|---|---|---|
| Journalisation retirée des chemins chauds | Chaque `console.log` traverse le pont natif de Capacitor et sérialise l'objet entier ; le code journalisait les nœuds de chaque pack dans une boucle | le plus gros gain de tous |
| `markRaw()` sur les données du store | Les accès passaient par les proxys réactifs de Vue, 3 à 10 fois plus lents sur un processeur de 2014 | idem |
| Lecture des fichiers par `fetch()` au lieu de `Filesystem.readFile()` | Le pont natif plafonne à ~4,6 Mo/s : 2 095 ms pour l'index de 9,7 Mo, contre **412 ms** par le serveur local de la WebView | facteur 5 sur la lecture |
| Effet `flip` de Swiper retiré | Transformation 3D appliquée à toutes les diapositives simultanément ; le GPU de 2014 n'y arrive pas | **42 % → 8,5 %** d'images saccadées |
| Index des `story.json` mis en cache | 99 fichiers à relire et analyser à chaque démarrage | — |

**Résultat :** démarrage **46 s → 8 s**, saccades **42 % → 8,5 %** (90ᵉ percentile à 14 ms).

Le détail des mesures, des pièges rencontrés et des fausses pistes est consigné dans le commit et dans
les commentaires du code. En résumé : le disque lit à 121 Mo/s, ce n'était donc ni le stockage ni le
processeur, mais le pont natif et la réactivité Vue.

## 3. Ce qui n'a pas été fait, volontairement

- **Aucune modification du format des packs.** Les histoires restent des dossiers
  `<titre>/{story.json, assets/}`, convertis avec STUdio.
- **Pas de patch du moteur.** Aucune modification de Capacitor, d'Ionic ou de Swiper au-delà du retrait
  de l'effet 3D.
- **Pas de fonctionnalité ajoutée.** Ce fork ne change que la performance et la compatibilité.

## 4. Construire l'APK

Prérequis : JDK 17, Android SDK (plateforme 34, build-tools 34.0.0).

```bash
npm ci
npm run build
npx cap sync android
cd android && ./gradlew assembleDebug
```

L'APK produit est signé en debug : il faut désinstaller une version précédente avant de l'installer
(la signature diffère), et réaccorder l'accès aux fichiers ensuite :

```bash
adb shell appops set com.bah.app MANAGE_EXTERNAL_STORAGE allow
```

## 5. Licence

Le projet d'origine — **https://github.com/Cyri129/bah** — est sous **GPL-3.0** ; ce fork le reste. Les corrections sont proposées dans
l'espoir qu'elles remontent en amont — elles ne dépendent d'aucun matériel particulier et profitent à
n'importe quel appareil modeste.
