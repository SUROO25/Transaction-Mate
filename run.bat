@echo off
if not exist out mkdir out
echo Compiling TransactionMate...
dir /s /b src\*.java > sources.txt
javac -d out @sources.txt
del sources.txt
echo Starting server on http://localhost:8080 ...
java -cp out com.transactionmate.Main %*
