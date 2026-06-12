@echo off
set JAVA_HOME=C:\PROGRA~1\JAVA\JDK-25
set M2_HOME=c:\tools\apache-maven
set JAR_FILE=A\target\A.jar
set QUIET=--quiet
cd ..
@powershell -Command Write-Host "START" -foreground "Green"
call %M2_HOME%\bin\mvn %QUIET% clean package
@powershell -Command Write-Host "FINISH" -foreground "Red"
pause
chcp 65001 > nul 2>&1

::set MAIN_CLASS=kp.gui.GuiClientLauncher
::set MAIN_CLASS=kp.clients.redis.services.EmployeeIndexedSearchService
set MAIN_CLASS=kp.clients.redis.services.Aaa

%JAVA_HOME%\bin\java --enable-native-access=ALL-UNNAMED -cp %JAR_FILE% %MAIN_CLASS%
pause