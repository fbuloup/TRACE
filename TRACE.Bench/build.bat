@echo off
rem Builds trace-bench.jar (Java 17 or later). The jar expects the libs\ folder next to it.
cd /d "%~dp0"
if exist bin rmdir /s /q bin
mkdir bin
dir /s /b src\*.java > bin\sources.txt
javac --release 17 -encoding UTF-8 -cp "libs\VciJava.jar;libs\jssc-2.8.0.jar" -d bin @bin\sources.txt || exit /b 1
(echo Main-Class: fr.univamu.ism.trace.bench.BenchSender& echo Class-Path: libs/VciJava.jar libs/jssc-2.8.0.jar) > bin\MANIFEST.MF
jar --create --file trace-bench.jar --manifest bin\MANIFEST.MF -C bin fr || exit /b 1
echo trace-bench.jar built
