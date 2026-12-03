#!/usr/bin/env bash
# Creates the local Quill release keystore and keystore.properties.
#
# Both files are gitignored. The password is read without echo, used only for
# this key, and never printed. Keep a backup: losing the keystore means a new
# signing identity, and existing installs cannot update in place.
#
# Usage: scripts/setup-release-signing.sh [--force]
set -euo pipefail

root="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
keystore="$root/quill-release.jks"
properties="$root/keystore.properties"
key_alias="quill"

if [[ "${1:-}" == "--force" ]]; then
  :
elif [[ -e "$keystore" || -e "$properties" ]]; then
  echo "Refusing to overwrite existing signing files (pass --force to replace them)." >&2
  exit 1
fi

if [[ -n "${JAVA_HOME:-}" && -x "$JAVA_HOME/bin/keytool" ]]; then
  keytool_bin="$JAVA_HOME/bin/keytool"
elif [[ -x "$HOME/Android/jdk-17/bin/keytool" ]]; then
  keytool_bin="$HOME/Android/jdk-17/bin/keytool"
elif [[ -x "$HOME/android-studio/jbr/bin/keytool" ]]; then
  keytool_bin="$HOME/android-studio/jbr/bin/keytool"
elif [[ -x "/opt/android-studio/jbr/bin/keytool" ]]; then
  keytool_bin="/opt/android-studio/jbr/bin/keytool"
else
  keytool_bin="$(command -v keytool || true)"
fi
if [[ -z "$keytool_bin" ]]; then
  echo "keytool not found. Set JAVA_HOME to a JDK installation (for example $HOME/Android/jdk-17)." >&2
  exit 1
fi

printf 'Store password (20+ random characters recommended): '
IFS= read -r -s store_password
printf '\nRepeat password: '
IFS= read -r -s confirm_password
printf '\n'

if [[ "$store_password" != "$confirm_password" ]]; then
  echo "Passwords do not match." >&2
  exit 1
fi
if (( ${#store_password} < 12 )); then
  echo "Use at least 12 characters; 20-32 random characters is recommended." >&2
  exit 1
fi
case "$store_password" in
  *\\*)
    echo "Avoid backslashes: Java properties files treat them as escapes." >&2
    exit 1
    ;;
  *' '*)
    echo "Avoid spaces: properties values are easier to keep verbatim without them." >&2
    exit 1
    ;;
esac

umask 077
export QUILL_STORE_PASS="$store_password"
"$keytool_bin" -genkeypair -v \
  -keystore "$keystore" \
  -alias "$key_alias" \
  -keyalg RSA \
  -keysize 4096 \
  -validity 10000 \
  -dname "CN=Quill Release, O=Quill, C=IR" \
  -storepass:env QUILL_STORE_PASS \
  -keypass:env QUILL_STORE_PASS

{
  printf 'storeFile=%s\n' "quill-release.jks"
  printf 'storePassword=%s\n' "$store_password"
  printf 'keyAlias=%s\n' "$key_alias"
  printf 'keyPassword=%s\n' "$store_password"
} > "$properties"

chmod 600 "$keystore" "$properties"
"$keytool_bin" -list -keystore "$keystore" -storepass:env QUILL_STORE_PASS >/dev/null
unset QUILL_STORE_PASS

echo
echo "Created $keystore and $properties (mode 600)."
echo "Back both files up somewhere safe."
echo
echo "GitHub Actions secrets:"
echo "  QUILL_KEYSTORE_BASE64  -> base64 -w0 quill-release.jks"
echo "  QUILL_STORE_PASSWORD   -> cat keystore.properties (storePassword)"
echo "  QUILL_KEY_ALIAS        -> $key_alias"
echo "  QUILL_KEY_PASSWORD     -> same value as QUILL_STORE_PASSWORD"
