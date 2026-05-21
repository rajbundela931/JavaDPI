@echo off
REM Build script for DPI Engine (Windows)

echo Building DPI Engine (Java)...

set SRC_DIR=src\main\java\com\dpi
set OUTPUT_DIR=build

REM Create output directory
if not exist %OUTPUT_DIR% mkdir %OUTPUT_DIR%

echo Compiling Java files...
javac -d %OUTPUT_DIR% ^
    %SRC_DIR%\models\*.java ^
    %SRC_DIR%\io\*.java ^
    %SRC_DIR%\parsing\*.java ^
    %SRC_DIR%\engine\*.java

if %ERRORLEVEL% EQU 0 (
    echo.
    echo Build successful!
    echo.
    echo To run the simple version:
    echo   java -cp build com.dpi.engine.SimpleDPIEngine input.pcap output.pcap
    echo.
    echo To run the multi-threaded version:
    echo   java -cp build com.dpi.engine.MultiThreadedDPIEngine input.pcap output.pcap [--lbs 2] [--fps 2]
    echo.
    echo To generate test PCAP:
    echo   python generate_test_pcap.py
) else (
    echo Build failed!
    exit /b 1
)
