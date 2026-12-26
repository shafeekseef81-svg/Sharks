#!/bin/sh
# Bonus B16 (Rakan): QA beyond what was required - line/branch coverage (JaCoCo) of the whole test run and
# mutation testing (PIT) of chosen Model classes. See docs/B16_QA_Report.md for the results and how to read them.
#
# Usage, from Iteration3/:   sh tools/qa/run_qa.sh [coverage|mutation|all]      (default: all)
#
# The tools are downloaded once from Maven Central into tools/qa/lib/ (git-ignored) and checked against the
# SHA-256 values below; a file that does not match is deleted and the script stops. Nothing here is part of
# the game: build.sh, test.sh, lib/ and the JAR are not changed. Reports go to build/qa/ (git-ignored).
cd "$(dirname "$0")/../.." || exit 1
WHAT=${1:-all}
case "$(uname -s)" in
  MINGW*|MSYS*|CYGWIN*) SEP=';' ;;
  *) SEP=':' ;;
esac
JUNIT=lib/junit-platform-console-standalone-1.10.2.jar
H2=lib/h2-2.5.252.jar
QA=tools/qa/lib
OUT=build/qa
MAVEN=https://repo1.maven.org/maven2
mkdir -p "$QA" "$OUT"

sha256() {
  if command -v sha256sum >/dev/null 2>&1; then sha256sum "$1" | cut -c1-64; else shasum -a 256 "$1" | cut -c1-64; fi
}

# fetch <path in Maven Central> <sha256>
fetch() {
  f="$QA/$(basename "$1")"
  if [ ! -f "$f" ]; then
    echo "Downloading $(basename "$1")..."
    curl -sSfL -o "$f" "$MAVEN/$1" || { rm -f "$f"; echo "Download failed: $1"; exit 1; }
  fi
  if [ "$(sha256 "$f")" != "$2" ]; then
    rm -f "$f"
    echo "SHA-256 of $(basename "$1") does not match; the file was deleted. Stopping."
    exit 1
  fi
}

fetch org/pitest/pitest-command-line/1.31.1/pitest-command-line-1.31.1.jar ea581fb9fd9c617a901dac18af9718c7f4c86845b17312141af5c3989276359c
fetch org/pitest/pitest/1.31.1/pitest-1.31.1.jar 7e9f8c486456a752013840bf857803a01c57661645cb0db2270fd082d57ee7a5
fetch org/pitest/pitest-entry/1.31.1/pitest-entry-1.31.1.jar 11e9685150ec822a240ac5cba80f9b673f1a29dc2d635f3689e52e50ca3e29bd
fetch org/pitest/pitest-junit5-plugin/1.2.3/pitest-junit5-plugin-1.2.3.jar d3e2fcc8db5fd52c0c4ac2fe0d937e64da3df39b657093a1581b5fd463f9be64
fetch org/apache/commons/commons-text/1.14.0/commons-text-1.14.0.jar 121fce2282910c8f0c3ba793a5436b31beb710423cbe2d574a3fb7a73c508e92
fetch org/apache/commons/commons-lang3/3.18.0/commons-lang3-3.18.0.jar 4eeeae8d20c078abb64b015ec158add383ac581571cddc45c68f0c9ae0230720
fetch org/jacoco/org.jacoco.cli/0.8.16/org.jacoco.cli-0.8.16-nodeps.jar 1f2a806225623fbd9f53d1ee0e42a6975323de0adebe01c12fc464ed147d756a
fetch org/jacoco/org.jacoco.agent/0.8.16/org.jacoco.agent-0.8.16-runtime.jar 37ae2f374ad77e85c59c6e5b46565226c3ac3cb460ac19de0bcb844ac2f43e33

# Build the game and compile the tests, exactly as test.sh does.
./build.sh >/dev/null || exit 1
rm -rf build/test-classes && mkdir -p build/test-classes
find test -name '*.java' > build/test-sources.txt
javac --release 17 -encoding UTF-8 -d build/test-classes -cp "build/classes${SEP}$H2${SEP}$JUNIT" @build/test-sources.txt || exit 1
CP="build/classes${SEP}build/test-classes${SEP}$H2"

if [ "$WHAT" = coverage ] || [ "$WHAT" = all ]; then
  echo "== Coverage: the whole test suite with the JaCoCo agent"
  rm -f "$OUT/jacoco.exec"
  java "-javaagent:$QA/org.jacoco.agent-0.8.16-runtime.jar=destfile=$OUT/jacoco.exec,includes=Model.*:View.*:Controller.*" \
       -jar "$JUNIT" execute --class-path "$CP" --scan-class-path --disable-banner --details=summary \
       | grep -E "tests (found|successful|failed|skipped)"
  java -jar "$QA/org.jacoco.cli-0.8.16-nodeps.jar" report "$OUT/jacoco.exec" --classfiles build/classes \
       --sourcefiles src --csv "$OUT/jacoco.csv" --html "$OUT/jacoco-html" --name "Sharks Iteration3" >/dev/null || exit 1
  echo "Coverage report: $OUT/jacoco-html/index.html (CSV: $OUT/jacoco.csv)"
fi

if [ "$WHAT" = mutation ] || [ "$WHAT" = all ]; then
  echo "== Mutation testing (PIT) of the history, clock, statistics, export and two rule classes"
  PITCP="$QA/pitest-command-line-1.31.1.jar${SEP}$QA/pitest-1.31.1.jar${SEP}$QA/pitest-entry-1.31.1.jar${SEP}$QA/pitest-junit5-plugin-1.2.3.jar${SEP}$QA/commons-text-1.14.0.jar${SEP}$QA/commons-lang3-3.18.0.jar${SEP}$JUNIT${SEP}$CP"
  java -cp "$PITCP" org.pitest.mutationtest.commandline.MutationCoverageReport \
       --reportDir "$OUT/pit" --timestampedReports=false \
       --sourceDirs src \
       --classPath "build/classes,build/test-classes,$H2" \
       --targetClasses Model.HistoryStore,Model.GameHistoryQuery,Model.GameRecord,Model.GameClock,Model.PlayerStatistics,Model.HistoryExporter,Model.StandardSquareRules,Model.StandardMoveEngine \
       --targetTests 'Model.*Test' \
       --mutators DEFAULTS --outputFormats HTML,XML --threads 4 --verbosity QUIET || exit 1
  echo "Mutation report: $OUT/pit/index.html (XML: $OUT/pit/mutations.xml)"
fi
