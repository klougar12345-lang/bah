# Correctifs natifs (dossier `android/` non versionné)

Le dépôt d'origine ne contient pas le projet Android : il est généré par
`npx cap add android`. Les deux fichiers Java de ce dossier doivent donc être
copiés **après** cette génération, aux emplacements suivants :

```
android/app/src/main/java/com/bah/app/MainActivity.java
android/app/src/main/java/com/bah/app/WifiPanelPlugin.java
```

Et cette permission doit être ajoutée au manifeste
(`android/app/src/main/AndroidManifest.xml`), sous les permissions existantes :

```xml
<uses-permission android:name="android.permission.ACCESS_WIFI_STATE" />
```

## Ce que fait ce correctif

Depuis Android 10 (API 29), une application ordinaire ne peut plus activer ni
désactiver le Wi-Fi : Google a retiré ce droit en 2019. Le plugin `WifiPanel`
ne prétend donc pas basculer le Wi-Fi. Il fait deux choses :

- `etat()` renvoie si le Wi-Fi est activé, pour l'afficher dans les réglages ;
- `ouvrir()` ouvre le panneau Wi-Fi du système (`Settings.Panel.ACTION_WIFI`),
  où le parent bascule l'interrupteur en un geste. Repli sur la page complète
  des réglages Wi-Fi si le panneau n'est pas disponible.

Côté interface, la carte « Connexion » des réglages affiche l'état et le bouton.

## Pourquoi ce détour

Une application tierce ne peut pas faire mieux sans privilèges système. Les
seules alternatives seraient une application d'administration d'appareil
(device owner) ou un accès root pour les applications — aucun des deux n'est
disponible sur ce téléphone.
