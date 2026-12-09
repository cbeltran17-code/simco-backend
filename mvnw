#!/bin/sh
# Lanzador mínimo: descarga Maven en ~/.m2/wrapper la primera vez y lo ejecuta.
set -e
DIR=$(cd "$(dirname "$0")" && pwd)
URL=$(sed -n 's/^distributionUrl=//p' "$DIR/.mvn/wrapper/maven-wrapper.properties" | tr -d '\r')
NOMBRE=$(basename "$URL" -bin.zip)
BASE="$HOME/.m2/wrapper/dists/simco"
if [ ! -x "$BASE/$NOMBRE/bin/mvn" ]; then
  mkdir -p "$BASE"
  curl -fsSL "$URL" -o "$BASE/$NOMBRE.zip"
  unzip -qo "$BASE/$NOMBRE.zip" -d "$BASE"
fi
exec "$BASE/$NOMBRE/bin/mvn" -f "$DIR/pom.xml" "$@"
