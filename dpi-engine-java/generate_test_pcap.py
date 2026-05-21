#!/usr/bin/env python3
"""
Generate test PCAP file with sample traffic for DPI testing
"""

import struct
import time
import random
from io import BytesIO

# PCAP constants
PCAP_MAGIC = 0xa1b2c3d4
PCAP_VERSION_MAJOR = 2
PCAP_VERSION_MINOR = 4
PCAP_SNAPLEN = 65535
PCAP_NETWORK = 1  # Ethernet

def write_pcap_global_header(f):
    """Write PCAP global header"""
    f.write(struct.pack('<I', PCAP_MAGIC))
    f.write(struct.pack('<HH', PCAP_VERSION_MAJOR, PCAP_VERSION_MINOR))
    f.write(struct.pack('<i', 0))  # thiszone
    f.write(struct.pack('<I', 0))  # sigfigs
    f.write(struct.pack('<I', PCAP_SNAPLEN))
    f.write(struct.pack('<I', PCAP_NETWORK))

def write_pcap_packet(f, packet_data, ts_sec, ts_usec):
    """Write a packet to PCAP file"""
    incl_len = len(packet_data)
    orig_len = len(packet_data)
    
    f.write(struct.pack('<I', ts_sec))
    f.write(struct.pack('<I', ts_usec))
    f.write(struct.pack('<I', incl_len))
    f.write(struct.pack('<I', orig_len))
    f.write(packet_data)

def create_ethernet_header(src_mac, dst_mac, eth_type):
    """Create Ethernet header"""
    return dst_mac + src_mac + struct.pack('>H', eth_type)

def create_ipv4_header(src_ip, dst_ip, protocol, payload_len):
    """Create IPv4 header"""
    version_ihl = 0x45  # Version 4, IHL 5
    dscp_ecn = 0
    total_len = 20 + payload_len
    identification = random.randint(0, 65535)
    flags_frag_offset = 0x4000  # Don't fragment
    ttl = 64
    checksum = 0  # We'll skip checksum for simplicity
    
    header = struct.pack('>BHHHBBH',
        version_ihl,
        dscp_ecn,
        total_len,
        identification,
        flags_frag_offset,
        ttl,
        protocol
    )
    header += struct.pack('>I', src_ip)
    header += struct.pack('>I', dst_ip)
    
    return header

def create_tcp_header(src_port, dst_port, seq, ack, flags, payload_len):
    """Create TCP header"""
    data_offset_reserved = (5 << 4)  # 5 * 4 = 20 bytes
    window_size = 65535
    checksum = 0  # We'll skip checksum
    urgent_pointer = 0
    
    header = struct.pack('>HHIIBBHHH',
        src_port,
        dst_port,
        seq,
        ack,
        data_offset_reserved,
        flags,
        window_size,
        checksum,
        urgent_pointer
    )
    return header

def create_tls_client_hello(sni):
    """Create a minimal TLS Client Hello with SNI"""
    # TLS Record Header
    content_type = 0x16  # Handshake
    version = 0x0301  # TLS 1.0
    
    # Handshake layer
    handshake_type = 0x01  # Client Hello
    
    # Client Hello body
    client_version = 0x0303  # TLS 1.2
    random_bytes = bytes(32)  # Just zeros for simplicity
    session_id_length = 0
    cipher_suites = bytes([0x00, 0x04, 0x00, 0x2f, 0x00, 0x35])  # Length 4, two suites
    compression_methods = bytes([0x01, 0x00])  # Length 1, null compression
    
    # Extensions
    # SNI Extension (type 0x0000)
    sni_ext_type = 0x0000
    sni_bytes = sni.encode('utf-8')
    sni_ext_data = struct.pack('>H', len(sni_bytes) + 3)  # SNI list length
    sni_ext_data += bytes([0x00])  # SNI type (hostname)
    sni_ext_data += struct.pack('>H', len(sni_bytes))  # SNI length
    sni_ext_data += sni_bytes
    
    sni_extension = struct.pack('>HH', sni_ext_type, len(sni_ext_data)) + sni_ext_data
    
    extensions = struct.pack('>H', len(sni_extension)) + sni_extension
    
    # Build Client Hello body
    client_hello_body = struct.pack('>H', client_version)
    client_hello_body += random_bytes
    client_hello_body += bytes([session_id_length])
    client_hello_body += cipher_suites
    client_hello_body += compression_methods
    client_hello_body += extensions
    
    # Handshake header
    handshake_len = len(client_hello_body)
    handshake_header = bytes([handshake_type])
    handshake_header += struct.pack('>I', handshake_len)[1:]  # 3 bytes for length
    
    # TLS record
    tls_record_body = handshake_header + client_hello_body
    tls_record_len = len(tls_record_body)
    
    tls_record = bytes([content_type])
    tls_record += struct.pack('>H', version)
    tls_record += struct.pack('>H', tls_record_len)
    tls_record += tls_record_body
    
    return tls_record

def generate_test_pcap(output_filename):
    """Generate test PCAP file"""
    print(f"Generating test PCAP file: {output_filename}")
    
    with open(output_filename, 'wb') as f:
        # Write global header
        write_pcap_global_header(f)
        
        # MAC addresses (dummy)
        src_mac = bytes([0x00, 0x11, 0x22, 0x33, 0x44, 0x55])
        dst_mac = bytes([0xaa, 0xbb, 0xcc, 0xdd, 0xee, 0xff])
        
        # IP addresses
        src_ip = struct.unpack('>I', bytes([192, 168, 1, 100]))[0]
        
        # Sample sites
        sites = [
            ('www.youtube.com', struct.unpack('>I', bytes([142, 250, 185, 206]))[0], 'HTTPS'),
            ('www.facebook.com', struct.unpack('>I', bytes([102, 132, 227, 35]))[0], 'HTTPS'),
            ('www.google.com', struct.unpack('>I', bytes([142, 251, 41, 14]))[0], 'HTTPS'),
            ('github.com', struct.unpack('>I', bytes([140, 82, 113, 4]))[0], 'HTTPS'),
            ('8.8.8.8', struct.unpack('>I', bytes([8, 8, 8, 8]))[0], 'DNS'),
        ]
        
        ts = int(time.time())
        packet_count = 0
        
        # Generate packets for each site
        for sni, dst_ip, protocol in sites:
            print(f"  Generating traffic for {sni}...")
            
            if protocol == 'HTTPS':
                src_port = random.randint(49152, 65535)
                dst_port = 443
                
                # SYN packet
                tcp_header = create_tcp_header(src_port, dst_port, 1000, 0, 0x02, 0)  # SYN
                ipv4_header = create_ipv4_header(src_ip, dst_ip, 6, len(tcp_header))
                eth_header = create_ethernet_header(src_mac, dst_mac, 0x0800)
                packet = eth_header + ipv4_header + tcp_header
                write_pcap_packet(f, packet, ts, 0)
                packet_count += 1
                ts += 1
                
                # SYN-ACK packet
                tcp_header = create_tcp_header(dst_port, src_port, 2000, 1001, 0x12, 0)  # SYN-ACK
                ipv4_header = create_ipv4_header(dst_ip, src_ip, 6, len(tcp_header))
                eth_header = create_ethernet_header(dst_mac, src_mac, 0x0800)
                packet = eth_header + ipv4_header + tcp_header
                write_pcap_packet(f, packet, ts, 0)
                packet_count += 1
                ts += 1
                
                # ACK packet
                tcp_header = create_tcp_header(src_port, dst_port, 1001, 2001, 0x10, 0)  # ACK
                ipv4_header = create_ipv4_header(src_ip, dst_ip, 6, len(tcp_header))
                eth_header = create_ethernet_header(src_mac, dst_mac, 0x0800)
                packet = eth_header + ipv4_header + tcp_header
                write_pcap_packet(f, packet, ts, 0)
                packet_count += 1
                ts += 1
                
                # Client Hello with SNI
                payload = create_tls_client_hello(sni)
                tcp_header = create_tcp_header(src_port, dst_port, 1001, 2001, 0x18, len(payload))  # PSH-ACK
                ipv4_header = create_ipv4_header(src_ip, dst_ip, 6, len(tcp_header) + len(payload))
                eth_header = create_ethernet_header(src_mac, dst_mac, 0x0800)
                packet = eth_header + ipv4_header + tcp_header + payload
                write_pcap_packet(f, packet, ts, 0)
                packet_count += 1
                ts += 1
                
                # Data packets
                for _ in range(3):
                    payload = b'X' * 100
                    tcp_header = create_tcp_header(src_port, dst_port, 1001 + _ * 100, 2001, 0x18, len(payload))
                    ipv4_header = create_ipv4_header(src_ip, dst_ip, 6, len(tcp_header) + len(payload))
                    eth_header = create_ethernet_header(src_mac, dst_mac, 0x0800)
                    packet = eth_header + ipv4_header + tcp_header + payload
                    write_pcap_packet(f, packet, ts, 0)
                    packet_count += 1
                    ts += 1
                
            elif protocol == 'DNS':
                # DNS packet
                src_port = random.randint(49152, 65535)
                dst_port = 53
                payload = b'\x00\x01\x01\x00\x00\x01\x00\x00\x00\x00\x00\x00'  # Minimal DNS query
                
                # UDP header
                udp_len = 8 + len(payload)
                udp_header = struct.pack('>HHHH', src_port, dst_port, udp_len, 0)
                
                ipv4_header = create_ipv4_header(src_ip, dst_ip, 17, len(udp_header) + len(payload))
                eth_header = create_ethernet_header(src_mac, dst_mac, 0x0800)
                packet = eth_header + ipv4_header + udp_header + payload
                write_pcap_packet(f, packet, ts, 0)
                packet_count += 1
                ts += 1
    
    print(f"✓ Generated {packet_count} packets")
    print(f"✓ PCAP file saved to {output_filename}")

if __name__ == '__main__':
    generate_test_pcap('test_dpi.pcap')
