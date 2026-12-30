#!/usr/bin/env bash
# Builds and tests the mod for every Minecraft version in versions/ and copies the jars to build/release/.
# Gradle needs Java 25 (set JAVA_HOME if it is not the default).
set -euo pipefail
cd "$(dirname "$0")"

rm -rf build/release
mkdir -p build/release

for file in versions/*.properties; do
    target="$(basename "$file" .properties)"
    echo "=== Building for Minecraft ${target}"
    # Compiled files too: a playthrough (-Pplaytest) leaves some of its own there, and they must never end up in a jar
    rm -rf {fabric,forge,neoforge}/build/"${target}"/{libs,classes,resources,sourcesSets}
    ./gradlew build -Pmc="${target}"
    for loader in fabric forge neoforge; do
        # Not every version has every loader
        if [ -d "${loader}/build/${target}/libs" ]; then
            find "${loader}/build/${target}/libs" -name 'starters-delight-*.jar' ! -name '*-sources.jar' -exec cp {} build/release/ \;
        fi
    done
done

for jar in build/release/*.jar; do
    if [[ "$(python3 -m zipfile -l "$jar")" == *playtest* ]]; then
        echo "${jar} contains parts of the playthrough"
        exit 1
    fi
done

echo "=== Jars:"
ls -1 build/release
