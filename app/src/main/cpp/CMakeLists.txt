cmake_minimum_required(VERSION 3.22.1)

project(pocketv8 LANGUAGES CXX)

set(CMAKE_CXX_STANDARD 17)
set(CMAKE_CXX_STANDARD_REQUIRED ON)

# Oboe (com.google.oboe:oboe) is delivered as a Prefab package by AGP, so we can
# find it as a normal CMake package and link the imported target.
find_package(oboe REQUIRED CONFIG)

add_library(pocketv8 SHARED
    oboe_synth.cpp
    wavetable.cpp)

target_include_directories(pocketv8 PRIVATE ${CMAKE_CURRENT_SOURCE_DIR})

find_library(log-lib log)

target_link_libraries(pocketv8
    PRIVATE
        oboe::oboe
        ${log-lib})

target_compile_options(pocketv8 PRIVATE -Wall -Wno-unused-parameter)
