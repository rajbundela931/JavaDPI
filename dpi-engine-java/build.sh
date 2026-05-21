#!/bin/bash
# Build script for DPI Engine

echo "Building DPI Engine (Java)..."

SRC_DIR="src/main/java/com/dpi"
OUTPUT_DIR="build"
CLASSPATH="build"

# Create output directory
mkdir -p $OUTPUT_DIR

# Compile all Java files
echo "Compiling Java files..."
javac -d $OUTPUT_DIR \
    $SRC_DIR/models/*.java \
    $SRC_DIR/io/*.java \
    $SRC_DIR/parsing/*.java \
    $SRC_DIR/engine/*.java

if [ $? -eq 0 ]; then
    echo "✓ Build successful!"
    echo ""
    echo "To run the simple version:"
    echo "  java -cp build com.dpi.engine.SimpleDPIEngine input.pcap output.pcap"
    echo ""
    echo "To run the multi-threaded version:"
    echo "  java -cp build com.dpi.engine.MultiThreadedDPIEngine input.pcap output.pcap [--lbs 2] [--fps 2]"
    echo ""
    echo "To generate test PCAP:"
    echo "  python3 generate_test_pcap.py"
else
    echo "✗ Build failed!"
    exit 1
fi
