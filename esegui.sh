#!/bin/bash
# Avvia il programma gia' compilato (esegui prima ./compila.sh).
# Uso:  ./esegui.sh
cd "$(dirname "$0")" || exit 1

if [ ! -d out ]; then
  echo "La cartella out/ non esiste: esegui prima ./compila.sh"
  exit 1
fi

java -cp out Main
