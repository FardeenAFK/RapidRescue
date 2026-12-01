#!/bin/zsh
# Double-click to open RapidRescue (works even if Java is not linked system-wide).
cd "$(dirname "$0")"
if [ -x /opt/homebrew/opt/openjdk/bin/java ]; then JAVA=/opt/homebrew/opt/openjdk/bin/java; else JAVA=java; fi
"$JAVA" -jar RapidRescue.jar &
disown
