@echo off
setlocal EnableExtensions DisableDelayedExpansion
chcp 65001 >nul
cd /d "%~dp0" || exit /b 1

if not exist "out" mkdir "out"

(
    for /r src %%F in (*.java) do (
        set "p=%%~fF"
        setlocal EnableDelayedExpansion
        echo "!p:\=\\!"
        endlocal
    )
) > "out\sources.txt"

javac -J-Dfile.encoding=UTF-8 -encoding UTF-8 -cp "lib/*" -d out @out\sources.txt
if errorlevel 1 exit /b 1

del "out\sources.txt"
java -Dfile.encoding=UTF-8 -cp "out;lib/*" Main %*