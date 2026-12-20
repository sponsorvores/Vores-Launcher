# NDK_TOOLCHAIN_VERSION := 4.9
APP_PLATFORM := android-21
APP_STL := c++_shared
# Phones only: x86 builds are for emulators and double the build time and APK size.
APP_ABI := armeabi-v7a arm64-v8a
# Always compile native code optimised, even in debug builds (debug default is -O0).
APP_OPTIM := release
