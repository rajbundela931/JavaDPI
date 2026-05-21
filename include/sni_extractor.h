#pragma once

#include <cstdint>
#include <string>
#include <optional>

class SNIExtractor {
public:
    // Extract SNI from TLS Client Hello
    static std::optional<std::string> extractTLS(const uint8_t* payload, size_t length);
    
    // Extract Host from HTTP request
    static std::optional<std::string> extractHTTP(const uint8_t* payload, size_t length);

private:
    static uint16_t readUint16BE(const uint8_t* data);
    static uint32_t readUint32BE(const uint8_t* data);
    static bool isTLSClientHello(const uint8_t* payload, size_t length);
};
