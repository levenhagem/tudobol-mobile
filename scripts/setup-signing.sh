#!/usr/bin/env bash
set -euo pipefail
umask 077
repo=levenhagem/tudobol-mobile
command -v gh >/dev/null
command -v keytool >/dev/null
gh auth status
backup="$HOME/tudobol-signing-backup"
mkdir -p "$backup"
if [[ ! -f "$backup/tudobol.jks" ]]; then
  if gh secret list --repo "$repo" | grep -q '^TUDOBOL_KEYSTORE_BASE64'; then
    echo "Existing signing secret detected. Restore the original backup instead of generating a new key."
    exit 1
  fi
  openssl rand -hex 24 > "$backup/password.txt"
  password=$(cat "$backup/password.txt")
  keytool -genkeypair -keystore "$backup/tudobol.jks" -storetype JKS -alias tudobol -keyalg RSA -keysize 3072 -validity 10000 -dname "CN=Tudobol Mobile" -storepass "$password" -keypass "$password"
fi
base64 -w0 "$backup/tudobol.jks" | gh secret set TUDOBOL_KEYSTORE_BASE64 --repo "$repo"
gh secret set TUDOBOL_KEY_PASSWORD --repo "$repo" < "$backup/password.txt"
echo "Signing configured. Keep the backup private and download it before deleting this environment."
echo "Backup: $backup"
gh workflow run android.yml --repo "$repo" --ref main
