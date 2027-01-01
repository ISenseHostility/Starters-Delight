#!/usr/bin/env bash
# Lets the real game play through the whole mod by itself, without a screen. See common/src/playtest.
#   tools/playtest.sh <loader> <version> [fd]     fd adds Farmer's Delight
# For example: tools/playtest.sh fabric 26.4 fd
# PLAYTEST_MODS="a.jar b.jar" puts other mods next to it, to see whether they get along.
# PLAYTEST_LANGUAGE=de_de plays in another language.
# Needs Xvfb and Java 25 in JAVA_HOME. The log ends up in <loader>/runs/<version>/playtest.log, the pictures next to it
# in screenshots/. Deletes the old worlds, settings and pictures in that folder first.
set -euo pipefail
cd "$(dirname "$0")/.."

loader="${1:?Which loader? fabric, forge or neoforge}"
version="${2:?Which version? One of: $(basename -s .properties versions/*.properties | xargs)}"
friend="${3:-}"
if [ ! -f "versions/${version}.properties" ] || { [ -n "$friend" ] && [ "$friend" != fd ]; }; then
    sed -n '2,6p' "$0"
    exit 2
fi

run="${loader}/runs/${version}"
log="${run}/playtest.log"
mkdir -p "$run"
rm -f "$log"  # or it finds the end of the last playthrough in there
touch "$log"
rm -rf "${run:?}"/{saves,config,screenshots,mods,crash-reports}
printf '%s\n' pauseOnLostFocus:false onboardAccessibility:false tutorialStep:none skipMultiplayerWarning:true "lang:${PLAYTEST_LANGUAGE:-en_us}" > "${run}/options.txt"

mkdir -p "${run}/mods"
trap 'rm -rf "${run:?}/mods"' EXIT
for mod in ${PLAYTEST_MODS:-}; do cp "$mod" "${run}/mods/"; done

arguments=(":${loader}:runClient" "-Pmc=${version}" -Pplaytest --project-cache-dir ".gradle/${version}" --console=plain)
if [ "$friend" = fd ]; then
    if [ "$loader $version" = 'fabric 1.20.1' ]; then
        # The build cannot add it here, so the game gets it like in a normal installation
        id="$(sed -n 's/^farmersdelight_fabric=.*://p' "versions/${version}.properties")"
        url="$(curl -sSf --retry 4 "https://api.modrinth.com/v2/version/${id}" | python3 -c 'import json, sys; print(json.load(sys.stdin)["files"][0]["url"])')"
        curl -sSfL --retry 4 -o "${run}/mods/farmers-delight.jar" "$url"
    else
        arguments+=(-Pwith_farmersdelight)
    fi
fi

# Draw with the processor. Without the two SDL settings, Minecraft 26.4 hangs on a machine without a graphics card.
export LIBGL_ALWAYS_SOFTWARE=1 SDL_VIDEO_FORCE_EGL=1 SDL_VIDEODRIVER=x11
setsid xvfb-run -a -s '-screen 0 1280x720x24' ./gradlew "${arguments[@]}" > "$log" 2>&1 &
game=$!
stop_game() { kill -- "-${game}" 2> /dev/null || true; }
trap 'stop_game; rm -rf "${run:?}/mods"' EXIT

left="${PLAYTEST_TIMEOUT:-1500}"
while kill -0 "$game" 2> /dev/null && [ "$left" -gt 0 ]; do
    # Minecraft 1.21.1 can get stuck while it closes a world that is still loading chunks. By then every check is done.
    if grep -q 'FINISHED:' "$log" && [ "$left" -gt 90 ]; then left=90; fi
    sleep 1
    left=$((left - 1))
done
if kill -0 "$game" 2> /dev/null; then
    echo "The game did not close by itself, so it was stopped"
    stop_game
fi
wait "$game" || true

grep -E 'FAILED:|FINISHED:' "$log" || true
if grep -qE 'FINISHED: [0-9]+ checks passed, 0 failures' "$log" && ! grep -q 'FAILED:' "$log"; then
    echo "OK: ${loader} ${version} ${friend}"
else
    echo "FAILED: ${loader} ${version} ${friend}, see ${log}"
    exit 1
fi
