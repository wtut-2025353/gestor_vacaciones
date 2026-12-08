@echo off
title Gestor de Vacaciones
cd /d "%~dp0"

if not exist "%JAVA_HOME%\bin\javac.exe" (
    for /d %%i in ("C:\Program Files\Java\jdk-21*") do set "JAVA_HOME=%%~fi"
)
if not exist "%JAVA_HOME%\bin\javac.exe" (
    for /d %%i in ("C:\Program Files\Java\jdk-*") do set "JAVA_HOME=%%~fi"
)
if not exist "%JAVA_HOME%\bin\javac.exe" (
    echo No se encontro un JDK valido y JAVA_HOME no esta configurado.
    pause
    exit /b 1
)
set "PATH=%JAVA_HOME%\bin;%PATH%"

echo Limpiando y compilando la aplicacion...
call mvnw.cmd clean package -DskipTests
if errorlevel 1 (
    echo Error al compilar la aplicacion. No se iniciara el JAR.
    pause
    exit /b 1
)

echo Iniciando Gestor de Vacaciones...
java -Xms64m -Xmx384m -jar target\gestor_vacaciones-0.0.1-SNAPSHOT.jar
pause