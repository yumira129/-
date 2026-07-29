@echo off
cd /d %~dp0
call mvn package
echo.
echo Gotovo: target\DontBots.jar
pause
