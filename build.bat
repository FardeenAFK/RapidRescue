@echo off
REM Build RapidRescue on Windows: compile, run the tests, make RapidRescue.jar
cd /d "%~dp0"
if exist out rmdir /s /q out
mkdir out
dir /s /b src\*.java test\*.java > sources.txt
javac --release 17 -encoding UTF-8 -d out @sources.txt || exit /b 1
del sources.txt
java -cp out rapidrescue.RapidRescueTests || exit /b 1
java -cp out rapidrescue.ComplexityCheck || exit /b 1
echo Main-Class: rapidrescue.Main> out\manifest.txt
jar cfm RapidRescue.jar out\manifest.txt -C out rapidrescue
echo Built RapidRescue.jar  -  run: java -jar RapidRescue.jar   (add --console for the text menu)
