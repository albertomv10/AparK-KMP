#!/bin/sh
# La versión vive en dos sitios que se cambian a mano: gradle/libs.versions.toml (Android) y
# iosApp/Configuration/Config.xcconfig (iOS). Falla si no dicen lo mismo. La 2.1.0 llegó a main con
# iOS todavía en la 2.0.0, y todo compilaba. Lo usan la CI y tools/ios/distribute.sh.
set -eu
cd "$(dirname "$0")/.."

TOML=gradle/libs.versions.toml
XCCONFIG=iosApp/Configuration/Config.xcconfig

android="$(sed -n 's/^app-version-name = "\(.*\)"$/\1/p' $TOML) ($(sed -n 's/^app-version-code = "\(.*\)"$/\1/p' $TOML))"
ios="$(sed -n 's/^MARKETING_VERSION=//p' $XCCONFIG) ($(sed -n 's/^CURRENT_PROJECT_VERSION=//p' $XCCONFIG))"

# Si alguien cambia el formato de los dos ficheros, las lecturas vacías también serían iguales.
case "$android" in
  [0-9]*" ("[0-9]*")") ;;
  *) echo "No se pudo leer la versión de $TOML: «$android»"; exit 1 ;;
esac

if [ "$android" != "$ios" ]; then
  echo "Las versiones no coinciden: Android $android en $TOML, iOS $ios en $XCCONFIG."
  exit 1
fi
echo "Versión $android en Android y en iOS."
