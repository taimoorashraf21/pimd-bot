#!/bin/sh
# Minimal Gradle wrapper launcher for PIMD Bot.
# Runs the wrapper jar downloaded into gradle/wrapper/.
# (Full gradlew niceties omitted on purpose; GitHub Actions runs this fine.)
set -e
APP_HOME="$(cd "$(dirname "$0")" && pwd)"
exec java -jar "$APP_HOME/gradle/wrapper/gradle-wrapper.jar" "$@"
