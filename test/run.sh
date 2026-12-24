#!/bin/sh
# Testes das regras puras. Precisa de ANDROID_JAR (usa o org.json dele).
set -e
cd "$(dirname "$0")/.."
D=$(mktemp -d); J=app/src/main/java/br/com/salomao/dashboardleitura
javac -encoding UTF-8 --release 8 -nowarn -cp "$ANDROID_JAR" -d "$D" $J/Logica.java $J/Acervo.java $J/Anotacao.java $J/Backup.java $J/Dicionario.java $J/Treino.java test/*.java
java -cp "$D:$ANDROID_JAR" LogicaTest
java -cp "$D:$ANDROID_JAR" AcervoTest
java -cp "$D:$ANDROID_JAR" NovidadesTest
java -cp "$D:$ANDROID_JAR" TreinoTest "$@"
rm -rf "$D"
