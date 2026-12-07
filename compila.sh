#!/bin/bash
# Compila tutti i file .java dentro src/ nella cartella out/.
# Uso:  ./compila.sh
cd "$(dirname "$0")" || exit 1

echo "Compilazione in corso..."
mkdir -p out
javac -encoding UTF-8 -d out src/*.java

if [ $? -eq 0 ]; then
  echo "Compilazione completata. Ora puoi eseguire: ./esegui.sh"
else
  echo "Errore di compilazione."
fi
