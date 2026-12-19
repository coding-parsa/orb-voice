cmake_minimum_required(VERSION 3.22.1)
project(orb_native C)

set(TINYASR_PREBUILT "${CMAKE_CURRENT_SOURCE_DIR}/prebuilt/${ANDROID_ABI}/libtinyasr.a")
if(NOT EXISTS "${TINYASR_PREBUILT}")
    message(FATAL_ERROR "Missing ${TINYASR_PREBUILT}. Run scripts/build-native.sh first (it fetches pinned TinyASR and compiles the static library).")
endif()

add_library(orb_tinyasr_jni SHARED tinyasr_jni.c)
target_include_directories(orb_tinyasr_jni PRIVATE "${CMAKE_CURRENT_SOURCE_DIR}")
target_compile_options(orb_tinyasr_jni PRIVATE -O2 -Wall -Wextra)
target_link_libraries(orb_tinyasr_jni
    "${TINYASR_PREBUILT}"
    log
    m
    dl
)
