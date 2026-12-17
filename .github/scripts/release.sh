#!/usr/bin/env bash
set -euo pipefail

tools="${ANDROID_HOME:?ANDROID_HOME is required}/build-tools/35.0.0"
apk="CourierHub.apk"
package="com.courierhub.launcher"
expected_cert="${COURIER_RELEASE_CERT_SHA256:?Configure the release certificate SHA-256}"
expected_cert="${expected_cert//:/}"
expected_cert="${expected_cert,,}"

fail() {
  printf '%s\n' "$*" >&2
  exit 1
}

[[ "$expected_cert" =~ ^[0-9a-f]{64}$ ]] || fail "Invalid release certificate fingerprint."

cert_sha256() {
  local verification
  verification=$("$tools/apksigner" verify --print-certs "$1") || return
  awk '/^Signer #[0-9]+ certificate SHA-256 digest:/ { print tolower($NF) }' <<< "$verification"
}

verify_signer() {
  local actual
  actual=$(cert_sha256 "$1") || fail "APK signature verification failed."
  [[ "$actual" == "$expected_cert" ]] || fail "APK signer differs from COURIER_RELEASE_CERT_SHA256."
}

sign_apk() (
  umask 077
  : "${COURIER_RELEASE_KEYSTORE_B64:?Set the release keystore secret}"
  : "${COURIER_RELEASE_STORE_PASSWORD:?Set the keystore password secret}"
  : "${COURIER_RELEASE_KEY_PASSWORD:?Set the signing key password secret}"
  : "${COURIER_RELEASE_KEY_ALIAS:?Set the signing key alias variable}"
  local temp_dir
  temp_dir=$(mktemp -d)
  trap 'rm -f "$temp_dir/courier-release.keystore" "$temp_dir/aligned.apk"; rmdir "$temp_dir"' EXIT

  printf '%s' "$COURIER_RELEASE_KEYSTORE_B64" | base64 --decode > "$temp_dir/courier-release.keystore"
  "$tools/zipalign" -f 4 app-release-unsigned.apk "$temp_dir/aligned.apk"
  "$tools/apksigner" sign --ks "$temp_dir/courier-release.keystore" \
    --ks-key-alias "$COURIER_RELEASE_KEY_ALIAS" \
    --ks-pass env:COURIER_RELEASE_STORE_PASSWORD --key-pass env:COURIER_RELEASE_KEY_PASSWORD \
    --v4-signing-enabled false --out "$apk" "$temp_dir/aligned.apk"
  verify_signer "$apk"
)

apk_metadata() {
  "$tools/aapt" dump badging "$1" | sed -n '1p'
}

newer_version_name() {
  local -a next previous
  local i a b
  IFS=. read -r -a next <<< "$1"
  IFS=. read -r -a previous <<< "$2"
  for ((i = 0; i < 8; i++)); do
    a=$((10#${next[i]:-0}))
    b=$((10#${previous[i]:-0}))
    if (( a != b )); then
      (( a > b ))
      return
    fi
  done
  return 1
}

publish_apk() (
  verify_signer "$apk"
  local next previous old_tag version_tag old_apk old_cert notes next_code next_version
  local apk_pattern="^package: name='([^']+)' versionCode='([0-9]+)' versionName='([0-9]{1,9}(\.[0-9]{1,9}){0,7})'"
  next=$(apk_metadata "$apk")
  [[ "$next" =~ $apk_pattern && "${BASH_REMATCH[1]}" == "$package" ]] ||
    fail "APK package or version metadata is invalid."
  next_code="${BASH_REMATCH[2]}"
  next_version="${BASH_REMATCH[3]}"
  version_tag="v$next_version"
  if gh release view "$version_tag" >/dev/null 2>&1; then
    printf 'Release %s already exists. Increment versionName and versionCode to publish.\n' "$version_tag"
    return
  fi

  old_tag=$(gh release view --json tagName --jq .tagName)
  [[ "$old_tag" =~ ^v[0-9]{1,9}(\.[0-9]{1,9}){0,7}$ ]] || fail "Unexpected latest stable release tag."
  old_apk=$(mktemp --suffix=.apk)
  trap 'rm -f "$old_apk"' EXIT
  gh release download "$old_tag" --pattern "$apk" --output "$old_apk" --clobber

  previous=$(apk_metadata "$old_apk")
  [[ "$previous" =~ $apk_pattern && "${BASH_REMATCH[1]}" == "$package" ]] ||
    fail "Previous stable APK package or version is invalid."
  [[ "v${BASH_REMATCH[3]}" == "$old_tag" ]] || fail "Previous stable tag and APK version differ."
  (( next_code > BASH_REMATCH[2] )) || fail "versionCode must increase."
  newer_version_name "$next_version" "${BASH_REMATCH[3]}" || fail "versionName must increase."

  old_cert=$(cert_sha256 "$old_apk") || fail "Cannot verify the previous stable APK signature."
  [[ "$old_cert" =~ ^[0-9a-f]{64}$ ]] || fail "Previous stable APK must have one verified signer."
  notes="Обновление доступно в Courier Hub через «Настройки → Проверить обновления»."
  if [[ "$old_cert" != "$expected_cert" ]]; then
    [[ "$old_tag" == "v0.12" && "${MIGRATE_FROM_0_12:-false}" == "true" ]] ||
      fail "Signing certificate differs from $old_tag. Publication stopped."
    notes="Первый релиз с постоянной подписью. Android потребует переустановку при переходе с 0.12, подписанной временным ключом. Удаление прежней версии стирает её локальные настройки. Последующие обновления доступны в Courier Hub."
  fi

  gh release create "$version_tag" "$apk" --target "${GITHUB_SHA:?GITHUB_SHA is required}" \
    --latest --title "Courier Hub $next_version" --notes "$notes" --generate-notes
)

case "${1:-}" in
  sign) sign_apk ;;
  publish) publish_apk ;;
  *) fail "Usage: release.sh sign|publish" ;;
esac
