# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Project Overview

MediaLearn is an Android educational application demonstrating various Android media APIs. Each activity showcases a different media capability:

- **MediaActivity** - Audio recording/playback using MediaRecorder and MediaPlayer with MediaStore API for Android 10+ compatibility
- **AudioRecordActivity** - Low-level audio recording using AudioRecord, manually writing WAV file headers
- **VideoActivity** - Video playback using VideoView with custom controls and fullscreen support
- **PcmActivity** - PCM audio processing
- **h265Activity** - H.265 video codec demonstration
- **CameraXActivity** - Camera operations using CameraX library

## Build Commands

```bash
# Build debug APK
.\gradlew.bat assembleDebug

# Install debug APK to connected device
.\gradlew.bat installDebug

# Run unit tests
.\gradlew.bat test

# Run instrumentation tests
.\gradlew.bat connectedAndroidTest

# Clean build
.\gradlew.bat clean
```

## Architecture Notes

### Build Configuration
- **Gradle**: Uses Kotlin DSL (`build.gradle.kts`)
- **Maven Mirrors**: Configured with Aliyun mirrors for Chinese users in `settings.gradle.kts`
- **ViewBinding**: Enabled for type-safe view access
- **Target SDK**: 34 (Android 14), min SDK 24 (Android 7.0)
- **Java Version**: 21 source/target compatibility

### Audio Recording Patterns
The app demonstrates two approaches to audio recording:

1. **High-level (MediaActivity)**: Uses `MediaRecorder`/`MediaPlayer` with MediaStore API for scoped storage compatibility on Android 10+
2. **Low-level (AudioRecordActivity)**: Uses `AudioRecord` directly, manually constructs WAV file headers with proper byte-level manipulation

### Storage Strategy
- Android 10+ uses MediaStore API with `IS_PENDING` flag for file creation
- Android 9 and below uses direct file path in `Environment.DIRECTORY_MUSIC`
- Recordings saved to `Music/AudioRecordDemo/` or via MediaStore

### Camera Integration
Uses CameraX library version 1.1.0-beta01 with core, camera2, lifecycle, video, view, and extensions modules.

## Permissions
The app requests `RECORD_AUDIO` and `WRITE_EXTERNAL_STORAGE` permissions at runtime. When adding new media features, ensure proper permission handling is added.
