@echo off
REM Opens RapidRescue and starts the guided demo (needs Java 17+).
start "" javaw -jar "%~dp0RapidRescue.jar" --demo
