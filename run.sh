#!/usr/bin/env bash
set -e
mkdir -p out
echo "Compiling TransactionMate..."
javac -d out $(find src -name "*.java")
echo "Starting server on http://localhost:8080 ..."
java -cp out com.transactionmate.Main "$@"
