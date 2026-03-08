#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
BUILD_DIR="$ROOT_DIR/build/app"
CLASSES_DIR="$BUILD_DIR/classes"
JAR_PATH="$BUILD_DIR/java-stt.jar"
LIB_DIR="$BUILD_DIR/lib"
DEPS_CACHE_DIR="$ROOT_DIR/.deps"

ensure_dep() {
  local url="$1"
  local target="$2"
  if [[ -f "$target" ]]; then
    return
  fi
  mkdir -p "$(dirname "$target")"
  curl -fsSL "$url" -o "$target"
}

rm -rf "$CLASSES_DIR"
mkdir -p "$CLASSES_DIR"
mkdir -p "$LIB_DIR" "$DEPS_CACHE_DIR"

ensure_dep "https://repo1.maven.org/maven2/com/github/kwhat/jnativehook/2.2.2/jnativehook-2.2.2.jar" "$DEPS_CACHE_DIR/jnativehook-2.2.2.jar"
ensure_dep "https://repo1.maven.org/maven2/com/formdev/flatlaf/3.7/flatlaf-3.7.jar" "$DEPS_CACHE_DIR/flatlaf-3.7.jar"

cp "$DEPS_CACHE_DIR/jnativehook-2.2.2.jar" "$LIB_DIR/"
cp "$DEPS_CACHE_DIR/flatlaf-3.7.jar" "$LIB_DIR/"

mapfile -t JAVA_SOURCES < <(find "$ROOT_DIR/src/main/java" -name '*.java' | sort)

if [[ "${#JAVA_SOURCES[@]}" -eq 0 ]]; then
  echo "No Java sources found under src/main/java" >&2
  exit 1
fi

javac --release 21 -cp "$LIB_DIR/*" -d "$CLASSES_DIR" "${JAVA_SOURCES[@]}"
jar --create --file "$JAR_PATH" --main-class pro.kaleert.stt.App -C "$CLASSES_DIR" .

echo "Built $JAR_PATH"
