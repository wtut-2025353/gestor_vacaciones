@echo off
title Gestor de Vacaciones
cd /d "%~dp0"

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