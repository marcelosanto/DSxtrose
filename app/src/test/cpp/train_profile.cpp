// Treino opcional fora do APK. Use somente ROMs próprias em um diretório temporário.
#include "core/nds.h"
#include "core/cpu/jit/jit.h"
#include "core/input/input_log.h"
#include <cstdio>
#include <cstdlib>
#include <fstream>
#include <memory>
#include <iterator>
#include <vector>

int main(int argc, char** argv) {
  if (argc != 3) return 2;
  int frames = std::atoi(argv[2]);
  std::ifstream input(argv[1], std::ios::binary);
  if (!input || frames < 1) return 2;
  std::vector<ds::u8> data((std::istreambuf_iterator<char>(input)), {});
  auto nds = std::make_unique<ds::NDS>();
  std::string error;
  if (!nds->load_bios("", "", "", {}, &error)) return 3;
  nds->reset();
  bool active = ds::jit::attach(*nds, true, true);
  if (!active) return 4;
  if (!nds->load_rom_image(std::move(data))) {
    ds::jit::detach(*nds);
    return 5;
  }
  nds->setup_direct_boot();
  ds::s16 sound[8192];
  for (int i = 0; i < frames; ++i) {
    ds::input::Frame frame{};
    const int tick = i % 240;
    // Start, A e direcional em sequência reproduzível.
    frame.buttons = tick < 6 ? 8 : tick >= 60 && tick < 68 ? 1 : tick >= 120 && tick < 165 ? 16 : 0;
    ds::input::apply(*nds, frame);
    nds->run_frame();
    nds->spu.take(sound, 4096);
  }
  std::printf("ARM64 JIT frames=%d\n", frames);
  ds::jit::detach(*nds);
}
