#!/usr/bin/env bash
# The release runner keeps the keyring in tmpfs. No Gradle code runs here.
set -euo pipefail
version=${GITHUB_REF_NAME#v}
[[ "$version" =~ ^[0-9]+\.[0-9]+\.[0-9]+$ ]]
[[ -n "${SIGNING_KEY_ID:?Missing signing key ID}" ]]
umask 077
export GNUPGHOME
GNUPGHOME=$(mktemp -d "${TMPDIR:-/dev/shm}/signal-gpg.XXXXXXXX")
trap 'gpgconf --kill gpg-agent || true; rm -rf "$GNUPGHOME"' EXIT
printf '%s' "${SIGNING_KEY_BASE64:?Missing signing key}" | base64 --decode | gpg --batch --import
unset SIGNING_KEY_BASE64

cd staging
files=()
shopt -s nullglob
for module in signal signal-{jvm,js,wasm-js,wasm-wasi,linuxx64,mingwx64,macosarm64,macosx64,iosarm64,iossimulatorarm64}; do
  prefix="io/github/fenrur/$module/$version/$module-$version"
  [[ -s "$prefix.pom" && -s "$prefix.module" && ( -s "$prefix.jar" || -s "$prefix.klib" ) ]] ||
    { echo "Incomplete publication for $module"; exit 1; }
  for file in "$prefix"*.{pom,module,jar,klib,json}; do
    [[ -s "$file" && ! -L "$file" ]]
    for algorithm in md5 sha1 sha256 sha512; do
      sum="$file.$algorithm"
      [[ -s "$sum" ]]
      files+=("$sum")
    done
    printf '%s\n' "${SIGNING_PASSWORD-}" | gpg --batch --pinentry-mode loopback --passphrase-fd 0 \
      --local-user "$SIGNING_KEY_ID" --armor --detach-sign "$file"
    files+=("$file" "$file.asc")
  done
done
# Only include signed products and their checksums, never repository metadata.
zip -q -X ../central-bundle.zip "${files[@]}"
