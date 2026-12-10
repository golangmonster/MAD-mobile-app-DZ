#!/usr/bin/env bash
set -euo pipefail
PROJECT_DIR="$(cd "$(dirname "$0")/.." && pwd)"
cd "$PROJECT_DIR"
if [[ -z "${JAVA_HOME:-}" ]]; then
  if [[ -x /Applications/GoLand.app/Contents/jbr/Contents/Home/bin/java ]]; then
    export JAVA_HOME=/Applications/GoLand.app/Contents/jbr/Contents/Home
  elif [[ -x "/Applications/Android Studio.app/Contents/jbr/Contents/Home/bin/java" ]]; then
    export JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home"
  else
    export JAVA_HOME="$(/usr/libexec/java_home -v 21)"
  fi
fi
export GRADLE_USER_HOME="${GRADLE_USER_HOME:-$PROJECT_DIR/.tools/gradle-home}"
export KONAN_DATA_DIR="$PROJECT_DIR/.tools/konan"
if [[ -d "$PROJECT_DIR/.tools/android-sdk/platforms" ]]; then
  export ANDROID_HOME="$PROJECT_DIR/.tools/android-sdk"
fi
exec ./gradlew "$@"
