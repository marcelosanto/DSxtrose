// DSxtrose — ponte JNI para o core DSperate (GPLv3).
// Um objeto nativo por sessão; toda chamada é serializada por mutex,
// então a thread de emulação e a UI nunca tocam o NDS ao mesmo tempo.
#include <jni.h>
#include <android/log.h>
#include <android/bitmap.h>
#include "display_pixels.h"
#include "core/cpu/idle_loop.h"

#include <chrono>
#include <cstring>
#include <memory>
#include <mutex>
#include <string>
#include <vector>

#include "core/nds.h"
#include "core/input/input_log.h"
#include "core/state/state.h"
#include "core/cpu/jit/jit.h"
#include "core/cheat/ar_engine.h"

#define LOG_TAG "DSxtroseBridge"
#define LOGI(...) __android_log_print(ANDROID_LOG_INFO, LOG_TAG, __VA_ARGS__)
#define LOGE(...) __android_log_print(ANDROID_LOG_ERROR, LOG_TAG, __VA_ARGS__)

namespace {

struct Session {
  std::mutex mutex;
  std::unique_ptr<ds::NDS> nds;
  bool jit_attached = false;
  bool profile = false;
  jlong core_ns = 0;
  std::string last_error;
  // Reutilizado sob o mutex da sessão até concluir a cópia para a JVM.
  std::vector<ds::s16> audio_buffer;
  // Input pendente, aplicado a cada frame.
  uint16_t buttons = 0;
  bool touch_down = false;
  int touch_x = 0;
  int touch_y = 0;
  int frame_skip_counter = 0;
};

Session* from_handle(jlong handle) {
  return reinterpret_cast<Session*>(static_cast<uintptr_t>(handle));
}

void destroy_nds(Session* s) {
  if (s->nds && s->jit_attached) {
    ds::jit::detach(*s->nds);
    s->jit_attached = false;
  }
  s->nds.reset();
}

}  // namespace

extern "C" {

JNIEXPORT jlong JNICALL
Java_com_capixabaapps_dsxtrose_core_NativeDsperate_nativeCreate(JNIEnv*, jobject) {
  return static_cast<jlong>(reinterpret_cast<uintptr_t>(new Session()));
}

JNIEXPORT void JNICALL
Java_com_capixabaapps_dsxtrose_core_NativeDsperate_nativeDestroy(JNIEnv*, jobject,
                                                                  jlong handle) {
  Session* s = from_handle(handle);
  if (!s) return;
  {
    std::lock_guard<std::mutex> lock(s->mutex);
    destroy_nds(s);
  }
  delete s;
}

JNIEXPORT jlong JNICALL
Java_com_capixabaapps_dsxtrose_core_NativeDsperate_nativeReadCoreTime(JNIEnv*, jobject, jlong handle) {
  Session* s = from_handle(handle);
  if (!s) return 0;
  std::lock_guard<std::mutex> lock(s->mutex);
  s->profile = true;
  const jlong elapsed = s->core_ns;
  s->core_ns = 0;
  return elapsed;
}

JNIEXPORT jboolean JNICALL
Java_com_capixabaapps_dsxtrose_core_NativeDsperate_nativeJitActive(JNIEnv*, jobject, jlong handle) {
  Session* s = from_handle(handle);
  if (!s) return JNI_FALSE;
  std::lock_guard<std::mutex> lock(s->mutex);
  return s->nds && s->jit_attached ? JNI_TRUE : JNI_FALSE;
}

// Carrega a ROM (bytes .nds já extraídos do zip, se era o caso) com
// FreeBIOS + direct boot. Retorna null em sucesso ou a mensagem de erro.
JNIEXPORT jstring JNICALL
Java_com_capixabaapps_dsxtrose_core_NativeDsperate_nativeLoadRom(
    JNIEnv* env, jobject, jlong handle, jbyteArray rom_bytes, jboolean jit) {
  Session* s = from_handle(handle);
  if (!s || !rom_bytes) return env->NewStringUTF("sessão inválida");
  std::lock_guard<std::mutex> lock(s->mutex);
  destroy_nds(s);
  s->last_error.clear();

  const jsize len = env->GetArrayLength(rom_bytes);
  std::vector<ds::u8> image(static_cast<size_t>(len));
  env->GetByteArrayRegion(rom_bytes, 0, len,
                          reinterpret_cast<jbyte*>(image.data()));

  s->nds = std::make_unique<ds::NDS>();
  std::string err;
  // BIOS/firmware vazios = FreeBIOS embutida + firmware gerado (sem dumps).
  if (!s->nds->load_bios("", "", "", {}, &err)) {
    s->last_error = err.empty() ? "falha ao inicializar o core" : err;
    LOGE("load_bios: %s", s->last_error.c_str());
    destroy_nds(s);
    return env->NewStringUTF(s->last_error.c_str());
  }
  s->nds->reset();
  s->nds->io.start_rtc_clock();
  if (jit) {
    s->jit_attached = ds::jit::attach(*s->nds, true, true);
    LOGI("JIT AArch64 %s", s->jit_attached ? "ligado" : "indisponível (interpretador)");
  }
  if (!s->nds->load_rom_image(std::move(image))) {
    s->last_error = s->nds->rom_error.empty() ? "ROM recusada pelo core"
                                              : s->nds->rom_error;
    LOGE("load_rom_image: %s", s->last_error.c_str());
    destroy_nds(s);
    return env->NewStringUTF(s->last_error.c_str());
  }
  s->nds->setup_direct_boot();
  s->frame_skip_counter = 0;
  LOGI("ROM carregada, direct boot pronto");
  return nullptr;
}

JNIEXPORT jboolean JNICALL
Java_com_capixabaapps_dsxtrose_core_NativeDsperate_nativeLoadBattery(
    JNIEnv* env, jobject, jlong handle, jbyteArray save_bytes) {
  Session* s = from_handle(handle);
  if (!s || !save_bytes) return JNI_FALSE;
  std::lock_guard<std::mutex> lock(s->mutex);
  if (!s->nds || !s->nds->cart) return JNI_FALSE;
  const jsize len = env->GetArrayLength(save_bytes);
  std::vector<ds::u8> data(static_cast<size_t>(len));
  env->GetByteArrayRegion(save_bytes, 0, len,
                          reinterpret_cast<jbyte*>(data.data()));
  auto result = s->nds->cart->load_save(data.data(), data.size());
  if (!result.fitted) {
    LOGE("battery save não coube no chip (%zu bytes)", data.size());
  }
  return result.fitted ? JNI_TRUE : JNI_FALSE;
}

JNIEXPORT void JNICALL
Java_com_capixabaapps_dsxtrose_core_NativeDsperate_nativeSetInput(
    JNIEnv*, jobject, jlong handle, jint buttons, jboolean touch_down,
    jint touch_x, jint touch_y) {
  Session* s = from_handle(handle);
  if (!s) return;
  std::lock_guard<std::mutex> lock(s->mutex);
  s->buttons = static_cast<uint16_t>(buttons & 0xFFF);
  s->touch_down = touch_down == JNI_TRUE;
  s->touch_x = touch_x;
  s->touch_y = touch_y;
}

JNIEXPORT jboolean JNICALL
Java_com_capixabaapps_dsxtrose_core_NativeDsperate_nativeRunFrame(
    JNIEnv*, jobject, jlong handle, jint frame_skip) {
  Session* s = from_handle(handle);
  if (!s) return JNI_FALSE;
  std::lock_guard<std::mutex> lock(s->mutex);
  if (!s->nds) return JNI_FALSE;
  ds::input::Frame frame;
  frame.buttons = s->buttons;
  frame.down = s->touch_down;
  frame.x = static_cast<ds::u8>(s->touch_x < 0 ? 0 : (s->touch_x > 255 ? 255 : s->touch_x));
  frame.y = static_cast<ds::u8>(s->touch_y < 0 ? 0 : (s->touch_y > 191 ? 191 : s->touch_y));
  ds::input::apply(*s->nds, frame);
  auto& gpu = s->nds->gpu;
  // A decisão efetiva deste quadro já foi tomada. Captura e FIFO podem vetar o salto.
  const bool drawn = !gpu.will_skip_frame();
  const int period = gpu.display_phase_period();
  bool skip = false;
  if (frame_skip > 0 && frame_skip <= 3 && period > 0) {
    // Salte blocos completos para não congelar uma tela em jogos que alternam LCDs.
    const int cycle = (frame_skip + 1) * period;
    skip = s->frame_skip_counter % cycle < frame_skip * period;
    s->frame_skip_counter = (s->frame_skip_counter + 1) % cycle;
  } else {
    s->frame_skip_counter = 0;
    skip = frame_skip < 0 && period == 1;
  }
  gpu.set_frame_skip(skip);
  using Clock = std::chrono::steady_clock;
  const auto start = s->profile ? Clock::now() : Clock::time_point{};
  s->nds->run_frame();
  if (s->profile) {
    s->core_ns += std::chrono::duration_cast<std::chrono::nanoseconds>(Clock::now() - start).count();
  }
  return drawn ? JNI_TRUE : JNI_FALSE;
}

JNIEXPORT jboolean JNICALL
Java_com_capixabaapps_dsxtrose_core_NativeDsperate_nativeDrawScreens(
    JNIEnv* env, jobject, jlong handle, jobject top, jobject bottom) {
  Session* s = from_handle(handle);
  if (!s || (!top && !bottom)) return JNI_FALSE;
  std::lock_guard<std::mutex> lock(s->mutex);
  if (!s->nds) return JNI_FALSE;
  const jobject targets[] = {top, bottom};
  for (int i = 0; i < 2; ++i) {
    if (!targets[i]) continue;
    AndroidBitmapInfo info{};
    if (AndroidBitmap_getInfo(env, targets[i], &info) != ANDROID_BITMAP_RESULT_SUCCESS ||
        info.format != ANDROID_BITMAP_FORMAT_RGBA_8888 || info.width != 256 ||
        info.height != 192 || info.stride < 1024 || info.stride % 4) return JNI_FALSE;
    void* dst = nullptr;
    const auto* source = s->nds->gpu.framebuffer(i);
    if (!source || AndroidBitmap_lockPixels(env, targets[i], &dst) != ANDROID_BITMAP_RESULT_SUCCESS)
      return JNI_FALSE;
    copy_display_rgba(source, static_cast<uint8_t*>(dst), info.stride);
    if (AndroidBitmap_unlockPixels(env, targets[i]) != ANDROID_BITMAP_RESULT_SUCCESS)
      return JNI_FALSE;
  }
  return JNI_TRUE;
}

// Leitura somente nas janelas de diagnóstico. Contadores do core são cumulativos.
JNIEXPORT void JNICALL
Java_com_capixabaapps_dsxtrose_core_NativeDsperate_nativeCounters(
    JNIEnv* env, jobject, jlong handle, jlongArray counters) {
  Session* s = from_handle(handle);
  if (!s || !counters || env->GetArrayLength(counters) < 6) return;
  std::lock_guard<std::mutex> lock(s->mutex);
  const auto& idle = ds::cpu::idle_loop_stats();
  jlong values[6] = {static_cast<jlong>(idle.queries), static_cast<jlong>(idle.hits)};
  if (s->jit_attached) {
    const auto& jit = ds::jit::stats();
    values[2] = jit.blocks_translated;
    values[3] = jit.instrs_fallback;
    values[4] = jit.blocks_invalidated;
    values[5] = jit.wait_loop_runs;
  }
  env->SetLongArrayRegion(counters, 0, 6, values);
}

// Áudio pull: copia frames s16 estéreo intercalados; retorna quantos frames.
JNIEXPORT jint JNICALL
Java_com_capixabaapps_dsxtrose_core_NativeDsperate_nativeTakeAudio(
    JNIEnv* env, jobject, jlong handle, jshortArray out) {
  Session* s = from_handle(handle);
  if (!s || !out) return 0;
  const jsize len = env->GetArrayLength(out);
  std::lock_guard<std::mutex> lock(s->mutex);
  if (!s->nds) return 0;
  // Array vazio solicita descarte durante o turbo ou sem saída de áudio.
  if (len == 0) {
    s->nds->spu.drain();
    return 0;
  }
  const size_t capacity = static_cast<size_t>(len) / 2;
  if (capacity == 0) return 0;
  auto& buf = s->audio_buffer;
  if (buf.size() < capacity * 2) buf.resize(capacity * 2);
  const size_t frames = s->nds->spu.take(buf.data(), capacity);
  if (frames > 0) {
    env->SetShortArrayRegion(out, 0, static_cast<jsize>(frames * 2), buf.data());
  }
  return static_cast<jint>(frames);
}

JNIEXPORT jdouble JNICALL
Java_com_capixabaapps_dsxtrose_core_NativeDsperate_nativeAudioRate(
    JNIEnv*, jobject, jlong handle) {
  Session* s = from_handle(handle);
  if (!s) return 32728.5;
  std::lock_guard<std::mutex> lock(s->mutex);
  if (!s->nds) return 32728.5;
  return s->nds->spu.output_rate_hz();
}

JNIEXPORT jbyteArray JNICALL
Java_com_capixabaapps_dsxtrose_core_NativeDsperate_nativeSaveState(
    JNIEnv* env, jobject, jlong handle) {
  Session* s = from_handle(handle);
  if (!s) return nullptr;
  std::lock_guard<std::mutex> lock(s->mutex);
  if (!s->nds) return nullptr;
  ds::state::Writer writer;
  std::string err;
  if (!s->nds->save_state(writer, err)) {
    s->last_error = err;
    LOGE("save_state: %s", err.c_str());
    return nullptr;
  }
  const auto& data = writer.data();
  jbyteArray out = env->NewByteArray(static_cast<jsize>(data.size()));
  if (out) {
    env->SetByteArrayRegion(out, 0, static_cast<jsize>(data.size()),
                            reinterpret_cast<const jbyte*>(data.data()));
  }
  return out;
}

JNIEXPORT jboolean JNICALL
Java_com_capixabaapps_dsxtrose_core_NativeDsperate_nativeLoadState(
    JNIEnv* env, jobject, jlong handle, jbyteArray state_bytes) {
  Session* s = from_handle(handle);
  if (!s || !state_bytes) return JNI_FALSE;
  const jsize len = env->GetArrayLength(state_bytes);
  std::vector<ds::u8> data(static_cast<size_t>(len));
  env->GetByteArrayRegion(state_bytes, 0, len,
                          reinterpret_cast<jbyte*>(data.data()));
  std::lock_guard<std::mutex> lock(s->mutex);
  if (!s->nds) return JNI_FALSE;
  ds::state::Reader reader(data.data(), data.size());
  std::string err;
  const bool ok = s->nds->load_state(reader, err);
  if (!ok) {
    s->last_error = err;
    LOGE("load_state: %s", err.c_str());
  }
  return ok ? JNI_TRUE : JNI_FALSE;
}

JNIEXPORT jbyteArray JNICALL
Java_com_capixabaapps_dsxtrose_core_NativeDsperate_nativeBattery(
    JNIEnv* env, jobject, jlong handle) {
  Session* s = from_handle(handle);
  if (!s) return nullptr;
  std::lock_guard<std::mutex> lock(s->mutex);
  if (!s->nds || !s->nds->cart) return nullptr;
  const auto& sram = s->nds->cart->sram();
  if (sram.empty()) return nullptr;
  jbyteArray out = env->NewByteArray(static_cast<jsize>(sram.size()));
  if (out) {
    env->SetByteArrayRegion(out, 0, static_cast<jsize>(sram.size()),
                            reinterpret_cast<const jbyte*>(sram.data()));
  }
  return out;
}

JNIEXPORT jlong JNICALL
Java_com_capixabaapps_dsxtrose_core_NativeDsperate_nativeBatteryWrites(
    JNIEnv*, jobject, jlong handle) {
  Session* s = from_handle(handle);
  if (!s) return 0;
  std::lock_guard<std::mutex> lock(s->mutex);
  if (!s->nds || !s->nds->cart) return 0;
  return static_cast<jlong>(s->nds->cart->sram_writes());
}

JNIEXPORT void JNICALL
Java_com_capixabaapps_dsxtrose_core_NativeDsperate_nativeSetCheats(
    JNIEnv* env, jobject, jlong handle, jobjectArray names,
    jobjectArray words_list, jbooleanArray enabled_list) {
  Session* s = from_handle(handle);
  if (!s || !names || !words_list || !enabled_list) return;
  const jsize count = env->GetArrayLength(names);
  std::vector<ds::cheat::Code> codes;
  codes.reserve(static_cast<size_t>(count));
  jboolean* enabled = env->GetBooleanArrayElements(enabled_list, nullptr);
  for (jsize i = 0; i < count; ++i) {
    ds::cheat::Code code;
    auto name_obj = static_cast<jstring>(env->GetObjectArrayElement(names, i));
    if (name_obj) {
      const char* chars = env->GetStringUTFChars(name_obj, nullptr);
      if (chars) {
        code.name = chars;
        env->ReleaseStringUTFChars(name_obj, chars);
      }
      env->DeleteLocalRef(name_obj);
    }
    auto words_obj = static_cast<jintArray>(env->GetObjectArrayElement(words_list, i));
    if (words_obj) {
      const jsize wlen = env->GetArrayLength(words_obj);
      std::vector<jint> words(static_cast<size_t>(wlen));
      env->GetIntArrayRegion(words_obj, 0, wlen, words.data());
      code.words.reserve(words.size());
      for (jint w : words) code.words.push_back(static_cast<ds::u32>(w));
      env->DeleteLocalRef(words_obj);
    }
    code.enabled = enabled && enabled[i] == JNI_TRUE;
    codes.push_back(std::move(code));
  }
  if (enabled) env->ReleaseBooleanArrayElements(enabled_list, enabled, JNI_ABORT);
  std::lock_guard<std::mutex> lock(s->mutex);
  if (!s->nds) return;
  s->nds->cheats.codes = std::move(codes);
  s->nds->cheats.forget_writes();
}

JNIEXPORT jstring JNICALL
Java_com_capixabaapps_dsxtrose_core_NativeDsperate_nativeLastError(
    JNIEnv* env, jobject, jlong handle) {
  Session* s = from_handle(handle);
  if (!s) return env->NewStringUTF("sessão inválida");
  std::lock_guard<std::mutex> lock(s->mutex);
  return env->NewStringUTF(s->last_error.c_str());
}

}  // extern "C"
