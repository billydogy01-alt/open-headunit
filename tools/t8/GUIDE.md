# Android Auto sans fil sur l'autoradio T8 — guide pas à pas

Matériel : autoradio OCTOPUS-CORE T8 (Android 9) dans la DS3, téléphone Google Pixel 8a. Aucun câble.

Comment ça marche : le Pixel fait tourner Android Auto, l'autoradio l'affiche avec l'appli **Open Headunit**.
L'icône « Android Auto » de l'autoradio est l'appli Google pour téléphones : **ne l'ouvre jamais**, c'est elle qui
dit « Ce téléphone n'est plus compatible ».

## 1. Installer la bonne version (5 minutes, une seule fois)

1. Sur l'autoradio : **Paramètres > Applications**. Désinstalle **toutes** les applis nommées
   « Headunit Revived » ou « Open Headunit » (les anciennes versions bloquent l'installation).
2. Sur le Pixel : active le **Partage de connexion** (point d'accès Wi-Fi).
3. Sur l'autoradio : connecte le Wi-Fi au point d'accès du Pixel. S'il n'apparaît pas : le Wi-Fi de
   l'autoradio ne capte sans doute que le 2,4 GHz. Sur le Pixel, dans les réglages du point d'accès Wi-Fi,
   choisis **2,4 GHz** dans **Vitesse et compatibilité** (ou active **Étendre la compatibilité**).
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
(`restore` remet les animations et l'appli Google « Android Auto » ; le reste est sans danger). Le Mac doit être sur le même Wi-Fi (partage de connexion du Pixel).

## 5. Problèmes possibles et solutions

Du plus probable au moins probable. « Paramètres » = les paramètres **d'Open Headunit**, sauf mention contraire.

**Aucun nouveau nom n'apparaît sur le Pixel, ou la fenêtre « Autoriser » ne vient pas.**
Le Bluetooth « Android » de l'autoradio est caché derrière le module d'appels. Envoie le journal (partie 3)
et passe à l'essai B. Ne supprime jamais l'association du Pixel avec le module d'appels.

**Le Pixel est associé mais Android Auto ne s'affiche pas.**
1. Partage de connexion du Pixel **coupé**. Sur l'autoradio (Paramètres Android > Wi-Fi), **oublie** le Wi-Fi
   du Pixel utilisé à l'installation : s'il s'y raccroche, le Wi-Fi Direct échoue.
2. Sur le Pixel, engrenage à côté du nom de l'autoradio : laisse **Appels téléphoniques** activé
   (Android Auto en a besoin pour démarrer, même si les appels passent ailleurs).
3. Le Pixel accepte peu d'appareils audio Bluetooth à la fois : déconnecte écouteurs ou montre.
4. Ferme puis rouvre Open Headunit, Pixel déverrouillé. Le Wi-Fi « maison » du Pixel ne gêne pas.

**Wi-Fi Direct ne se connecte jamais, ou l'autoradio redémarre tout seul.**
Fréquent sur les puces Allwinner. **Paramètres > Transport réseau > Point d'accès**, et active
**Activer automatiquement le point d'accès** (sinon allume toi-même le point d'accès de l'autoradio dans
les paramètres Android avant de rouler). Le Pixel rejoint alors le Wi-Fi de l'autoradio.

**L'image saccade, se fige ou a du retard.**
Le Wi-Fi de l'autoradio est en 2,4 GHz : débit limité. Règle **Limite de FPS** sur **30**, garde
**Résolution** 800x480, **Codec vidéo** H.264 et **Réduire la vidéo sur une liaison 2,4 GHz** activé.
Laisse **Forcer le décodage logiciel** désactivé (le décodeur matériel est bien plus rapide ; ne l'active
que si l'image reste noire ou a de mauvaises couleurs). Si l'appli propose « La limiter à 30 fps ? », accepte.
Ferme les autres applis (2 Go de mémoire). Icônes trop petites ou trop grosses : **Densité de pixels (DPI)**.

**Pas de son, ou le son reste sur la radio FM.**
Vérifie **Sortie audio** activée. Après un passage par l'écran de l'autoradio, reviens dans Open Headunit :
l'appli redemande les haut-parleurs. Sinon choisis une fois la source musique de l'autoradio, puis reviens.

**Le son coupe, grésille ou arrive en retard.**
Coupures/grésillements : **Sortie AAudio** désactivée, **Multiplicateur de latence audio** à 16x (défaut)
ou plus, **Utiliser l'audio AAC** activé. Musique coupée pendant le guidage : active **Focus audio statique**.
Volume : bouton de l'autoradio. Guidage trop fort ou trop faible : **Décalage du volume audio**.

**Ça ne se reconnecte pas tout seul après le contact.**
Compte 30 s à 1 min (sortie de veille, puis Bluetooth, puis Wi-Fi). Vérifie **Démarrage automatique** :
**Démarrer au lancement du système** et **Démarrer à l'allumage de l'écran** activés. Si l'autoradio a un
réglage qui ferme les applis en veille, mets Open Headunit en exception. Sinon : rouvre l'appli, ou coupe et
rallume le Bluetooth du Pixel.

**Les appels.**
Le son des appels ne passe jamais par Open Headunit : il passe par le Bluetooth **d'appels** de l'autoradio.
Garde le Pixel associé aux deux. Si tu n'entends rien pendant un appel, touche sur le Pixel le bouton de sortie
audio de l'appel et choisis le module d'appels (le nom utilisé avant). « Ok Google » inaudible : dans
**Paramètres du microphone**, essaie **Source d'entrée du microphone > Défaut (Le système décide)**, ou désactive
**Microphone de l'autoradio** (le Pixel écoute alors lui-même).

**Les boutons au volant.**
1. Ils doivent d'abord marcher **sans** Open Headunit (volume, piste suivante sur la radio). Sinon c'est le
   boîtier Raise : dans les réglages voiture/CANBUS de l'autoradio, garde le protocole **Raise**, choisis
   **45: Peugeot Models** (ou un modèle Citroën/DS3), coupe le contact 10 s et teste. Un modèle à la fois.
2. Ensuite, dans Open Headunit : **Paramètres > Mappage des touches > Ajouter une association de touche**,
   appuie sur le bouton du volant, choisis **Piste suivante**, **Piste précédente**, **Commande vocale**,
   **Téléphone (Accepter)** ou **Fin d'appel (Refuser)**. Le volume reste géré par l'autoradio.

**Plan C : si les essais A et B échouent tous les deux.**
L'autoradio n'a pas de prise USB : pas de câble, et pas de boîtier « Android Auto sans fil » (AAWireless,
Motorola MA1, Carlinkit), car ils se branchent tous en USB.
1. **L'appli du fabricant.** Dans la liste des applis de l'autoradio, cherche « ZLink », « TLink » ou
   « Carlink ». Certaines font Android Auto sans fil en passant par le Bluetooth d'appels, celui
   qu'Open Headunit ne peut pas utiliser. Ferme Open Headunit, puis essaie-la avec le Bluetooth et le Wi-Fi
   du Pixel allumés.
2. **Le même service, sans Android Auto.**
   - GPS : Waze ou Google Maps installé sur l'autoradio (si le Play Store est présent), avec le Partage de
     connexion du Pixel. Dans Google Maps, télécharge à la maison la carte de ta région pour rouler sans données.
   - Musique : le Pixel envoie le son en Bluetooth à l'autoradio (sa source Bluetooth), ou Spotify /
     YouTube Music installé sur l'autoradio.
   - Appels : comme aujourd'hui, par le Bluetooth d'appels de l'autoradio.
   - Encore plus simple : le Pixel sur un support avec Google Maps, le son par le Bluetooth de l'autoradio.
