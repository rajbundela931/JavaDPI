#pragma once

#include <cstdint>
#include "types.h"

class PacketParser {
public:
    static bool parse(const RawPacket& raw, ParsedPacket& parsed);
    
private:
    static bool parseEthernet(const RawPacket& raw, ParsedPacket& parsed);
    static bool parseIPv4(const RawPacket& raw, ParsedPacket& parsed, size_t& offset);
    static bool parseTCP(const RawPacket& raw, ParsedPacket& parsed, size_t offset);
    static bool parseUDP(const RawPacket& raw, ParsedPacket& parsed, size_t offset);
    
    static uint16_t readUint16BE(const uint8_t* data);
    static uint32_t readUint32BE(const uint8_t* data);
};
