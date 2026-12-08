#!/usr/bin/env bash
set -e
mkdir -p out
javac -d out $(find src test -name "*.java")
echo "Build selesai."