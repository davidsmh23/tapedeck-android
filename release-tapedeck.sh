#!/usr/bin/env bash
set -euo pipefail

REPO=davidsmh23/tapedeck-android
KS="$HOME/.adminpanel-release.jks"
TAG=v1.0.0

cd ~/docker/tapedeck-android

# 1. remoto y push (si el remoto ya existe, solo actualiza la URL)
git remote get-url origin >/dev/null 2>&1 \
  && git remote set-url origin "https://github.com/$REPO.git" \
  || git remote add origin "https://github.com/$REPO.git"
git push -u origin main

# 2. secretos de firma (mismo keystore que admin-panel)
read -rsp "KEYSTORE_PASSWORD: " KP; echo
read -rp  "KEY_ALIAS: " KA
read -rsp "KEY_PASSWORD: " KEYP; echo

base64 -w0 "$KS"      | gh secret set KEYSTORE_B64      -R "$REPO"
printf %s "$KP"       | gh secret set KEYSTORE_PASSWORD -R "$REPO"
printf %s "$KA"       | gh secret set KEY_ALIAS         -R "$REPO"
printf %s "$KEYP"     | gh secret set KEY_PASSWORD      -R "$REPO"

# 3. tag -> dispara el workflow y publica la Release
git tag "$TAG"
git push origin "$TAG"

# 4. seguir el build y descargar la APK
sleep 8
RUN=$(gh run list -R "$REPO" --limit 1 --json databaseId -q '.[0].databaseId')
gh run watch "$RUN" -R "$REPO" --exit-status
gh release download "$TAG" -R "$REPO" -p Tapedeck.apk -D ~/Descargas --clobber
echo "Listo: ~/Descargas/Tapedeck.apk"
