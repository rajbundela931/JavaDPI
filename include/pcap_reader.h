#pragma once

#include <string>
#include <cstdint>
#include "types.h"

class PcapReader {
public:
    PcapReader();
    ~PcapReader();

    bool open(const std::string& filename);
    bool readNextPacket(RawPacket& packet);
    void close();

    bool isValid() const;
    bool isOpen() const;

    uint32_t getSnaplen() const { return snaplen_; }
    uint32_t getNetwork() const { return network_; }

private:
    struct PcapGlobalHeader {
        uint32_t magic_number;
        uint16_t version_major;
        uint16_t version_minor;
        int32_t thiszone;
        uint32_t sigfigs;
        uint32_t snaplen;
        uint32_t network;
    };

    struct PcapPacketHeader {
        uint32_t ts_sec;
        uint32_t ts_usec;
        uint32_t incl_len;
        uint32_t orig_len;
    };

    FILE* file_;
    uint32_t snaplen_;
    uint32_t network_;
    bool is_open_;
    bool swap_bytes_;  // For endianness

    bool readGlobalHeader();
    uint32_t readUint32(uint32_t value);
    uint16_t readUint16(uint16_t value);
};
