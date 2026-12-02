#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
work=$(mktemp -d)
trap 'rm -rf "$work"' EXIT
export FINDIT_IMAGE_DIR="$work/images"
javac --release 21 -d "$work/classes" $(find src/main/java -name '*.java') scripts/SmokeTest.java
java -cp "$work/classes" edu.bubt.findit.SmokeTest "$@"
