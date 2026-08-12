cmake_minimum_required(VERSION 3.18)
project(ZeroCap CXX)

set(CMAKE_CXX_STANDARD 20)
set(CMAKE_CXX_STANDARD_REQUIRED ON)

find_package(Drogon REQUIRED)

include_directories(
    ${CMAKE_CURRENT_SOURCE_DIR}
)

# Collect all C++ source files
file(GLOB_RECURSE SRC_FILES 
    "*.cpp"
    "models/*.cpp"
    "repositories/*.cpp"
    "controllers/*.cpp"
)

# Fallback: if no .cpp files are found in subfolders, ensure main.cpp is included
if(NOT SRC_FILES)
    set(SRC_FILES main.cpp)
endif()

add_executable(ZeroCap ${SRC_FILES})
target_link_libraries(ZeroCap PRIVATE Drogon::Drogon sqlite3 pthread ssl crypto)