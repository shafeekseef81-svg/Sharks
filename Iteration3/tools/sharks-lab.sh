#!/bin/sh
# Bonus B19: lets the game play itself many thousands of times and writes docs/SHARKS_LAB.md.
# Compiles into a temporary folder; nothing else in the project and nothing in data/ is written.
cd "$(dirname "$0")/.." || exit 1
case "$(uname -s)" in
  MINGW*|MSYS*|CYGWIN*) SEP=';' ;;
  *) SEP=':' ;;
esac
H2=lib/h2-2.5.252.jar
OUT=$(mktemp -d) || exit 1
trap 'rm -rf "$OUT"' EXIT
# Java on Windows cannot read a /tmp/... path inside a class path, so give it the Windows form.
command -v cygpath >/dev/null 2>&1 && OUT=$(cygpath -m "$OUT")
javac --release 17 -encoding UTF-8 -cp "$H2" -sourcepath "src${SEP}test" -d "$OUT" tools/lab/SharksLab.java || exit 1
java -cp "$OUT${SEP}$H2" Model.SharksLab "$@"
