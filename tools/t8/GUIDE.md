# Android Auto sans fil sur l'autoradio T8 — guide pas à pas

Matériel : autoradio OCTOPUS-CORE T8 (Android 9) dans la DS3, téléphone Google Pixel 8a. Aucun câble.

Comment ça marche : le Pixel fait tourner Android Auto, l'autoradio l'affiche avec l'appli **Open Headunit**.
L'icône « Android Auto » de l'autoradio est l'appli Google pour téléphones : **ne l'ouvre jamais**, c'est elle qui
dit « Ce téléphone n'est plus compatible ».

## 1. Installer la bonne version (5 minutes, une seule fois)

1. Sur l'autoradio : **Paramètres > Applications**. Désinstalle **toutes** les applis nommées
   « Headunit Revived » ou « Open Headunit » (les anciennes versions bloquent l'installation).
2. Sur le Pixel : active le **Partage de connexion** (point d'accès Wi-Fi).
3. Sur l'autoradio : connecte le Wi-Fi au point d'accès du Pixel.
4. Sur l'autoradio, ouvre le navigateur et tape :
   `github.com/billydogy01-alt/open-headunit/releases/latest`
5. Touche le fichier qui finit par **.apk** pour le télécharger, puis ouvre-le et touche **Installer**.
   Si Android demande d'autoriser les « sources inconnues », accepte pour le navigateur.

## 2. Essai A — connexion automatique (mode Natif, Bluetooth + Wi-Fi)

1. Sur le Pixel : **coupe le Partage de connexion**. Laisse le **Bluetooth** et le **Wi-Fi** allumés.
   Vérifie **Paramètres > Appareils connectés > Préférences de connexion > Android Auto** :
   l'option **Android Auto sans fil** doit être activée.
2. Ouvre **Open Headunit** sur l'autoradio. La première fois, un écran d'accueil s'affiche :
   garde **Android Auto** et **Wi-Fi** cochés, **ne coche pas** « Mode autonome », puis avance jusqu'au bout.
   Le profil T8 a déjà tout réglé (mode **Natif**, Bluetooth, résolution 800x480, démarrage automatique).
3. Arrivé sur l'écran principal, une fenêtre Android demande d'**activer le Bluetooth et de rendre l'appareil
   visible** : touche **Autoriser**. C'est le Bluetooth « Android » de l'autoradio, différent de celui des appels.
4. Tout de suite (tu as 5 minutes), sur le Pixel : **Paramètres > Appareils connectés > Associer un nouvel appareil**.
   Choisis le **nouveau nom qui vient d'apparaître** (pas celui que tu utilises pour les appels ; ça peut être
   « Topway », « T8 », « Android »…). Accepte le code sur les deux écrans.
5. **Ferme puis rouvre Open Headunit** (ou touche son bouton Wi-Fi). Déverrouille le Pixel :
   accepte les fenêtres d'Android Auto (première connexion, autorisations).
6. Attends 2 minutes, appli ouverte. Si Android Auto s'affiche : c'est gagné, il se reconnectera seul à chaque démarrage.
   Si la fenêtre de l'étape 3 ne vient pas, ou si aucun nouveau nom n'apparaît sur le Pixel, passe à la partie 3.

## 3. Si l'essai A échoue : envoyer le journal

Dans Open Headunit : **Paramètres > Exporter les journaux**, puis partage le fichier (Gmail, Drive…) et
glisse-le dans la conversation Claude. La ligne `T8Diag` dit tout de suite si le Bluetooth de l'autoradio
est utilisable par l'appli ou caché derrière un module du fabricant.

## 4. Essai B — sans Bluetooth (mode Serveur Headunit)

Marche même si le Bluetooth de l'autoradio est inutilisable, mais demande un geste sur le Pixel à chaque trajet.

1. Sur le Pixel, une seule fois : **Paramètres > Appareils connectés > Préférences de connexion > Android Auto**,
   descends jusqu'à **Version** et touche-la 10 fois, puis accepte : le mode développeur est activé.
2. À chaque trajet : menu **⋮ > Démarrer le serveur de l'unité principale** (Start head unit server),
   puis active le **Partage de connexion**.
3. Sur l'autoradio : Open Headunit > **Paramètres > Mode sans fil > Serveur Headunit**,
   **Méthode de connexion > Hotspot téléphone**, et active **Chercher le point d'accès automatiquement**.
4. L'autoradio rejoint le Wi-Fi du Pixel et Android Auto s'affiche.

## Pour l'assistant (Mac, facultatif)

Si l'autoradio accepte adb par Wi-Fi (port 5555) : `tools/t8/t8.sh connect`, puis `diag`, `install`, `optimise`
(réversible avec `restore`). Le Mac doit être sur le même Wi-Fi (partage de connexion du Pixel).
