#!/bin/bash
# Installs build/CalmSpot.zip into a sketchbook and runs the test sketch and every example in a real Processing.
# For GitHub's machines: tests/in-processing.sh <Processing program> <empty folder for pictures and copies> <renderers>
set -euo pipefail
cd "$(dirname "$0")/.."
program=$1
work=$2
renderers=$3
mkdir -p "$work/shots" "$work/sketches"
native() { if command -v cygpath > /dev/null; then cygpath -w "$1"; else echo "$1"; fi; }
export CALMSPOT_SHOTS="$(native "$work/shots")"
# Until 4.3 the command line was a program of its own.
case "$program" in *processing-java) command=("$program") ;; *) command=("$program" cli) ;; esac
screen=()
if [ "$(uname)" = Linux ]; then screen=(xvfb-run -a -s "-screen 0 1280x800x24"); fi

for book in "$HOME/sketchbook" "$HOME/Documents/Processing"; do
  mkdir -p "$book/libraries"
  rm -rf "$book/libraries/CalmSpot"
  if command -v unzip > /dev/null; then unzip -q build/CalmSpot.zip -d "$book/libraries"; else python -m zipfile -e build/CalmSpot.zip "$book/libraries"; fi
done

failed=0
run() { # folder, word that has to come
  echo "== $(basename "$1") ${CALMSPOT_RENDERER:-}"
  # Perl's alarm, because macOS has no timeout command.
  "${screen[@]+"${screen[@]}"}" perl -e 'alarm shift; exec @ARGV' 200 "${command[@]}" --sketch="$(native "$1")" --run 2>&1 | tee "$work/log.txt" || true
  grep -q "$2" "$work/log.txt" || { echo "== MISSING: $2"; failed=1; }
}

for renderer in $renderers; do CALMSPOT_RENDERER=$renderer run "$PWD/tests/SelfCheck" "ALL GOOD"; done
for example in Poster MakeWay CalmMap; do
  cp -R "examples/$example" "$work/sketches/$example"
  cp "tests/examples/$example.pde" "$work/sketches/$example/Stop.pde"
  run "$work/sketches/$example" DONE
done
ls "$work/shots" | wc -l
exit $failed
