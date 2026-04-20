@echo off
set "JAVA_HOME=C:\Program Files\Eclipse Adoptium\jdk-21.0.6+7"
set "PATH=%JAVA_HOME%\bin;%PATH%"
cd /d "%~dp0"
mvn javafx:run
