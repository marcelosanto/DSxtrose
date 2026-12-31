# DSxtrose — ponte JNI + core DSperate (vendorizado em dsperate/).
# O DSperate entra vendorizado (código-fonte dentro do repo, GPLv3) para o
# projeto compilar no Android Studio sem submodule nem clone irmão.
# Base: github.com/beebono/DSperate, tag v4.6.0,
# commit 6e87946d10732cd6d56b6399bdf4d53029086b42.
# Patches Android aplicados na cópia vendorizada estão marcados com
# "Patch DSxtrose" nos arquivos alterados (page_table.h, aes.c,
# render3d.cpp, kernels_neon.cpp).
cmake_minimum_required(VERSION 3.22)
project(dsxtrose_native CXX)

set(DSPERATE_JIT ON CACHE BOOL "" FORCE)
set(DSPERATE_NEON ON CACHE BOOL "" FORCE)
set(DSPERATE_SDL OFF CACHE BOOL "" FORCE)
set(DSPERATE_WAYLAND OFF CACHE BOOL "" FORCE)
set(DSPERATE_CHEEVOS OFF CACHE BOOL "" FORCE)
set(DSPERATE_NET OFF CACHE BOOL "" FORCE)
set(DSPERATE_HEADLESS OFF CACHE BOOL "" FORCE)
set(DSPERATE_TESTS OFF CACHE BOOL "" FORCE)
set(DSPERATE_VULKAN OFF CACHE BOOL "" FORCE)
set(CMAKE_INTERPROCEDURAL_OPTIMIZATION OFF CACHE BOOL "" FORCE)

add_subdirectory(dsperate)

add_library(dsxtrose SHARED dsxtrose_bridge.cpp)
target_compile_features(dsxtrose PRIVATE cxx_std_17)
target_link_libraries(dsxtrose PRIVATE dsperate_core log android)

# Alinhar segmentos ELF nas duas variantes Android com o NDK r26.
if(ANDROID)
    target_link_options(dsxtrose PRIVATE "-Wl,-z,max-page-size=16384" "-Wl,-z,common-page-size=16384")
endif()
