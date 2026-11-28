#!/bin/sh
# Draws the widget's pictures and copies the widget into the Android project. Run it after a fresh
# checkout and after every `bubblewrap update`, which deletes and regenerates app/ and would otherwise
# leave the widget out. The pictures are drawn here at build time and are not committed. The release
# workflow refuses to build if the copy in app/ has fallen out of step with this folder.
set -e
cd "$(dirname "$0")"
node make-pictures.cjs
# Clear the last copy first, so a picture or class that no longer exists here does not linger there.
# Everything of the widget's is named widget_* or lives in the widget package.
find ../app/src \( -name "widget_*" -o -name "tw_*" \) -type f -delete 2>/dev/null || true
rm -rf ../app/src/main/java/io/github/ahordeobees/hourglasstimer/timer
cp -R src/. ../app/src/
echo "Widget copied into app/src."
