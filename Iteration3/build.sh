#!/bin/sh
# Builds EducationalLudo.jar from src/. Needs a JDK 17 or later; no internet connection.
# The JAR is a "fat JAR" (T3-07, NFR-10): it also contains the H2 database engine from lib/, so
# java -jar EducationalLudo.jar runs from a folder that has only the JAR. The pictures in assets/images are
# packed too, under the same path.
cd "$(dirname "$0")" || exit 1
command -v javac >/dev/null 2>&1 || { echo "javac was not found: install a JDK 17 or later."; exit 1; }
H2=lib/h2-2.5.252.jar
[ -f "$H2" ] || { echo "$H2 is missing. See lib/README.md."; exit 1; }
rm -rf build/classes build/h2 && mkdir -p build/classes build/h2
find src -name '*.java' > build/sources.txt
echo "Compiling the sources..."
javac --release 17 -encoding UTF-8 -cp "$H2" -d build/classes @build/sources.txt || exit 1
echo "Adding the pictures..."
mkdir -p build/classes/assets/images && cp assets/images/* build/classes/assets/images/ || exit 1
# The packed images (res/) go into the JAR beside the classes.
cp -r res/. build/classes/ || exit 1
# B22: the sounds (resources/audio) go next to the classes, so the tests and the JAR find them as /audio/...
if [ -d resources ]; then
  echo "Adding the sounds..."
  cp -R resources/. build/classes/ || exit 1
fi
echo "Adding the H2 database engine..."
(cd build/h2 && jar --extract --file "../../$H2") || exit 1
# H2's own manifest is replaced by ours; H2 is not signed, but signature files would break a merged JAR.
rm -f build/h2/META-INF/MANIFEST.MF build/h2/META-INF/*.SF build/h2/META-INF/*.RSA build/h2/META-INF/*.DSA \
      build/h2/META-INF/*.EC
printf 'Main-Class: Controller.Main\nMulti-Release: true\n' > build/manifest.txt
echo "Packaging EducationalLudo.jar..."
jar --create --file EducationalLudo.jar --manifest build/manifest.txt -C build/classes . -C build/h2 . || exit 1
echo "Done: EducationalLudo.jar"
