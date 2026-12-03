# LibretroDroid 0.13.2 ships an empty consumer rules file. Its native bridge
# looks up Java classes, constructors, fields and callbacks by their names.
# Preserve this small JNI-facing library, including Variable, Controller,
# RumbleEvent and VirtualFile, while shrinking unused UI/dependency code.
-keep class com.swordfish.libretrodroid.** { *; }
