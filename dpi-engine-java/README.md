# DPI Engine - Deep Packet Inspection System (Java)

A comprehensive Deep Packet Inspection (DPI) engine written in Java that demonstrates network packet analysis, flow tracking, and application identification using SNI extraction from encrypted traffic.

## Quick Start

### Prerequisites
- **Java 11+** (JDK)
- **Python 3** (for generating test PCAP files)

### Build

**On Linux/macOS:**
```bash
chmod +x build.sh
./build.sh
```

**On Windows:**
```cmd
build.bat
```

### Generate Test Data

```bash
python3 generate_test_pcap.py
```

This creates `test_dpi.pcap` with sample traffic to YouTube, Facebook, Google, GitHub, and DNS.

### Run Simple Version (Single-threaded)

```bash
java -cp build com.dpi.engine.SimpleDPIEngine test_dpi.pcap output.pcap
```

### Run Multi-threaded Version

```bash
java -cp build com.dpi.engine.MultiThreadedDPIEngine test_dpi.pcap output.pcap --lbs 2 --fps 2
```

### With Blocking Rules

```bash
java -cp build com.dpi.engine.SimpleDPIEngine test_dpi.pcap output.pcap \
    --block-app YouTube \
    --block-app TikTok \
    --block-domain facebook \
    --block-ip 192.168.1.50
```

## Project Structure

```
dpi-engine-java/
├── src/main/java/com/dpi/
│   ├── models/              # Data structures
│   │   ├── AppType.java             # Application types enum
│   │   ├── FiveTuple.java           # Flow identifier
│   │   ├── Flow.java                # Connection metadata
│   │   ├── Packet.java              # Network packet
│   │   ├── ParsedPacket.java        # Parsed headers
│   │   ├── RawPacket.java           # Raw packet data
│   │   └── TypeUtils.java           # Type conversion utilities
│   │
│   ├── io/                  # Input/output
│   │   ├── PcapReader.java          # PCAP file reading
│   │   └── PcapWriter.java          # PCAP file writing
│   │
│   ├── parsing/             # Protocol parsing
│   │   ├── PacketParser.java        # Parse Ethernet/IP/TCP/UDP
│   │   └── SNIExtractor.java        # Extract SNI from TLS/HTTP
│   │
│   └── engine/              # DPI engine
│       ├── SimpleDPIEngine.java     # Single-threaded version
│       ├── MultiThreadedDPIEngine.java  # Multi-threaded version
│       ├── RuleManager.java         # Blocking rules
│       ├── Statistics.java          # Stats tracking
│       ├── ThreadSafeQueue.java     # Thread-safe queue
│       ├── FastPath.java            # DPI processing threads
│       └── LoadBalancer.java        # Load balancing threads
│
├── build.sh                 # Build script (Linux/macOS)
├── build.bat                # Build script (Windows)
├── generate_test_pcap.py    # Test data generator
└── README.md               # This file
```

## How It Works

### 1. PCAP Reading

```java
PcapReader reader = new PcapReader();
reader.open("capture.pcap");

RawPacket packet = new RawPacket();
while (reader.readNextPacket(packet)) {
    // Process packet
}
```

### 2. Protocol Parsing

Extracts headers from raw bytes:

```
Raw Bytes:
[0-13]   Ethernet Header
[14-33]  IP Header  
[34-53]  TCP Header
[54+]    Payload

Results in:
- Source/Destination MAC
- Source/Destination IP
- Source/Destination Port
- Protocol (TCP/UDP)
- Payload
```

### 3. Flow Tracking

Each connection is uniquely identified by the five-tuple:

```java
FiveTuple tuple = new FiveTuple(
    srcIp, dstIp,
    srcPort, dstPort,
    protocol
);

Flow flow = flows.get(tuple);  // Track per connection
```

### 4. SNI Extraction (Deep Inspection)

Extracts domain from TLS Client Hello:

```
TLS Client Hello:
├── Content Type: 0x16 (Handshake)
├── Version: TLS 1.0
├── Extensions
│   └── SNI (0x0000)
│       └── Server Name: "www.youtube.com"  ← EXTRACTED!
```

### 5. Application Classification

Maps SNI to app type:

```java
AppType app = TypeUtils.sniToAppType("www.youtube.com");
// Returns AppType.YOUTUBE
```

### 6. Blocking Rules

Block based on:
- **Source IP:** `192.168.1.50`
- **App Type:** `YouTube`, `TikTok`
- **Domain:** `facebook.com` (substring match)

### 7. Output

Writes forwarded packets to output PCAP file:

```java
writer.writePacket(timestamp, data);
```

## Single-threaded vs Multi-threaded

### Simple Version (`SimpleDPIEngine`)
- **Best for:** Learning, small captures (<1GB)
- **Performance:** Single thread processes all packets sequentially
- **Output:** Plain readable console output

```
[Reader] Processing packets...
[Reader] Done reading 77 packets

╔═══════════════════════════════════════════════════════════╗
║                    PROCESSING REPORT                      ║
╠═══════════════════════════════════════════════════════════╣
║ Total Packets:                                       77   ║
║ Total Bytes:                                       5738   ║
║ Forwarded:                                          69   ║
║ Dropped:                                             8   ║
╚═══════════════════════════════════════════════════════════╝
```

### Multi-threaded Version (`MultiThreadedDPIEngine`)
- **Best for:** Production, large captures (>1GB)
- **Performance:** Multiple LBs and FPs process in parallel
- **Scaling:** `--lbs N --fps M` creates N load balancers, each with M fast paths

```
╔═══════════════════════════════════════════════════════════╗
║       DPI ENGINE v2.0 (Multi-threaded)                     ║
╠═══════════════════════════════════════════════════════════╣
║ Load Balancers: 2     FPs per LB: 2    Total FPs: 4       ║
╚═══════════════════════════════════════════════════════════╝
```

**Architecture:**

```
┌─────────────────────┐
│  Reader Thread      │
│  (reads PCAP)       │
└──────────┬──────────┘
           │
    ┌──────┴──────┐
    ▼             ▼
┌────────┐    ┌────────┐
│ LB0    │    │ LB1    │  Load Balancers
└────┬───┘    └───┬────┘  (distribute work)
     │            │
  ┌──┴──┐      ┌──┴──┐
  ▼     ▼      ▼     ▼
┌────┬────┬────┬────┐
│FP0 │FP1 │FP2 │FP3 │  Fast Paths
└────┴────┴────┴────┘  (process packets)
     │    │    │    │
     └────┼────┼────┘
          │
          ▼
   ┌─────────────────┐
   │ Output Queue    │
   └────────┬────────┘
            │
            ▼
   ┌─────────────────┐
   │ Output Writer   │
   │ (writes PCAP)   │
   └─────────────────┘
```

## Key Features

### 1. **Consistent Hashing**
All packets of the same flow go to the same Fast Path:
```java
int fpIndex = hash(tuple) % numFastPaths;
```

This ensures:
- Flow state remains consistent
- No race conditions between threads
- Better CPU cache locality

### 2. **Thread-Safe Components**
- `ThreadSafeQueue<T>`: Blocking queue with timeout support
- `Statistics`: Atomic counters for thread-safe stats
- `RuleManager`: Synchronized collections for rule management

### 3. **Zero-Copy Design**
- Direct byte array manipulation
- Minimal object allocation
- Efficient memory usage

## Performance Tips

### For Single-threaded Version
- Good for PCAP < 100MB
- Suitable for learning and debugging
- Useful for traffic analysis

### For Multi-threaded Version
- Start with `--lbs 2 --fps 4` (8 total threads)
- Scale up to `--lbs 4 --fps 8` (32 threads) for large captures
- Adjust based on CPU cores: typically `fps = 2 * cores / num_lbs`

### Memory Optimization
- Packet queues default to 1024 entries
- Each packet ≈ 1-1500 bytes
- Typical memory: 100MB for full queues

## Extending the Project

### 1. Add New App Types

In `TypeUtils.sniToAppType()`:
```java
if (lowerSni.contains("twitch")) return AppType.TWITCH;
if (lowerSni.contains("discord")) return AppType.DISCORD;
```

### 2. Add Custom Blocking Logic

In `FastPath.processPacket()`:
```java
// Implement bandwidth throttling
if (shouldThrottle(flow)) {
    Thread.sleep(10);  // Delay packet processing
}
```

### 3. Add Real-time Dashboard

Create a stats thread:
```java
while (running) {
    System.out.println("Packets: " + stats.getTotalPackets());
    Thread.sleep(1000);
}
```

### 4. Add QUIC/HTTP3 Support

Create `QuicExtractor` for UDP port 443:
```java
if (parsed.getDestPort() == 443 && parsed.getProtocol() == 17) {
    extractQuicInitial(payload);
}
```

## Technical Details

### PCAP File Format

```
┌────────────────────────────┐
│ Global Header (24 bytes)   │
├────────────────────────────┤
│ Packet Header (16 bytes)   │
│ Packet Data (variable)     │
├────────────────────────────┤
│ Packet Header (16 bytes)   │
│ Packet Data (variable)     │
└────────────────────────────┘
```

### Ethernet Header (14 bytes)
```
Bytes 0-5:    Destination MAC
Bytes 6-11:   Source MAC
Bytes 12-13:  EtherType (0x0800 = IPv4)
```

### IPv4 Header (20 bytes minimum)
```
Byte 0:       Version (4 bits) + IHL (4 bits)
Byte 8:       TTL
Byte 9:       Protocol (6=TCP, 17=UDP)
Bytes 12-15:  Source IP
Bytes 16-19:  Destination IP
```

### TCP Header (20 bytes minimum)
```
Bytes 0-1:    Source Port
Bytes 2-3:    Destination Port
Bytes 4-7:    Sequence Number
Bytes 8-11:   Acknowledgment Number
Byte 12:      Data Offset (header length)
Byte 13:      Flags (SYN, ACK, FIN, etc.)
```

### TLS SNI Extension
Located in Client Hello extensions:
- Extension Type: 0x0000
- Contains: Server Name Indication (domain name)
- Transmitted in **plaintext** before encryption starts

## Troubleshooting

### "Invalid PCAP magic number"
- File might not be a valid PCAP
- Try: `file capture.pcap`
- Generate valid PCAP: `python3 generate_test_pcap.py`

### "Exception in thread: ArrayIndexOutOfBoundsException"
- Packet might be malformed
- Check PCAP file integrity
- Verify packet sizes are reasonable

### "OutOfMemoryError"
- Queue buffers taking too much memory
- Reduce queue capacity in `ThreadSafeQueue` constructor
- Process in smaller batches

### Performance Issues
- Single-threaded: Consider multi-threaded version
- Multi-threaded: Increase `--fps` parameter
- Check CPU usage with `top` (Linux) or Task Manager (Windows)

## What You'll Learn

1. **Network Protocols** - Ethernet, IP, TCP, UDP
2. **Packet Parsing** - Extracting headers from raw bytes
3. **Deep Inspection** - Analyzing encrypted protocol content
4. **Thread Safety** - Concurrent programming patterns
5. **Producer-Consumer Pattern** - Queue-based architecture
6. **Flow Tracking** - Stateful connection management
7. **Application Identification** - SNI extraction and domain matching

## Credits

This Java port implements the comprehensive DPI concepts described in the original documentation while leveraging Java's excellent concurrency libraries (`BlockingQueue`, `ConcurrentHashMap`, etc.) for thread-safe operations.

## License

Educational/Research use. Modify and distribute freely for learning purposes.

## Next Steps

1. **Run examples:** Execute with test PCAP and observe output
2. **Read code:** Start with `SimpleDPIEngine` for single-threaded logic
3. **Study threading:** Examine `MultiThreadedDPIEngine` for concurrency patterns
4. **Experiment:** Modify blocking rules and observe behavior
5. **Extend:** Add custom app types or filtering logic

---

**Enjoy learning about Deep Packet Inspection!** 🚀
