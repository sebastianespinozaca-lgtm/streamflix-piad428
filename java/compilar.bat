@echo off
chcp 65001 >nul
cd /d "%~dp0"

where javac >nul 2>&1
if errorlevel 1 (
  echo Se necesita un JDK 8 o superior en el PATH para recompilar.
  echo El JAR incluido ya funciona con solo el runtime.
  pause
  exit /b 1
)

if not exist out mkdir out
dir /s /b src\*.java > fuentes.txt
javac -encoding UTF-8 -d out @fuentes.txt
if errorlevel 1 (
  echo La compilacion fallo.
  pause
  exit /b 1
)

jar cfe streamrec.jar pe.senati.streamrec.Main -C out .
echo Listo: streamrec.jar actualizado.
pause
