#!/usr/bin/env bash
set -e
cd "$(dirname "$0")"
mvn package
echo ""
echo "Готово: target/DontBots.jar"
