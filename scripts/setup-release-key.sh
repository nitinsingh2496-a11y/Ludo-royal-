#!/usr/bin/env bash
set -euo pipefail

echo "=============================================="
echo "  Ludo Royal — One-Time Release Key Setup"
echo "=============================================="

if ! command -v keytool >/dev/null 2>&1; then
  echo "Installing Java keytool..."
  sudo apt-get update -qq && sudo apt-get install -y -qq default-jre-headless
fi

if ! command -v gh >/dev/null 2>&1; then
  echo "GitHub CLI (gh) is required. Please run this inside GitHub Codespaces."
  exit 1
fi

KEYSTORE_FILE="/tmp/my-upload-key.jks"
rm -f "$KEYSTORE_FILE"

PASSWORD=$(openssl rand -base64 24 | tr -dc 'A-Za-z0-9' | head -c 20)

echo "Generating 2048-bit Android Release Upload Keystore..."
keytool -genkeypair -v \
  -keystore "$KEYSTORE_FILE" \
  -keyalg RSA \
  -keysize 2048 \
  -validity 10000 \
  -alias upload \
  -storepass "$PASSWORD" \
  -keypass "$PASSWORD" \
  -dname "CN=Nitin Singh, O=Ludo Royal, L=India, C=IN" >/dev/null 2>&1

KEYSTORE_B64=$(base64 -w 0 "$KEYSTORE_FILE" 2>/dev/null || base64 "$KEYSTORE_FILE" | tr -d '\n')

echo "Checking GitHub CLI permissions for saving encrypted Secrets..."
if ! gh secret set STORE_PASSWORD --body "$PASSWORD" 2>/dev/null; then
  echo ""
  echo "GitHub needs one-time permission to save your encrypted signing secrets."
  echo "Follow the short code prompt below, then press Enter:"
  unset GITHUB_TOKEN || true
  gh auth login -h github.com -p https -w -s repo,workflow
  gh secret set STORE_PASSWORD --body "$PASSWORD"
fi

gh secret set KEY_PASSWORD --body "$PASSWORD"
gh secret set RELEASE_KEYSTORE_BASE64 --body "$KEYSTORE_B64"

echo "Cleaning up temporary keystore file..."
rm -f "$KEYSTORE_FILE"

echo "Starting Ludo Royal Signed Release APK + AAB build on GitHub Actions..."
gh workflow run build-release.yml || true

echo ""
echo "=============================================="
echo "  DONE! Your encrypted signing key is saved!"
echo "  Open the 'Actions' tab in your repo to"
echo "  download 'Ludo-Royal-Release-APK' in ~3 min."
echo "=============================================="
