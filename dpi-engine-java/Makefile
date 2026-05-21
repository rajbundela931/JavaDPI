.PHONY: build run-simple run-multi clean generate-test help

# Java compiler
JAVAC := javac
JAVA := java

# Directories
SRC_DIR := src/main/java/com/dpi
BUILD_DIR := build
CLASSPATH := $(BUILD_DIR)

# Main classes
SIMPLE_ENGINE := com.dpi.engine.SimpleDPIEngine
MULTI_ENGINE := com.dpi.engine.MultiThreadedDPIEngine

help:
	@echo "DPI Engine - Makefile Commands"
	@echo ""
	@echo "make build           - Build all Java files"
	@echo "make generate-test   - Generate test PCAP file"
	@echo "make run-simple      - Run simple version with test PCAP"
	@echo "make run-multi       - Run multi-threaded version with test PCAP"
	@echo "make clean           - Remove build artifacts"
	@echo "make help            - Show this help message"

build:
	@echo "Building DPI Engine..."
	@mkdir -p $(BUILD_DIR)
	@$(JAVAC) -d $(BUILD_DIR) \
		$(SRC_DIR)/models/*.java \
		$(SRC_DIR)/io/*.java \
		$(SRC_DIR)/parsing/*.java \
		$(SRC_DIR)/engine/*.java
	@echo "✓ Build successful!"

generate-test:
	@echo "Generating test PCAP file..."
	@python3 generate_test_pcap.py

run-simple: build generate-test
	@echo "Running simple version..."
	@$(JAVA) -cp $(CLASSPATH) $(SIMPLE_ENGINE) test_dpi.pcap output_simple.pcap \
		--block-app YouTube \
		--block-domain tiktok

run-multi: build generate-test
	@echo "Running multi-threaded version..."
	@$(JAVA) -cp $(CLASSPATH) $(MULTI_ENGINE) test_dpi.pcap output_multi.pcap \
		--lbs 2 --fps 2 \
		--block-app YouTube \
		--block-domain tiktok

clean:
	@echo "Cleaning build artifacts..."
	@rm -rf $(BUILD_DIR)
	@rm -f output_simple.pcap output_multi.pcap
	@echo "✓ Clean complete!"

.DEFAULT_GOAL := help
