#!/usr/bin/env bash
# Build RapidRescue: compile, run the tests, make RapidRescue.jar
set -e
cd "$(dirname "$0")"
if [ -x /opt/homebrew/opt/openjdk/bin/javac ]; then export PATH="/opt/homebrew/opt/openjdk/bin:$PATH"; fi
rm -rf out && mkdir -p out
javac --release 17 -encoding UTF-8 -d out $(find src test -name "*.java")
java -cp out rapidrescue.RapidRescueTests
java -cp out rapidrescue.ComplexityCheck
printf "Main-Class: rapidrescue.Main\n" > out/manifest.txt
jar cfm RapidRescue.jar out/manifest.txt -C out rapidrescue
echo "Built RapidRescue.jar  ->  java -jar RapidRescue.jar   (add --console for the text menu)"
