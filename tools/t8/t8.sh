#!/bin/bash
# Outils Mac -> autoradio T8 par Wi-Fi (pas de câble). Usage : ./t8.sh connect|diag|install APK|optimise|restore [IP]
set -u
ADB="${ADB:-$HOME/android-tools/platform-tools/adb}"
PKG=com.andrerinas.headunitrevived
IP_FILE="$HOME/.t8-ip"

find_ip() {
  [ -n "${1:-}" ] && { echo "$1"; return; }
  [ -s "$IP_FILE" ] && { cat "$IP_FILE"; return; }
  # Partage de connexion du Pixel : les voisins du sous-réseau, sauf la passerelle (le téléphone).
  local gw; gw=$(route -n get default 2>/dev/null | awk '/gateway/{print $2}')
  for ip in $(arp -an | grep -o '([0-9.]*)' | tr -d '()' | grep -v "^$gw$"); do
    nc -z -G 1 "$ip" 5555 2>/dev/null && { echo "$ip"; return; }
  done
}

connect() {
  local ip; ip=$(find_ip "${1:-}")
  [ -z "$ip" ] && { echo "Autoradio introuvable sur le port 5555 (adb Wi-Fi fermé ?). Donne l'IP : ./t8.sh connect 192.168.x.y"; return 1; }
  "$ADB" connect "$ip:5555" | grep -q connected && echo "$ip" > "$IP_FILE" && echo "Connecté à $ip" || { echo "Échec adb sur $ip:5555"; return 1; }
}

sh_() { "$ADB" -s "$(cat "$IP_FILE"):5555" shell "$@"; }

diag() {
  local out="t8-diag-$(date +%Y%m%d-%H%M).txt"
  {
    echo "== id"; sh_ id
    echo "== props"; sh_ getprop | grep -i -E 'bt|blue|goc|wifi|p2p|hardware|board|platform|build\.(type|tags|display)|adb|debuggable|secure|product'
    echo "== bt nodes"; sh_ 'ls -l /dev/goc* /dev/rf_serial /dev/zj_bt_serial /dev/auto_serial /dev/ttyS* /dev/socket/ 2>&1; ls /system/bin /vendor/bin 2>/dev/null | grep -i -E "goc|bt|blue|zlink"'
    echo "== features"; sh_ pm list features | grep -i -E 'bluetooth|wifi'
    echo "== packages"; sh_ pm list packages -f | grep -i -E 'bt|blue|goc|zlink|carplay|gearhead|projection|headunit|topway|\.tw\.'
    echo "== bluetooth"; sh_ dumpsys bluetooth_manager | head -80
    echo "== wifi p2p"; sh_ dumpsys wifip2p | head -60
    echo "== memoire/cpu"; sh_ 'cat /proc/meminfo | head -5; cat /proc/loadavg; dumpsys cpuinfo | head -25'
    echo "== app"; sh_ dumpsys package $PKG | grep -E 'versionName|granted=false' | head -40
    echo "== logcat"; "$ADB" -s "$(cat "$IP_FILE"):5555" logcat -d -t 5000 | grep -i -E 'T8Diag|T8Profile|NativeAA|Bluetooth|WifiP2p|rfcomm|AapService|LogExporter' | tail -600
  } > "$out" 2>&1
  echo "Diagnostic écrit dans $out"
}

install_apk() {
  "$ADB" -s "$(cat "$IP_FILE"):5555" install -r -g "$1" 2>&1 | tail -2 | grep -q Success && { echo "Installé"; return; }
  echo "Signature différente : désinstallation de l'ancienne version (réglages perdus), puis installation."
  "$ADB" -s "$(cat "$IP_FILE"):5555" uninstall $PKG >/dev/null; "$ADB" -s "$(cat "$IP_FILE"):5555" install -g "$1"
}

optimise() {
  # ./t8.sh restore remet les animations et réactive l'appli Google Android Auto.
  sh_ settings put global window_animation_scale 0.5
  sh_ settings put global transition_animation_scale 0.5
  sh_ settings put global animator_duration_scale 0.5
  sh_ dumpsys deviceidle whitelist +$PKG
  sh_ cmd appops set $PKG RUN_IN_BACKGROUND allow
  sh_ cmd appops set $PKG SYSTEM_ALERT_WINDOW allow
  for p in ACCESS_FINE_LOCATION ACCESS_COARSE_LOCATION RECORD_AUDIO READ_PHONE_STATE READ_CONTACTS CALL_PHONE READ_EXTERNAL_STORAGE WRITE_EXTERNAL_STORAGE; do
    sh_ pm grant $PKG android.permission.$p 2>/dev/null
  done
  # L'appli Google « Android Auto » de l'autoradio affiche « téléphone plus compatible » : on la masque.
  sh_ pm list packages | grep -q com.google.android.projection.gearhead && sh_ pm disable-user --user 0 com.google.android.projection.gearhead
  echo "Optimisation appliquée"
}

restore() {
  for k in window_animation_scale transition_animation_scale animator_duration_scale; do sh_ settings put global $k 1; done
  sh_ pm enable com.google.android.projection.gearhead 2>/dev/null
  sh_ dumpsys deviceidle whitelist -$PKG >/dev/null
  echo "Réglages d'origine remis"
}

# Sans adb : la liaison intégrée à l'appli T8 (port 8765, code affiché sur l'autoradio).
# ./t8.sh remote IP CODE diag|log|probe   ou   ./t8.sh remote IP CODE sh 'commande'
remote() {
  local ip="${1:-}" code="${2:-}" what="${3:-diag}"
  [ -z "$ip" ] || [ -z "$code" ] && { echo "Usage : $0 remote IP CODE diag|log|probe|sh 'commande'"; return 1; }
  shift 3 2>/dev/null || shift $#
  local data=(--data-urlencode "code=$code")
  [ "$what" = sh ] && data+=(--data-urlencode "cmd=$*")
  curl -sS --connect-timeout 5 --max-time 45 -w '\n[HTTP %{http_code}]\n' -G "http://$ip:8765/$what" "${data[@]}" || {
    echo "Autoradio injoignable sur $ip:8765. Vérifie : même Wi-Fi que le Mac (ping $ip), Open Headunit ouverte au" >&2
    echo "premier plan, et sur macOS l'accès « Réseau local » autorisé pour le terminal (Réglages > Confidentialité)." >&2
    return 1
  }
}

# Envoie l'APK par la liaison, compare l'empreinte, puis ouvre l'écran d'installation d'Android sur l'autoradio.
# L'utilisateur touche « Installer » : Android 9 ne laisse pas une appli ordinaire installer sans ce geste.
update() {
  local ip="${1:-}" code="${2:-}" apk="${3:-}"
  [ -f "$apk" ] || { echo "Usage : $0 update IP CODE fichier.apk"; return 1; }
  local dst="/sdcard/Download/$(basename "$apk")" sum; sum=$(shasum -a 256 "$apk" | cut -d' ' -f1)
  case "$dst" in *[!A-Za-z0-9._/-]*) echo "Nom de fichier refusé : lettres, chiffres, point et tiret seulement"; return 1;; esac
  # un seul essai avec un mauvais code : au bout de 10, l'appli ferme la liaison
  remote "$ip" "$code" sh true | grep -q '\[exit 0\]' || { echo "Autoradio injoignable ou code refusé : rien envoyé"; return 1; }
  # la liaison coupe à 30 s ; « cat » côté autoradio, car nc seul s'arrête en route quand son entrée est fermée
  remote "$ip" "$code" sh "timeout 28 toybox nc -p 8766 -l sh -c 'cat > $dst'" >/dev/null &
  sleep 2
  nc -G 5 -w 5 "$ip" 8766 < "$apk"; wait
  remote "$ip" "$code" sh "sha256sum $dst" | grep -q "$sum" || { remote "$ip" "$code" sh "rm -f $dst" >/dev/null; echo "Envoi raté ou non vérifié : fichier effacé de l'autoradio, relance la commande"; return 1; }
  echo "Envoyé et vérifié : $dst"
  remote "$ip" "$code" sh "am start --user 0 -a android.intent.action.VIEW -t application/vnd.android.package-archive -d file://$dst"
}

case "${1:-}" in
  remote) shift; remote "$@";;
  update) shift; update "$@";;
  connect) connect "${2:-}";;
  diag) diag;;
  install) install_apk "$2";;
  optimise) optimise;;
  restore) restore;;
  *) echo "Usage : $0 remote IP CODE diag|log|probe|sh 'cmd' | update IP CODE fichier.apk | connect [IP] | diag | install fichier.apk | optimise | restore"; exit 1;;
esac
