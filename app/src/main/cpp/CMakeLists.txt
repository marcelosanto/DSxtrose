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
target_link_libraries(dsxtrose PRIVATE dsperate_core log android jnigraphics)

# Alinhar segmentos ELF nas duas variantes Android com o NDK r26.
if(ANDROID)
    target_link_options(dsxtrose PRIVATE "-Wl,-z,max-page-size=16384" "-Wl,-z,common-page-size=16384")
endif()

# O AGP usa RelWithDebInfo também para a variante release.
option(DSXTROSE_THINLTO "Otimização entre módulos com Clang" ON)
set(DSXTROSE_OPT "3" CACHE STRING "Otimização do core para comparações A/B")
set(DSXTROSE_PROFILE "" CACHE FILEPATH "Perfil LLVM ARM64 opcional para uso de PGO")
if(ANDROID AND CMAKE_BUILD_TYPE MATCHES "^(Release|RelWithDebInfo)$")
    if(NOT DSXTROSE_OPT MATCHES "^[23]$")
        message(FATAL_ERROR "DSXTROSE_OPT precisa ser 2 ou 3")
    endif()
    foreach(target dsperate_core dsxtrose)
        target_compile_options(${target} PRIVATE "-O${DSXTROSE_OPT}")
        if(DSXTROSE_THINLTO)
            target_compile_options(${target} PRIVATE -flto=thin)
        endif()
        if(DSXTROSE_PROFILE)
            if(NOT EXISTS "${DSXTROSE_PROFILE}")
                message(FATAL_ERROR "Perfil PGO ausente")
            endif()
            target_compile_options(${target} PRIVATE "-fprofile-instr-use=${DSXTROSE_PROFILE}")
        endif()
    endforeach()
    if(DSXTROSE_THINLTO)
        target_link_options(dsxtrose PRIVATE -flto=thin "-Wl,--lto-O${DSXTROSE_OPT}" -Wl,--thinlto-jobs=2)
    endif()
endif()

option(DSXTROSE_TRAIN "Compilar treinador PGO separado do APK" OFF)
if(DSXTROSE_TRAIN)
    if(DSXTROSE_PROFILE OR DSXTROSE_THINLTO OR NOT ANDROID)
        message(FATAL_ERROR "Treino exige Android, sem perfil de entrada nem ThinLTO")
    endif()
    add_executable(dsxtrose_train ../../test/cpp/train_profile.cpp)
    target_compile_options(dsperate_core PRIVATE -fprofile-instr-generate -fprofile-update=atomic)
    target_link_options(dsxtrose_train PRIVATE -fprofile-instr-generate -Wl,-z,max-page-size=16384)
    target_link_libraries(dsxtrose_train PRIVATE dsperate_core log android)
    target_link_options(dsxtrose PRIVATE -fprofile-instr-generate)
endif()
