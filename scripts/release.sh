#!/bin/sh
set -eu
cd "$(dirname "$0")/.."
sh ./gradlew runDatagen
sh ./gradlew build
