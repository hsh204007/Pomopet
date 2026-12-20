#!/bin/bash
set -euo pipefail
cd "$(dirname "$0")"
if [ -f gradle/wrapper/gradle-wrapper.jar ] && [ -f gradlew ]; then echo 'Gradle wrapper already exists.'; exit 0; fi
mkdir -p gradle/wrapper
OLD="$HOME/Desktop/PomopetV3_1"
if [ ! -f "$OLD/gradle/wrapper/gradle-wrapper.jar" ]; then OLD="$HOME/Desktop/PomopetV3"; fi
if [ ! -f "$OLD/gradle/wrapper/gradle-wrapper.jar" ]; then OLD="$HOME/Desktop/PomopetV2"; fi
if [ ! -f "$OLD/gradle/wrapper/gradle-wrapper.jar" ]; then OLD="$HOME/Desktop/Pomopet"; fi
if [ -f "$OLD/gradlew" ] && [ -f "$OLD/gradle/wrapper/gradle-wrapper.jar" ]; then
  cp "$OLD/gradlew" ./gradlew
  cp "$OLD/gradle/wrapper/gradle-wrapper.jar" gradle/wrapper/gradle-wrapper.jar
  if [ -f "$OLD/gradlew.bat" ]; then cp "$OLD/gradlew.bat" ./gradlew.bat; fi
  chmod +x gradlew
  echo 'Reused existing Gradle wrapper.'
  exit 0
fi
curl -fL --retry 2 https://raw.githubusercontent.com/gradle/gradle/v8.7.0/gradle/wrapper/gradle-wrapper.jar -o gradle/wrapper/gradle-wrapper.jar
curl -fL --retry 2 https://raw.githubusercontent.com/gradle/gradle/v8.7.0/gradlew -o gradlew
curl -fL --retry 2 https://raw.githubusercontent.com/gradle/gradle/v8.7.0/gradlew.bat -o gradlew.bat
chmod +x gradlew
echo 'Done. Open this directory in Android Studio.'
