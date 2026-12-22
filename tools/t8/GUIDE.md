# Android Auto sans fil sur l'autoradio T8 — guide pas à pas (v6)

Matériel : autoradio OCTOPUS-CORE T8 (Android 9, 2 Go) dans la DS3, téléphone Google Pixel 8a.
Aucun câble : l'autoradio n'a pas de prise USB.

## L'essentiel en 30 secondes

L'appli **Open Headunit** (version T8 v6, compilée et réglée pour cet autoradio) affiche l'Android Auto du Pixel
sur l'écran. Il y a deux façons de la relier au Pixel :

- **A. Automatique** (Bluetooth puis Wi-Fi), comme ZLink : rien à faire à chaque trajet. Possible seulement si
  le Bluetooth « Android » de l'autoradio émet vraiment. Sur certains autoradios Allwinner, le Bluetooth est
  piloté par un module séparé et cette façon ne peut pas marcher. L'appli sait aussi passer par ce module quand
  il le permet (comme ZLink), et elle le vérifie seule.
- **B. Serveur Headunit** (Wi-Fi seul) : marche sans ce Bluetooth. **Un geste sur le Pixel à chaque trajet** :
  Google ne permet à aucune appli de le faire à ta place.

L'essai A dit en 5 minutes si la façon A est possible. Sinon, passe à l'essai B.
**Dans tous les cas, envoie-moi le journal (partie 3)** : il dit quel module Bluetooth a l'autoradio, et c'est
ce qu'il faut pour que l'appli passe par ce module comme ZLink.

L'icône « Android Auto » de l'autoradio est l'appli Google pour téléphones : **ne l'ouvre jamais**, c'est elle
qui dit « Ce téléphone n'est plus compatible ».

## 1. Installer la v6 (5 minutes, une seule fois)

1. Sur le Pixel : active le **Partage de connexion** (point d'accès Wi-Fi).
2. Sur l'autoradio : connecte le Wi-Fi au point d'accès du Pixel. S'il n'apparaît pas : le Wi-Fi de l'autoradio
   ne capte sans doute que le 2,4 GHz. Sur le Pixel, dans les réglages du point d'accès Wi-Fi, choisis
   **2,4 GHz** dans **Vitesse et compatibilité** (ou active **Étendre la compatibilité**).
3. Avant la voiture, sur le Mac : mets `OpenHeadunit-T8-v6.apk` (dossier Téléchargements) dans ton Google Drive.
   Sur l'autoradio, ouvre Google Drive (appli ou navigateur, connecté à ton compte) et touche le fichier.
4. Télécharge-le, puis ouvre le fichier et touche **Installer**. Si Android demande
   d'autoriser les « sources inconnues », accepte pour le navigateur.
   Si Android répond « Application non installée » ou parle de conflit : désinstalle l'appli « Open Headunit »
   ou « Headunit Revived » déjà présente (Paramètres > Applications), puis recommence. Les versions v3 à v5,
   elles, sont mises à jour sans rien désinstaller.
5. Sur le Pixel, coupe le Partage de connexion. Sur l'autoradio (Paramètres Android > Wi-Fi), **oublie** ce
   Wi-Fi : s'il s'y raccroche, l'essai A échoue.

## 2. Essai A — connexion automatique (5 minutes)

1. Sur le Pixel : **Bluetooth** et **Wi-Fi** allumés, Partage de connexion coupé. Dans **Paramètres >
   Appareils connectés > Préférences de connexion > Android Auto**, active **Android Auto sans fil** si l'option
   existe.
2. Ouvre **Open Headunit** sur l'autoradio. Écran d'accueil : garde **Android Auto** et **Wi-Fi** cochés,
   **ne coche pas** « Mode autonome », puis avance jusqu'au bout. Le profil T8 a déjà réglé le mode natif, le
   Bluetooth, 30 images/s et le démarrage automatique. L'écran d'accueil choisit la résolution et le mode de
   vue qui conviennent à l'écran.
3. Sur l'écran principal, une fenêtre Android demande d'**activer le Bluetooth et de rendre l'appareil
   visible** : touche **Autoriser**. C'est le Bluetooth « Android » de l'autoradio, pas celui des appels.
4. Dans les 5 minutes, sur le Pixel : **Paramètres > Appareils connectés > Associer un nouvel appareil**.
   Cherche un **nouveau nom** (pas celui des appels ; ça peut être « T8 », « Topway », « astar », « Android »…).
   Accepte le code sur les deux écrans.
5. Résultat :
   - **Un nouveau nom est apparu et l'association a réussi** : l'appli relance le sans-fil toute seule.
     Déverrouille le Pixel et accepte les fenêtres d'Android Auto. Android Auto s'affiche en 1 à 2 minutes.
     C'est gagné : il se reconnectera seul à chaque démarrage. Sinon, ferme puis rouvre Open Headunit.
   - **Aucun nouveau nom en 2 minutes**, ou l'écran principal d'Open Headunit affiche **« Le sans fil natif
     ne peut pas fonctionner sur cet autoradio »** : le Bluetooth Android de cet autoradio n'émet pas. Aucun
     réglage n'y change rien : passe à l'essai B, et envoie-moi le journal (partie 3).

## 3. Envoyer le journal (utile dans tous les cas)

Dans Open Headunit : **Paramètres > Exporter les journaux**, puis partage le fichier (Gmail, Drive…) et
glisse-le dans la conversation Claude. La ligne `T8Diag` dit quel Bluetooth et quel Wi-Fi a l'autoradio.

## 4. Essai B — Serveur Headunit (sans le Bluetooth de l'autoradio)

Une seule fois, sur le Pixel : **Paramètres > Appareils connectés > Préférences de connexion > Android Auto**,
descends jusqu'à **Version**, touche-la 10 fois et accepte : le mode développeur d'Android Auto est activé.

Puis choisis **B1** (le moins de gestes) ou **B2**.

**B1 — le Pixel rejoint le Wi-Fi de l'autoradio (recommandé)**
1. Une fois, sur l'autoradio : **Paramètres Android > Réseau et Internet > Point d'accès et partage de
   connexion > Point d'accès Wi-Fi** (le chemin peut varier un peu selon l'autoradio), active-le.
   Note son nom et son mot de passe.
2. Une fois, sur le Pixel : connecte-toi à ce Wi-Fi. S'il signale « pas d'accès à Internet », choisis de
   **rester connecté** (et de ne plus demander si c'est proposé). Le Pixel garde Internet par les données mobiles.
3. Une fois, dans Open Headunit : **Paramètres > Mode sans fil > Recherche auto (Serveur Headunit)**,
   **Mode serveur > Auto**, **Méthode de connexion > Hotspot unité**.
4. **À chaque trajet**, sur le Pixel : **Android Auto > ⋮ > Démarrer le serveur de l'unité principale**.
   L'autoradio trouve le Pixel tout seul et Android Auto s'affiche.

Si le point d'accès de l'autoradio est éteint après avoir coupé puis remis le contact, rallume-le (étape 1)
ou passe à B2.

**B2 — l'autoradio rejoint le partage de connexion du Pixel**
1. Une fois, dans Open Headunit : **Paramètres > Mode sans fil > Recherche auto (Serveur Headunit)**,
   **Mode serveur > Auto**, **Méthode de connexion > Hotspot téléphone**, et active **Chercher le point
   d'accès automatiquement**.
2. **À chaque trajet**, sur le Pixel : active le **Partage de connexion** (en 2,4 GHz, voir partie 1), puis
   **Android Auto > ⋮ > Démarrer le serveur de l'unité principale**.

## Liaison Mac → autoradio (pour que Claude travaille dessus)

1. **Pendant toute la séance**, rallume le **Partage de connexion** du Pixel (en 2,4 GHz, voir partie 1) et
   connecte-y l'autoradio **et** le Mac.
2. Ouvre Open Headunit et **laisse-la au premier plan** pendant que Claude travaille. Une fenêtre
   **« Liaison Mac (Claude) »** affiche une **adresse** (par exemple `10.84.2.7`), le port 8765 et un **code**
   comme `ABCD-EFGH`. Écris l'adresse et le code dans la conversation Claude. Si deux adresses s'affichent,
   donne la première. Touche ensuite **OK** (la demande Bluetooth arrive après).
   - Fenêtre ratée : ferme complètement l'appli et rouvre-la. Elle revient à chaque ouverture tant que la
     liaison n'a jamais servi ; le code, lui, ne change pas.
   - « pas encore de Wi-Fi » : connecte d'abord l'autoradio au partage de connexion, puis rouvre l'appli.
3. Claude lance depuis le Mac : `tools/t8/t8.sh remote ADRESSE CODE diag` (ou `log`, `probe`, `sh 'commande'`).
   La première fois, macOS peut demander d'autoriser l'accès au **Réseau local** pour l'appli Claude ou le
   Terminal : accepte (Réglages Système > Confidentialité et sécurité > Réseau local).
4. Si le Mac ne joint pas l'autoradio alors que les deux sont sur le partage du Pixel, le Pixel isole peut-être
   ses appareils. Autre façon : active le **Point d'accès Wi-Fi de l'autoradio** (partie 4, B1), connecte-y le
   Mac, puis rouvre l'appli : elle affiche la nouvelle adresse.

**Mise à jour sans Google Drive :** `tools/t8/t8.sh update ADRESSE CODE fichier.apk` envoie l'APK dans **Download** sur
l'autoradio et vérifie qu'elle est intacte. À partir de la v12, l'écran d'installation s'ouvre seul : touche
**Installer** (la première fois, Android demande d'autoriser Open Headunit à installer des applis). Avant la v12 :
ouvre l'explorateur de fichiers de l'autoradio, dossier Download, et touche l'APK.

**Limite connue (constatée par l'utilisateur) :** le Pixel ne peut pas être connecté à l'autoradio en **Wi-Fi et en
Bluetooth en même temps**. Pendant la liaison Mac (Wi-Fi), l'appairage Bluetooth n'est donc pas disponible : on
fait le diagnostic d'abord, puis on coupe le Wi-Fi pour tester le Bluetooth. Le Mac, lui, doit rester sur un
réseau avec Internet pour que Claude puisse travailler.

Sécurité : l'appli répond seulement aux appareils du même Wi-Fi, avec le bon code, et bloque tout après
10 codes faux (rouvrir l'appli débloque). Les commandes tournent avec les droits de l'appli, jamais en root.
Pour couper la liaison après la séance : redémarre l'autoradio, ou arrête Open Headunit (Paramètres Android > Applications > Forcer l'arrêt).

Si l'autoradio accepte adb par Wi-Fi (port 5555) : `tools/t8/t8.sh connect`, puis `diag`, `install`, `optimise`
(`restore` remet les animations et l'appli Google « Android Auto » ; le reste est sans danger). Le Mac doit
être sur le même Wi-Fi (partage de connexion du Pixel).

## 5. Problèmes possibles et solutions

Du plus probable au moins probable. « Paramètres » = les paramètres **d'Open Headunit**, sauf mention contraire.

**Essai A : le Pixel est associé mais Android Auto ne s'affiche pas.**
1. Sur le Pixel, roue dentée à côté du nom de l'autoradio : laisse **Appels téléphoniques** activé
   (Android Auto en a besoin pour démarrer).
2. Le Pixel accepte peu d'appareils audio Bluetooth à la fois : déconnecte écouteurs ou montre.
3. Ferme puis rouvre Open Headunit, Pixel déverrouillé.

**Essai A : Wi-Fi Direct ne se connecte jamais, ou l'autoradio redémarre tout seul.**
Fréquent sur les puces Allwinner. **Paramètres > Transport réseau > Point d'accès**, et active
**Activer automatiquement le point d'accès**. Le Pixel rejoint alors le Wi-Fi de l'autoradio.

**L'image saccade, se fige ou le son coupe.**
1. Wi-Fi et Bluetooth se partagent la bande 2,4 GHz de l'autoradio : sur le Pixel, roue dentée du module
   d'appels de l'autoradio, désactive **Audio multimédia** (garde **Appels téléphoniques**). Pendant Android
   Auto, la musique passe par le Wi-Fi.
2. Garde **Limite de FPS** à **30** et **Codec vidéo** sur **H.264**.
3. **Mode de vue > SurfaceView** : le plus rapide. Si l'image reste noire, reviens au mode précédent.
   L'appli propose aussi d'elle-même SurfaceView quand l'image se fige.
4. Laisse **Forcer le décodage logiciel** désactivé.
5. Ferme les autres applis : l'autoradio n'a que 2 Go de mémoire.

**Pas de son, ou le son reste sur la radio FM.**
Vérifie **Sortie audio** activée. Après un passage par l'écran de l'autoradio, reviens dans Open Headunit :
l'appli redemande les haut-parleurs. Sinon choisis une fois la source musique de l'autoradio, puis reviens.

**Le son grésille ou arrive en retard.**
**Sortie AAudio** désactivée, **Multiplicateur de latence audio** à 16x (défaut) ou plus.
Volume : bouton de l'autoradio. Guidage trop fort ou trop faible : **Décalage du volume audio**.

**Ça ne se reconnecte pas tout seul après le contact (essai A).**
Compte 30 s à 1 min (sortie de veille, puis Bluetooth, puis Wi-Fi). Vérifie **Démarrage automatique** :
**Démarrer au lancement du système** et **Démarrer à l'allumage de l'écran** activés. Si l'autoradio a un
réglage qui ferme les applis en veille, mets Open Headunit en exception.

**Les appels.**
Le son des appels passe par le Bluetooth **d'appels** de l'autoradio, pas par Open Headunit. Garde le Pixel
associé à ce module. Si tu n'entends rien pendant un appel, touche sur le Pixel le bouton de sortie audio de
l'appel et choisis le module d'appels. « Ok Google » inaudible : dans **Paramètres du microphone**, essaie
**Source d'entrée du microphone > Défaut (Le système décide)**, ou désactive **Microphone de l'autoradio**.

**Les boutons au volant.**
1. Ils doivent d'abord marcher **sans** Open Headunit (volume, piste suivante sur la radio). Sinon c'est le
   boîtier Raise : dans les réglages voiture/CANBUS de l'autoradio, garde le protocole **Raise**, choisis
   **45: Peugeot Models** (ou un modèle Citroën/DS3), coupe le contact 10 s et teste. Un modèle à la fois.
2. Ensuite, dans Open Headunit : **Paramètres > Mappage des touches > Ajouter une association de touche**,
   appuie sur le bouton du volant, choisis **Piste suivante**, **Piste précédente**, **Commande vocale**,
   **Téléphone (Accepter)** ou **Fin d'appel (Refuser)**. Le volume reste géré par l'autoradio.
