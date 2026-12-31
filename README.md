# Media Info

Universal Android playback information inspector.

## Project status

Early development — version **0.1.0**. The first milestone is the playback detection core.

## Goals

- Detect media sessions exposed by Android.
- Identify the source application when the system exposes it.
- Display available title, artist, album, playback state and timeline metadata.
- Provide compact floating and detailed side-panel interfaces.
- Keep history and diagnostics on-device.
- Clearly distinguish confirmed, estimated and unavailable information.

## Important platform limitations

Android does not provide ordinary third-party apps with unrestricted access to another app's decoder pipeline or protected media stream. DRM services may hide technical details. Media codec capabilities describe the device, not necessarily the codec used by the current stream. Display HDR capabilities do not prove that the playing content is HDR.

Media Info will never fabricate resolution, frame rate, bitrate, codec, HDR format or audio format. Each value must carry an evidence status.

## Technology

- Kotlin
- Jetpack Compose
- AndroidX lifecycle
- MediaSessionManager / NotificationListenerService
- Room (planned)
- DataStore (planned)

## Build

Open this repository in the latest stable Android Studio and allow Gradle sync. The Android application module is `app`.

## Permissions and user control

Notification listener access and display-over-other-apps access are optional and must be explicitly enabled by the user in Android Settings. Media Info does not require root access.

## Implemented in the initial development milestone

- Android media-session observation through the system notification-listener permission.
- Live in-process session state shared with the main screen and overlay.
- Compact floating overlay and expanded technical side panel.
- User-triggered overlay permission flow.
- GitHub Actions debug APK build workflow.

The current overlay reports only media-session metadata. Stream resolution, codec, bitrate, FPS, HDR and audio encoding are not inferred from device capabilities.
