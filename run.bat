@echo off
cd /d "%~dp0"
if not exist out mkdir out
dir /s /b src\*.java > out\sources.txt
javac -encoding UTF-8 -cp "lib/*" -d out @out\sources.txt
if errorlevel 1 exit /b 1
del out\sources.txt
java -Dfile.encoding=UTF-8 -cp "out;lib/*" Main
