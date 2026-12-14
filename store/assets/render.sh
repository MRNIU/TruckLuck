#!/usr/bin/env bash
# Copyright The TruckLuck Contributors
# Rebuild store artwork from the shipped icon, poster masters and raw screenshots.
set -euo pipefail
root="$(cd "$(dirname "$0")/../.." && pwd)"
version=$(sed -n 's/^truckluck.versionName=//p' "$root/gradle.properties")
out="$root/store-assets/TruckLuck-$version"
chrome="${CHROME:-chromium}"
if [[ -z "$version" || ! -d "$out/screenshots" ]]; then
  echo "Expected versioned screenshots in $out/screenshots" >&2
  exit 1
fi
for lang in zh en; do
  for scene in title bridge wide flight result duel; do
    file="$out/screenshots/$lang/$scene.png"
    [[ -s "$file" ]] || { echo "Missing screenshot: $file" >&2; exit 1; }
  done
done
tmp=$(mktemp -d)
trap 'rm -rf -- "$tmp"' EXIT
flags=(--headless --disable-gpu --hide-scrollbars --force-device-scale-factor=1
  --window-size=2560,1440 --user-data-dir="$tmp/profile" --disable-background-networking)
if [[ $EUID == 0 ]]; then flags+=(--no-sandbox); fi

jpeg() {
  ffmpeg -nostdin -loglevel error -y -i "$1" -frames:v 1 -q:v 2 -pix_fmt yuvj444p "$2"
}

mkdir -p "$out"/{source,icon}
cp "$root/store/assets/detail.html" "$out/source/"
cp "$root/app/src/main/res/drawable-nodpi"/{ic_launcher,icon_3d_layer_0,icon_3d_layer_1}.png "$out/icon/"
for lang in zh en; do
  mkdir -p "$out/posters/$lang" "$out/details/$lang"
  jpeg "$root/store/art/cover-$lang.png" "$out/posters/$lang/poster-wide-2560x1440.jpg"
  jpeg "$root/store/art/square-$lang.png" "$out/posters/$lang/poster-square-1024x1024.jpg"
  for n in 01 02 03 04 05 06; do
    png="$tmp/$lang-$n.png"
    if ! "$chrome" "${flags[@]}" --screenshot="$png" "file://$out/source/detail.html#$lang-$n" >"$tmp/render.log" 2>&1; then
      cat "$tmp/render.log" >&2
      exit 1
    fi
    jpeg "$png" "$out/details/$lang/detail-$n-2560x1440.jpg"
  done
done
echo "Posters, details and icons ready in $out"
