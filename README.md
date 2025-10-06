# Flam R&D Starter — Minimal

This starter contains a minimal Android + JNI (C++) + OpenCV + OpenGL ES skeleton and a tiny web viewer.

## What is included
- Android Kotlin files: MainActivity, CameraHelper, ImageUtils, GLPreviewView, NativeBridge
- JNI C++: native-lib.cpp (NV21 -> RGBA, Canny)
- CMakeLists.txt for native build
- Web viewer: web/index.html and web/index.ts
- This README

## How to use
1. Import the `app` module into Android Studio.
2. Configure NDK and OpenCV for Android (add OpenCV Android SDK and configure CMake).
3. Build & run on a device (camera access required).
4. Push project to GitHub with proper commit history.

## Notes
- GL rendering code here is a minimal placeholder; for a production demo you'll want to implement shader-based textured quad rendering.
- ImageUtils.imageToNV21 is simplified; validate against your device's camera format.
