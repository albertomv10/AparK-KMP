#!/bin/sh
# Genera los avatares y los deja en composeResources/drawable. Solo en un Mac: usa Metal.
# Necesita `cwebp` (brew install webp). Tarda unos dos minutos.
#
#   tools/avatars/render.sh                 todos
#   tools/avatars/render.sh suv,sedan       solo esos
#   tools/avatars/render.sh "" 60           un borrador, con ruido, en segundos: no toca la app
set -eu
here=$(cd "$(dirname "$0")" && pwd)
out="$here/../../composeApp/src/commonMain/composeResources/drawable"
passes=${2:-900}
work=$(mktemp -d)
swiftc -O "$here/main.swift" -o "$work/render"
cp "$here/shader.metal" "$work"
cd "$work"
./render 640 "$passes" "${1:-}" 6
if [ "$passes" -ge 900 ]; then
  for png in *_paint.png *_detail.png; do
    cwebp -quiet -q 88 -alpha_q 95 -m 6 "$png" -o "$out/avatar_${png%.png}.webp"
  done
fi
echo "Para revisarlos: $work/sheet.png"
