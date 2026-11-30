cmake_minimum_required(VERSION 3.22.1)
project(hy_mt_jni)

set(CMAKE_CXX_STANDARD 17)
set(CMAKE_CXX_STANDARD_REQUIRED ON)

set(LLAMA_BUILD_TESTS OFF CACHE BOOL "" FORCE)
set(LLAMA_BUILD_EXAMPLES OFF CACHE BOOL "" FORCE)
set(LLAMA_BUILD_TOOLS OFF CACHE BOOL "" FORCE)
set(LLAMA_BUILD_SERVER OFF CACHE BOOL "" FORCE)
set(LLAMA_CURL OFF CACHE BOOL "" FORCE)
set(GGML_OPENMP OFF CACHE BOOL "" FORCE)
set(BUILD_SHARED_LIBS OFF CACHE BOOL "" FORCE)

add_subdirectory(llama.cpp llama.cpp_build)

add_library(
    hy_mt_jni
    SHARED
    hy_mt_jni.cpp
)

target_link_libraries(
    hy_mt_jni
    PRIVATE
    llama
    ggml
    log
)

# Android 15+ 16 KB page size compliance
target_link_options(
    hy_mt_jni
    PRIVATE
    "-Wl,-z,max-page-size=16384"
)
