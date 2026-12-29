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
    rm -rf {fabric,forge,neoforge}/build/"${target}"/libs
    ./gradlew build -Pmc="${target}"
    for loader in fabric forge neoforge; do
        # Not every version has every loader
        if [ -d "${loader}/build/${target}/libs" ]; then
            find "${loader}/build/${target}/libs" -name 'starters-delight-*.jar' ! -name '*-sources.jar' -exec cp {} build/release/ \;
        fi
    done
done

echo "=== Jars:"
ls -1 build/release
