#!/usr/bin/env sh
cd "$(dirname "$0")" || exit 1
command -v javac >/dev/null 2>&1 || { echo "Se necesita un JDK 8 o superior."; exit 1; }
mkdir -p out
find src -name '*.java' > fuentes.txt
javac -encoding UTF-8 -d out @fuentes.txt || exit 1
jar cfe streamrec.jar pe.senati.streamrec.Main -C out .
echo "Listo: streamrec.jar actualizado."
