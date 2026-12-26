#!/bin/zsh
# Reparte la release de iOS a los testers por App Distribution (spec 032).
#
#   tools/ios/distribute.sh             archiva, exporta la IPA ad hoc y la sube al grupo ios-testers
#   tools/ios/distribute.sh --dry-run   lo mismo, sin subir: deja la IPA en build/ios-distribution
#
# Solo instalan los iPhone registrados en el portal de Apple. Para añadir uno, ver
# docs/FIREBASE.md → «App Distribution en iOS». La firma es automática: -allowProvisioningUpdates
# deja que Xcode regenere el perfil ad hoc con los dispositivos que haya registrados.
set -euo pipefail

ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
OUT="$ROOT/build/ios-distribution"
GROUP="ios-testers"
PROJECT="apark-617fd"
DRY_RUN=false
[[ "${1:-}" == "--dry-run" ]] && DRY_RUN=true

cd "$ROOT"
tools/check-versions.sh

# El número de build: el versionCode de Config.xcconfig y el número de commits, p. ej. 8.412.
# Solo para esta build: Config.xcconfig sigue atado al versionCode de Android.
VERSION_CODE="$(sed -n 's/^CURRENT_PROJECT_VERSION=//p' iosApp/Configuration/Config.xcconfig)"
VERSION_NAME="$(sed -n 's/^MARKETING_VERSION=//p' iosApp/Configuration/Config.xcconfig)"
BUILD_NUMBER="${VERSION_CODE}.$(git rev-list --count HEAD)"

BRANCH="$(git rev-parse --abbrev-ref HEAD)"
COMMIT="$(git rev-parse --short HEAD)"
NOTES="$VERSION_NAME ($BUILD_NUMBER) · $BRANCH @ $COMMIT"
if [[ -n "$(git status --porcelain)" ]]; then
  NOTES="$NOTES, con cambios sin commitear"
fi

APP_ID="$(/usr/libexec/PlistBuddy -c 'Print :GOOGLE_APP_ID' iosApp/FirebaseConfig/release/GoogleService-Info.plist)"

echo "AparK $NOTES"
rm -rf "$OUT"
mkdir -p "$OUT"

xcodebuild -project iosApp/iosApp.xcodeproj -scheme iosApp -configuration Release \
  -destination 'generic/platform=iOS' -archivePath "$OUT/AparK.xcarchive" \
  -allowProvisioningUpdates CURRENT_PROJECT_VERSION="$BUILD_NUMBER" \
  archive

xcodebuild -exportArchive -archivePath "$OUT/AparK.xcarchive" \
  -exportOptionsPlist tools/ios/ExportOptions.plist -exportPath "$OUT" \
  -allowProvisioningUpdates

IPA="$(ls "$OUT"/*.ipa)"
echo "IPA: $IPA"

if $DRY_RUN; then
  echo "--dry-run: no se sube."
  exit 0
fi

npx firebase-tools@latest appdistribution:distribute "$IPA" \
  --app "$APP_ID" --project "$PROJECT" --groups "$GROUP" --release-notes "$NOTES"
