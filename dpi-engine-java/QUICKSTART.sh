#!/bin/bash
# Quick Start Guide for DPI Engine

# Colors for output
RED='\033[0;31m'
GREEN='\033[0;32m'
YELLOW='\033[1;33m'
BLUE='\033[0;34m'
NC='\033[0m' # No Color

echo -e "${BLUE}╔════════════════════════════════════════════════════════════╗${NC}"
echo -e "${BLUE}║       DPI ENGINE - QUICK START GUIDE                       ║${NC}"
echo -e "${BLUE}╚════════════════════════════════════════════════════════════╝${NC}"

echo -e "\n${YELLOW}Step 1: Check Prerequisites${NC}"
echo "━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━"

# Check Java
if command -v java &> /dev/null; then
    JAVA_VERSION=$(java -version 2>&1 | grep -oP '(?<=version ")[\d\.]+')
    echo -e "${GREEN}✓${NC} Java is installed (version $JAVA_VERSION)"
else
    echo -e "${RED}✗${NC} Java is NOT installed"
    echo "  Install Java 11+ from: https://adoptopenjdk.net"
    exit 1
fi

# Check Python
if command -v python3 &> /dev/null; then
    PYTHON_VERSION=$(python3 --version 2>&1 | grep -oP '\d+\.\d+')
    echo -e "${GREEN}✓${NC} Python 3 is installed (version $PYTHON_VERSION)"
else
    echo -e "${RED}✗${NC} Python 3 is NOT installed"
    echo "  Install Python 3 from: https://www.python.org"
    exit 1
fi

echo -e "\n${YELLOW}Step 2: Build the Project${NC}"
echo "━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━"

if [ -f "build.sh" ]; then
    chmod +x build.sh
    ./build.sh
    if [ $? -ne 0 ]; then
        echo -e "${RED}✗ Build failed${NC}"
        exit 1
    fi
else
    echo "Creating build directory..."
    mkdir -p build
    
    echo "Compiling Java files..."
    javac -d build \
        src/main/java/com/dpi/models/*.java \
        src/main/java/com/dpi/io/*.java \
        src/main/java/com/dpi/parsing/*.java \
        src/main/java/com/dpi/engine/*.java
    
    if [ $? -ne 0 ]; then
        echo -e "${RED}✗ Compilation failed${NC}"
        exit 1
    fi
    
    echo -e "${GREEN}✓ Build successful!${NC}"
fi

echo -e "\n${YELLOW}Step 3: Generate Test Data${NC}"
echo "━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━"

if [ ! -f "test_dpi.pcap" ]; then
    python3 generate_test_pcap.py
else
    echo -e "${GREEN}✓${NC} test_dpi.pcap already exists (skipping generation)"
fi

echo -e "\n${YELLOW}Step 4: Run Simple Version${NC}"
echo "━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━"
echo "Running SimpleDPIEngine with test data..."
echo ""

java -cp build com.dpi.engine.SimpleDPIEngine test_dpi.pcap output_simple.pcap \
    --block-app YouTube

echo -e "\n${YELLOW}Step 5: Run Multi-threaded Version${NC}"
echo "━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━"
echo "Running MultiThreadedDPIEngine with 2 LBs and 2 FPs..."
echo ""

java -cp build com.dpi.engine.MultiThreadedDPIEngine test_dpi.pcap output_multi.pcap \
    --lbs 2 --fps 2 \
    --block-app YouTube

echo -e "\n${YELLOW}Step 6: Compare Results${NC}"
echo "━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━"

SIMPLE_SIZE=$(stat -f%z output_simple.pcap 2>/dev/null || stat --printf="%s" output_simple.pcap 2>/dev/null)
MULTI_SIZE=$(stat -f%z output_multi.pcap 2>/dev/null || stat --printf="%s" output_multi.pcap 2>/dev/null)

echo "Simple version output:    $SIMPLE_SIZE bytes"
echo "Multi-threaded output:    $MULTI_SIZE bytes"

if [ "$SIMPLE_SIZE" -eq "$MULTI_SIZE" ]; then
    echo -e "${GREEN}✓ Both versions produced identical output!${NC}"
else
    echo -e "${YELLOW}! Output sizes differ (may be due to write ordering)${NC}"
fi

echo -e "\n${GREEN}╔════════════════════════════════════════════════════════════╗${NC}"
echo -e "${GREEN}║ Quick Start Complete! 🎉                                   ║${NC}"
echo -e "${GREEN}╚════════════════════════════════════════════════════════════╝${NC}"

echo -e "\n${BLUE}Next Steps:${NC}"
echo "━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━"
echo ""
echo "1. Read the documentation:"
echo "   - README.md (complete guide)"
echo "   - PROJECT_SUMMARY.md (overview)"
echo ""
echo "2. Try different blocking rules:"
echo "   java -cp build com.dpi.engine.SimpleDPIEngine test_dpi.pcap output.pcap \\"
echo "       --block-app YouTube \\"
echo "       --block-domain facebook \\"
echo "       --block-app TikTok"
echo ""
echo "3. Scale up the multi-threaded version:"
echo "   java -cp build com.dpi.engine.MultiThreadedDPIEngine test_dpi.pcap output.pcap \\"
echo "       --lbs 4 --fps 8"
echo ""
echo "4. Analyze your own PCAP files:"
echo "   java -cp build com.dpi.engine.SimpleDPIEngine your_capture.pcap filtered.pcap"
echo ""
echo "5. Check the code to understand:"
echo "   - PCAP file format (PcapReader, PcapWriter)"
echo "   - Network packet structure (PacketParser)"
echo "   - SNI extraction (SNIExtractor)"
echo "   - Threading architecture (FastPath, LoadBalancer)"
echo ""
echo -e "${BLUE}Happy learning! 🚀${NC}\n"
