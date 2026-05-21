#pragma once

#include <cstdint>
#include <string>
#include <optional>
#include <unordered_map>

// Application type enum
enum class AppType {
    UNKNOWN,
    HTTP,
    HTTPS,
    DNS,
    GOOGLE,
    YOUTUBE,
    FACEBOOK,
    GITHUB,
    TWITTER,
    TIKTOK,
    TWITCH,
    NETFLIX,
    AMAZON,
    SSL_TLS,
};

// Five-tuple (flow identifier)
struct FiveTuple {
    uint32_t src_ip;
    uint16_t src_port;
    uint32_t dst_ip;
    uint16_t dst_port;
    uint8_t protocol;

    bool operator==(const FiveTuple& other) const;
    std::string toString() const;
};

// Hash function for FiveTuple
struct FiveTupleHash {
    size_t operator()(const FiveTuple& tuple) const;
};

// Flow information
struct Flow {
    FiveTuple tuple;
    std::string sni;          // Server Name Indication
    std::string http_host;    // HTTP Host header
    AppType app_type;
    bool blocked;
    uint32_t packet_count;
    uint64_t byte_count;
    uint64_t first_seen;      // Timestamp
    uint64_t last_seen;       // Timestamp

    Flow();
    explicit Flow(const FiveTuple& t);
};

// Raw packet data
struct RawPacket {
    uint32_t ts_sec;
    uint32_t ts_usec;
    uint32_t incl_len;
    uint32_t orig_len;
    uint8_t* data;

    RawPacket();
    ~RawPacket();
};

// Parsed packet data
struct ParsedPacket {
    // Layer 2
    uint8_t src_mac[6];
    uint8_t dest_mac[6];
    uint16_t eth_type;

    // Layer 3
    uint8_t ip_version;
    uint8_t ip_header_len;
    uint16_t total_length;
    uint8_t ttl;
    uint8_t protocol;
    uint32_t src_ip;
    uint32_t dest_ip;

    // Layer 4
    bool has_tcp;
    bool has_udp;
    uint16_t src_port;
    uint16_t dest_port;
    uint32_t seq_number;
    uint32_t ack_number;
    uint8_t tcp_flags;

    // Payload
    const uint8_t* payload;
    size_t payload_length;

    ParsedPacket();
};

// Packet structure
struct Packet {
    FiveTuple tuple;
    uint32_t ts_sec;
    uint32_t ts_usec;
    uint8_t* data;
    uint32_t length;
    uint32_t original_length;

    Packet();
    ~Packet();
    Packet(const Packet& other) = delete;
    Packet& operator=(const Packet& other) = delete;
    Packet(Packet&& other) noexcept;
    Packet& operator=(Packet&& other) noexcept;
};

// Helper functions
std::string ipToString(uint32_t ip);
uint32_t stringToIP(const std::string& ip_str);
std::string macToString(const uint8_t* mac);
std::string appTypeToString(AppType type);
AppType sniToAppType(const std::string& sni);
