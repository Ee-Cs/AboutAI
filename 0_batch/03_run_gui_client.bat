@echo off
set JAVA_HOME=C:\PROGRA~1\JAVA\JDK-25
set JAR_FILE=A\target\A.jar
set MAIN_CLASS=kp.gui.GuiClientLauncher
cd ..
chcp 65001 > nul 2>&1
%JAVA_HOME%\bin\java --enable-native-access=ALL-UNNAMED -cp %JAR_FILE% %MAIN_CLASS%
::pause