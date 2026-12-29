#!/usr/bin/env bash
# Creates the key that signs MeVsMe, once and for all. Never replaces an existing key:
# with another key, the phones refuse the updates and the app must be uninstalled, which deletes its data.
set -euo pipefail
cd "$(dirname "$0")/.."
key="$HOME/.mevsme/mevsme-release.jks"
config="keystore.properties"

for f in "$key" "$config"; do
    if [ -e "$f" ]; then echo "$f already exists: nothing done." >&2; exit 1; fi
done

read -rsp "Choose a password (12 characters or more): " password; echo
read -rsp "Same password again: " again; echo
[ "$password" = "$again" ] || { echo "The two passwords differ: nothing done." >&2; exit 1; }
LC_ALL=C
if ! [[ "$password" =~ ^[[:graph:]]{12,}$ ]] || [[ "$password" == *\\* ]]; then
    echo "Use 12 characters or more, without space, accent or backslash: nothing done." >&2; exit 1
fi

umask 077
mkdir -p "$(dirname "$key")"
PASSWORD="$password" keytool -genkeypair -keystore "$key" -storetype PKCS12 -alias mevsme \
    -keyalg RSA -keysize 4096 -validity 36500 -dname "CN=MeVsMe" -storepass:env PASSWORD
printf 'storeFile=%s\nkeyAlias=mevsme\nstorePassword=%s\n' "$key" "$password" > "$config"

echo "Key created: $key"
echo "Now copy this file outside this computer, and keep the password in another place than the file."
