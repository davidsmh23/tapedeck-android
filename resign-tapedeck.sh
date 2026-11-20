#!/usr/bin/env bash
# Rehace los secretos de firma y relanza el build del tag. Uso: ./resign-tapedeck.sh [tag]
set -euo pipefail

REPO=davidsmh23/tapedeck-android
KS="$HOME/.adminpanel-release.jks"
TAG="${1:-v1.0.0}"

cd "$(dirname "$0")"

# 1. comprobar claves ANTES de subirlas (evita otro build fallido)
read -rsp "KEYSTORE_PASSWORD: " KP; echo
echo "Alias en el keystore:"
keytool -list -keystore "$KS" -storepass "$KP" 2>&1 | grep -E "trustedCertEntry|PrivateKeyEntry" \
  || { echo "Contraseña del almacén incorrecta."; exit 1; }
read -rp  "KEY_ALIAS (el de arriba): " KA
read -rsp "KEY_PASSWORD (Enter = igual que el almacén): " KEYP; echo
KEYP="${KEYP:-$KP}"
keytool -exportcert -keystore "$KS" -storepass "$KP" -alias "$KA" -keypass "$KEYP" >/dev/null 2>&1 \
  || { echo "Alias o contraseña de clave incorrectos."; exit 1; }
echo "Firma verificada."

# 2. secretos
base64 -w0 "$KS"  | gh secret set KEYSTORE_B64      -R "$REPO"
printf %s "$KP"   | gh secret set KEYSTORE_PASSWORD -R "$REPO"
printf %s "$KA"   | gh secret set KEY_ALIAS         -R "$REPO"
printf %s "$KEYP" | gh secret set KEY_PASSWORD      -R "$REPO"

# 3. relanzar el tag
git push origin ":refs/tags/$TAG" 2>/dev/null || true
git tag -f "$TAG"
git push origin "$TAG"

# 4. seguir el build y bajar la APK
sleep 8
RUN=$(gh run list -R "$REPO" --limit 1 --json databaseId -q '.[0].databaseId')
gh run watch "$RUN" -R "$REPO" --exit-status
mkdir -p ~/Descargas
gh release download "$TAG" -R "$REPO" -p Tapedeck.apk -D ~/Descargas --clobber
echo "Listo: ~/Descargas/Tapedeck.apk"
