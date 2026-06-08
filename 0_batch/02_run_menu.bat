@echo off
set JAVA_HOME=C:\PROGRA~1\JAVA\JDK-25
set M2_HOME=c:\tools\apache-maven
set JAR_FILE=target\A.jar
set MAIN_CLASS=kp.Application
cd ..

:menu
set KEY=
set ARG=
echo.
echo - - - - - - - - - - - - - - -
echo [A] Redis - index and query vectors
echo [B] Redis - index and query embeddings
::echo [C]
::echo [D]
::echo [E]
::echo [F]
::echo [G]
::echo [H]
::echo [I]
::echo [J]
::echo [K]
::echo [L]
::echo [M]
::echo [N]
::echo [O]
::echo [P]
::echo [Q]
::echo [R]
::echo [S]
::echo [T]
::echo [U]
::echo [V]
::echo [W]
::echo [X]
::echo [Y]
::echo [Z]
echo - - - - - - - - - - - - - - -
echo any other key quits
set /P KEY="Select the key: "
if /i "%KEY:~0,1%"=="A" (
  set LABEL=[%KEY%] run application
  set MODULE=A
  set ARG=RED_01
  call :RunApplication
) else if /i "%KEY%"=="B" (
  set LABEL=[%KEY%] run application
  set MODULE=A
  set ARG=RED_02
  call :RunApplication
@REM ) else if /i "%KEY%"=="C" (
@REM ) else if /i "%KEY%"=="D" (
@REM ) else if /i "%KEY%"=="E" (
@REM ) else if /i "%KEY%"=="F" (
@REM ) else if /i "%KEY%"=="G" (
@REM ) else if /i "%KEY%"=="H" (
@REM ) else if /i "%KEY%"=="I" (
@REM ) else if /i "%KEY%"=="J" (
@REM ) else if /i "%KEY%"=="K" (
@REM ) else if /i "%KEY%"=="L" (
@REM ) else if /i "%KEY%"=="M" (
@REM ) else if /i "%KEY%"=="N" (
@REM ) else if /i "%KEY%"=="O" (
@REM ) else if /i "%KEY%"=="P" (
@REM ) else if /i "%KEY%"=="Q" (
@REM ) else if /i "%KEY%"=="R" (
@REM ) else if /i "%KEY%"=="S" (
@REM ) else if /i "%KEY%"=="T" (
@REM ) else if /i "%KEY%"=="U" (
@REM ) else if /i "%KEY%"=="V" (
@REM ) else if /i "%KEY%"=="W" (
@REM ) else if /i "%KEY%"=="X" (
@REM ) else if /i "%KEY%"=="Y" (
@REM ) else if /i "%KEY%"=="Z" (
) else (
  goto :eof
)
cls
goto menu
:: =================================================================================================================================================
:RunApplication
cls
chcp 65001 > nul 2>&1
%JAVA_HOME%\bin\java --enable-native-access=ALL-UNNAMED -cp %MODULE%\%JAR_FILE% %MAIN_CLASS% %ARG%
call :RedLabelAndPause
cls
goto :eof
:: =================================================================================================================================================
:RedLabelAndPause
powershell -Command Write-Host "FINISH %LABEL%" -foreground "Red"
pause
goto :eof
:: =================================================================================================================================================