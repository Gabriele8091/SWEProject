@echo off
REM Compile all Java sources under src\ into out\
set SOURCE_DIR=src
set OUT_DIR=out

if not exist %OUT_DIR% (
    mkdir %OUT_DIR%
)

echo Finding .java files...
for /R %SOURCE_DIR% %%f in (*.java) do (
    set FILES=%%f
)

REM If no files, inform the user
where /R %SOURCE_DIR% *.java >nul 2>&1 || (
    echo No Java source files found under %SOURCE_DIR%.
    exit /b 0
)

echo Compiling sources to %OUT_DIR%...
javac -d %OUT_DIR% %SOURCE_DIR%\**\*.java
if %ERRORLEVEL% neq 0 (
    echo javac failed with exit code %ERRORLEVEL%
    exit /b %ERRORLEVEL%
)

echo Compilation finished. Classes are in: %OUT_DIR%
