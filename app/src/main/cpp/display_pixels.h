#pragma once
#include <cstddef>
#include <cstdint>

// DSperate produz 0xAARRGGBB. Android RGBA_8888 em ARM64 espera R,G,B,A na memória.
inline void copy_display_rgba(const uint32_t* source, uint8_t* destination, size_t stride) {
  for (size_t y = 0; y < 192; ++y) {
    auto* row = reinterpret_cast<uint32_t*>(destination + y * stride);
    for (size_t x = 0; x < 256; ++x) {
      const uint32_t p = source[y * 256 + x];
      row[x] = (p & 0xff00ff00u) | ((p & 255u) << 16) | ((p >> 16) & 255u);
    }
  }
}
