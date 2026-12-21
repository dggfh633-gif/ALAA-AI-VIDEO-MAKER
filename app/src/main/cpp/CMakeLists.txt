cmake_minimum_required(VERSION 3.22.1)
project(alaa_native_bridge LANGUAGES CXX)

add_library(stable_diffusion SHARED IMPORTED)
set_target_properties(stable_diffusion PROPERTIES
    IMPORTED_LOCATION "${CMAKE_CURRENT_SOURCE_DIR}/../jniLibs/arm64-v8a/libstable-diffusion.so"
)

add_library(alaa-native-bridge SHARED native-lib.cpp)
target_compile_features(alaa-native-bridge PRIVATE cxx_std_17)
target_include_directories(alaa-native-bridge PRIVATE "${CMAKE_CURRENT_SOURCE_DIR}/include")
find_library(log-lib log)
target_link_libraries(alaa-native-bridge PRIVATE stable_diffusion ${log-lib})
