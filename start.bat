@echo off
chcp 65001 >nul
title Сервисный центр — приложение (не закрывать это окно)
cd /d "%~dp0"
set "JAVA_HOME=C:\Program Files\Microsoft\jdk-17.0.21.103-hotspot"
echo Запуск приложения http://localhost:8080 ...
echo Для остановки нажмите Ctrl+C или закройте это окно.
"%JAVA_HOME%\bin\java.exe" -Dfile.encoding=UTF-8 -jar target\service-center-1.0.0.jar --spring.profiles.active=postgres --server.port=8080
pause
