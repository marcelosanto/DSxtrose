#include "../../main/cpp/display_pixels.h"
#include <array>
#include <cassert>

int main() {
  std::array<uint32_t, 256 * 192> src{};
  std::array<uint32_t, 260 * 192> dst{};
  dst.fill(0xdeadbeef);
  for (size_t i = 0; i < src.size(); ++i)
    src[i] = 0xff000000 | ((i * 12347) & 0xffffff);
  src[0] = 0xffff0000;
  src.back() = 0xff0000ff;
  auto* rgba = reinterpret_cast<uint8_t*>(dst.data());
  copy_display_rgba(src.data(), rgba, 260 * 4);
  for (size_t y = 0; y < 192; ++y) {
    for (size_t x = 0; x < 256; ++x) {
      const auto p = src[y * 256 + x];
      const auto* out = rgba + 4 * (260 * y + x);
      assert(out[0] == ((p >> 16) & 255) && out[1] == ((p >> 8) & 255));
      assert(out[2] == (p & 255) && out[3] == 255);
    }
    for (size_t x = 256; x < 260; ++x) assert(dst[260 * y + x] == 0xdeadbeef);
  }
}
