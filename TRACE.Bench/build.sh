#!/bin/sh
# Builds trace-bench.jar (Java 17 or later). The jar expects the libs/ folder next to it.
set -e
cd "$(dirname "$0")"
rm -rf bin && mkdir bin
javac --release 17 -encoding UTF-8 -cp "libs/VciJava.jar:libs/jssc-2.8.0.jar" -d bin $(find src -name "*.java")
printf 'Main-Class: fr.univamu.ism.trace.bench.BenchSender\nClass-Path: libs/VciJava.jar libs/jssc-2.8.0.jar\n' > bin/MANIFEST.MF
jar --create --file trace-bench.jar --manifest bin/MANIFEST.MF -C bin fr
echo "trace-bench.jar built"
