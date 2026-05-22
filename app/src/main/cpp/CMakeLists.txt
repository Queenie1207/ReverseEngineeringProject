cmake_minimum_required(VERSION 3.4.1)

add_library(
        native-lib
        SHARED
        native-lib.cpp)

find_library(
        log-lib
        log)

target_link_libraries(
        native-lib
        ${log-lib})

# Removed: Find and link crypto library (now calculated in Java)
# find_library(
#         crypto-lib
#         crypto)
# target_link_libraries(
#         native-lib
#         ${crypto-lib})

# Removed: Possible ssl library link
# find_library(
#         ssl-lib
#         ssl)
# target_link_libraries(
#         native-lib
#         ${ssl-lib}) 