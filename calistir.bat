@echo off
chcp 65001 >nul
cd /d "%~dp0"
title Akilli Ev Otomasyon Sistemi

where java >nul 2>nul
if errorlevel 1 (
    echo Java bulunamadi. Lutfen JDK 17 veya ustunu kurun ya da projeyi IntelliJ IDEA ile acin.
    pause
    exit /b 1
)

if exist "AkilliEv.jar" (
    start "" javaw -Dfile.encoding=UTF-8 -jar "AkilliEv.jar"
    exit /b 0
)

echo JAR bulunamadi, kaynak koddan derleniyor...
if exist out rmdir /s /q out
mkdir out
dir /s /b src\*.java > sources.txt
javac -encoding UTF-8 -d out @sources.txt
if errorlevel 1 (
    del sources.txt
    echo Derleme hatasi!
    pause
    exit /b 1
)
del sources.txt
start "" javaw -Dfile.encoding=UTF-8 -cp out akilliev.Main
