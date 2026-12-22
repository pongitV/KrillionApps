cmake_minimum_required(VERSION 3.22.1)
project("krillion_audio_native")

add_library(
    krillion_audio_native
    SHARED
    krillion_audio_native.cpp
)

find_library(log-lib log)

target_link_libraries(
    krillion_audio_native
    ${log-lib}
)
