#!/bin/sh
# Compiles and runs the University ERP (requires JDK 8 or newer on PATH)
cd "$(dirname "$0")"
mkdir -p out
javac -encoding UTF-8 -d out $(find src -name "*.java") && java -cp out erp.Main
