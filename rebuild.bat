@echo off
echo Cleaning and rebuilding project...
call gradlew.bat clean assembleDebug
echo Build complete!
pause
