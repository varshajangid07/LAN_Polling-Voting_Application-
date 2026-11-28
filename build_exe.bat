@echo off
echo Step 1: compiling java files...
if not exist bin mkdir bin
if not exist dist mkdir dist
javac -d bin src\*.java
if errorlevel 1 goto error

echo Step 2: making jar file...
jar cfe dist\VotingPortal.jar Main -C bin .
if errorlevel 1 goto error

echo Step 3: making exe installer (needs WiX)...
jpackage --type exe --name VotingPortal --app-version 1.0.0 --input dist --main-jar VotingPortal.jar --main-class Main --dest installer --win-shortcut --win-menu --win-dir-chooser
if errorlevel 1 goto error

echo.
echo Done! Installer is inside the installer folder.
pause
exit /b

:error
echo.
echo Something went wrong, read the message above.
pause
