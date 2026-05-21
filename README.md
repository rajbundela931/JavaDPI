# 🌐 JavaDPI: Deep Packet Inspection Tool

**A core networking application built with Java for real-time network monitoring and Deep Packet Inspection (DPI).**

JavaDPI is designed to apply advanced concepts of client-server architecture and network monitoring. By integrating `pcap` libraries, this tool allows developers and network administrators to capture, parse, and analyze live network traffic at the packet level to track data exchanges between nodes.

---

## ✨ Key Features

* **Deep Packet Inspection (DPI):** Integrated `pcap` libraries to capture, parse, and deeply analyze live network traffic structures.
* **Real-Time Packet Filtering:** Implemented dynamic filtering to monitor specific data exchanges and isolate relevant network traffic.
* **Socket Monitoring:** Utilizes advanced socket programming to track message transfers and data flow between specific client-server nodes.
* **Live Traffic Analysis:** Processes network packets at the data link layer to extract actionable insights and network events.

## 🛠️ Tech Stack

* **Language:** Java (JDK 11+)
* **Core Concepts:** Socket Programming, Client-Server Architecture, Networking Protocols (TCP/UDP/IP)
* **Libraries:** `pcap` integration (e.g., Pcap4j or jPcap)

## ⚙️ Prerequisites

Because this application interacts directly with the Data Link layer of your network interface, it requires specific system-level drivers to capture packets.

1.  **Java Development Kit (JDK):** Make sure JDK 11 or higher is installed.
2.  **Packet Capture Driver:**
    * **Windows:** Install [Npcap](https://npcap.com/). *(Important: Check the box for "Install Npcap in WinPcap API-compatible Mode" during installation).*
    * **Linux (Ubuntu/Debian):** Run `sudo apt-get install libpcap-dev`
    * **macOS:** `libpcap` is usually installed by default.

## 🚀 Installation & Setup

1. **Clone the repository:**
   ```bash
   git clone [https://github.com/rajbundela931/JavaDPI.git](https://github.com/rajbundela931/JavaDPI.git)
   cd JavaDPI

3. Compile the Application:
(Ensure your specific pcap wrapper library .jar is included in your classpath if you are compiling manually)

Bash
javac -d bin src/**/*.java
💻 Usage
⚠️ Important Security Note: Packet capture requires administrative or root privileges to access the network interface hardware.

Run the Application:
Navigate to the project directory and run the main class with elevated privileges.

Linux / macOS:

Bash
sudo java -cp bin com.javadpi.Main
Windows:
(Open Command Prompt or PowerShell as Administrator)

Bash
java -cp bin com.javadpi.Main
Select Interface: The terminal will display a list of available network interfaces. Enter the index number of the interface you wish to monitor.

Monitor Traffic: The console will begin outputting real-time packet data, socket connections, and deep inspection logs based on your filtering criteria.

🤝 Contributing
Contributions, issues, and feature requests are welcome! Feel free to check the issues page if you want to contribute.

📜 License
This project is open-source and available under the MIT License.
   ```bash
   git clone [https://github.com/rajbundela931/JavaDPI.git](https://github.com/rajbundela931/JavaDPI.git)
   cd JavaDPI
