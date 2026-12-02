#!/bin/bash
# Crée la clé de signature de l'application : RSA 4096, valable 10 000 jours (repris du budget planner).
# À lancer UNE FOIS, par vous, sur votre machine : le fichier et les mots de passe ne passent par aucun outil tiers.
#
#   scripts/create-signing-key.sh [dossier]     # défaut : ~/appli-couple-signature
#
# Le script écrit le fichier de clé et un fichier des quatre secrets à saisir dans GitHub (Settings >
# Environments > release > Environment secrets) ; rien de secret n'est affiché à l'écran. Rangez ensuite
# le fichier ET les mots de passe dans un gestionnaire de mots de passe : perdre la clé interdit toute mise à jour
# par-dessus l'installation existante.
set -euo pipefail
# Tout fichier créé ici n'est lisible que par vous, dès sa création.
umask 077

dir="${1:-$HOME/appli-couple-signature}"
alias="appli-couple"
file="$dir/appli-couple.jks"

if [ -e "$file" ]; then
  echo "Une clé existe déjà : $file. Elle ne se remplace jamais (les mises à jour cesseraient de s'installer)." >&2
  exit 1
fi
command -v keytool > /dev/null || { echo "keytool introuvable : installez un JDK." >&2; exit 1; }
command -v openssl > /dev/null || { echo "openssl introuvable." >&2; exit 1; }

mkdir -p "$dir"
chmod 700 "$dir"
secrets="$dir/secrets-github.txt"
password="$(openssl rand -hex 24)"

# Le mot de passe passe par l'environnement de keytool, pas par sa ligne de commande (visible dans `ps`).
STORE_PASSWORD="$password" keytool -genkeypair -keystore "$file" -alias "$alias" -keyalg RSA -keysize 4096 \
  -validity 10000 -dname "CN=Appli de couple" -storepass:env STORE_PASSWORD -keypass:env STORE_PASSWORD > /dev/null
chmod 600 "$file"

# Les secrets vont dans un fichier lisible par vous seul, pas à l'écran (défilement du terminal, enregistrements).
base64 -i "$file" 2> /dev/null | tr -d '\n' > "$dir/keystore.base64" || base64 -w0 "$file" > "$dir/keystore.base64"
{
  echo "ANDROID_KEYSTORE_PASSWORD=$password"
  echo "ANDROID_KEY_ALIAS=$alias"
  echo "ANDROID_KEY_PASSWORD=$password"
  echo "ANDROID_KEYSTORE_BASE64 : contenu du fichier keystore.base64 (une seule ligne)"
} > "$secrets"
chmod 600 "$secrets" "$dir/keystore.base64"

echo "Clé créée : $file"
echo
echo "Secrets à créer dans GitHub (Settings > Environments > release > Environment secrets) :"
echo "  lisez-les dans : $secrets   (et $dir/keystore.base64 pour ANDROID_KEYSTORE_BASE64)"
echo
echo "Une fois les quatre secrets saisis et la clé rangée dans votre gestionnaire de mots de passe :"
echo "  rm \"$secrets\" \"$dir/keystore.base64\"     # ne laissez pas les secrets sur le disque"
echo
echo "Empreinte du certificat (à noter, elle identifie vos APK) :"
STORE_PASSWORD="$password" keytool -list -v -keystore "$file" -alias "$alias" -storepass:env STORE_PASSWORD | grep -E "SHA256:"
