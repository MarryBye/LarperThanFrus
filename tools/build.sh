#!/bin/sh
# builds the launch lines for tools/play.js
node tools/story.js || exit 1
./gradlew runClient runServer -Pautotest --no-configuration-cache 2>&1 | grep -E "error:|BUILD|\.java:|wrong" -A4 | head -40
