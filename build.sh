#!/bin/sh
# Compiles, tests and packs the library: build/CalmSpot.zip, .pdex and .txt. Needs a JDK from 17 on and nothing else.
set -e
cd "$(dirname "$0")"
CORE=4.5.8
rm -rf build
mkdir -p build/classes build/tests build/CalmSpot/library
curl -sSfL -o build/core.jar "https://repo1.maven.org/maven2/org/processing/core/$CORE/core-$CORE.jar"
javac --release 17 -Xlint:all -Werror -cp build/core.jar -d build/classes src/ai/imagera/calmspot/*.java
javac --release 17 -cp build/classes:build/core.jar -d build/tests tests/LightTest.java
java -cp build/classes:build/tests ai.imagera.calmspot.LightTest
jar --create --file build/CalmSpot/library/CalmSpot.jar -C build/classes .
javadoc -quiet -Xdoclint:all -windowtitle CalmSpot -doctitle CalmSpot -cp build/core.jar -d build/CalmSpot/reference src/ai/imagera/calmspot/*.java
cp -R examples src library.properties README.md LICENSE build/CalmSpot/
find build/CalmSpot -name .DS_Store -delete
(cd build && zip -q -r CalmSpot.zip CalmSpot && cp CalmSpot.zip CalmSpot.pdex)
cp library.properties build/CalmSpot.txt
echo "build/CalmSpot.zip"
