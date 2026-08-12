cmake_minimum_required(VERSION 3.18)
project(ZeroCap CXX)

set(CMAKE_CXX_STANDARD 20)
set(CMAKE_CXX_STANDARD_REQUIRED ON)

# Drogon automatically manages SQLite3 linkage internally
find_package(Drogon REQUIRED)

include_directories(
    ${CMAKE_CURRENT_SOURCE_DIR}
)

file(GLOB_RECURSE SRC_FILES 
    "main.cpp"
    "models/*.cpp"
    "repositories/*.cpp"
    "controllers/*.cpp"
)

add_executable(ZeroCap ${SRC_FILES})
target_link_libraries(ZeroCap PRIVATE Drogon::Drogon sqlite3)