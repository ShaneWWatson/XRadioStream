# XRadioStream

XRadioStream is a lightweight Android app for listening to a live audio stream from your own radio
server (for example Icecast or SHOUTcast). You point it at a host, port and mount point, tap Play,
and it keeps streaming in the background with lock screen and notification controls.

The app targets Android 17 (API 37) and is written in Kotlin with Jetpack Compose and Jetpack Media3.

> [!WARNING]
> **The repository is incomplete.** `AndroidManifest.xml` and `MainViewModel.kt` refer to
> `MainActivity` and `PlaybackService`, but those source files (and the Compose screens and
> DataStore code) have not been committed yet. Until they are pushed, a fresh clone will not build.
> See [Project status](#project-status).

## Contents

- [Features](#features)
- [Tech stack](#tech-stack)
- [Requirements](#requirements)
- [Getting started](#getting-started)
- [Usage](#usage)
- [Configuration](#configuration)
- [Permissions](#permissions)
- [Project structure](#project-structure)
- [Architecture](#architecture)
- [Testing](#testing)
- [Troubleshooting](#troubleshooting)
- [Project status](#project-status)
- [Contributing](#contributing)
- [License](#license)

## Features

- **Live streaming** with Jetpack Media3 ExoPlayer.
- **Background playback** through a `MediaSessionService` running as a media-playback foreground
  service, so audio keeps going with the screen off.
- **System media controls** on the lock screen and in the notification shade.
- **Configurable server**: host, port, mount point and protocol (HTTP or HTTPS).
- **Now-playing metadata**: artist and title from the stream's ICY metadata.
- **Persistent settings** stored with Jetpack DataStore (Preferences).
- **Local network support** for servers on `localhost` or your LAN, using the Android 17
  loopback and local-network permissions.
- **Material 3 UI** built with Jetpack Compose and Navigation 3.

## Tech stack

Versions come from [`gradle/libs.versions.toml`](gradle/libs.versions.toml), which is the single
source of truth.

| Area | Library | Version |
| --- | --- | --- |
| Language | Kotlin | 2.4.0 |
| Build | Android Gradle Plugin | 9.3.0-rc01 |
| Build | Gradle wrapper | 9.6.0 |
| UI | Jetpack Compose BOM (Material 3) | 2026.06.00 |
| Navigation | Navigation 3 | 1.1.3 |
| Media | Media3 (ExoPlayer, Session) | 1.10.1 |
| Storage | DataStore Preferences | 1.2.1 |
| Security | AndroidX Security Crypto | 1.1.0 |
| Lifecycle | AndroidX Lifecycle | 2.11.0 |

| SDK setting | Value |
| --- | --- |
| `minSdk` | 24 (Android 7.0) |
| `targetSdk` / `compileSdk` | 37 (Android 17) |
| Java / JVM toolchain | 17 |

## Requirements

- **Android Studio** with support for AGP 9.3 (a current Canary or Beta build may be needed
  while AGP 9.3 is a release candidate).
- **Android SDK Platform 37** installed through the SDK Manager.
- **JDK 17**. Gradle can download one automatically through the Foojay toolchain resolver
  configured in `settings.gradle.kts`.
- An Android 7.0+ device or emulator. Android 17 is needed to exercise the local-network
  permission flow.
- A reachable audio stream (Icecast, SHOUTcast, or any HTTP/HTTPS audio URL).

## Getting started

1. **Clone the repository.**

   ```bash
   git clone https://github.com/ShaneWWatson/XRadioStream.git
   cd XRadioStream
   ```

2. **Point Gradle at your Android SDK.** Android Studio creates `local.properties` for you. From
   the command line, create it yourself (it is git-ignored and must stay out of version control):

   ```properties
   sdk.dir=/path/to/Android/Sdk
   ```

3. **Open the project** in Android Studio and let Gradle sync finish.

4. **Run it.** Pick the `app` run configuration and a device, then press Run. From the command
   line:

   ```bash
   ./gradlew assembleDebug        # build a debug APK
   ./gradlew installDebug         # build and install on a connected device
   ```

   On Windows use `gradlew.bat` instead of `./gradlew`.

### Release builds

`./gradlew assembleRelease` produces a minified, resource-shrunk APK (R8 is enabled for the
`release` build type). No signing config is checked in, so you need to add your own signing key
in Android Studio (**Build > Generate Signed App Bundle / APK**) or through a local Gradle
signing config that is not committed.

## Usage

1. Launch the app. On first run it asks for your stream server details (see
   [Configuration](#configuration)).
2. Grant the notification permission (Android 13+) so playback controls can appear on the lock
   screen and in the notification shade.
3. On Android 17+, grant the local network permission if your server is on your LAN or on the
   device itself.
4. Tap **Play**. The status line shows the current state:

   | Status | Meaning |
   | --- | --- |
   | Ready to Play | Connected to the playback service, not playing yet |
   | Buffering stream… | Connecting or refilling the buffer |
   | Playing Live | Audio is playing |
   | Paused | Playback paused by you |
   | Stream Ended | The server closed the stream |
   | Disconnected | The app is not connected to the playback service |

5. Leave the app or lock the screen. Playback continues, and you can pause or resume from the
   notification or lock screen.

## Configuration

The stream URL is built from four values you enter in the app:

| Field | Example | Notes |
| --- | --- | --- |
| Protocol | `https` | `http` or `https`. The app warns you when you choose `http`. |
| Host | `radio.example.com` or `192.168.1.50` | Domain or IP address. The input is validated. |
| Port | `8000` | Icecast's default is 8000. |
| Mount point | `/stream` | The path of the stream on the server. |

Those combine to a URL such as `https://radio.example.com:8000/stream`. The values are saved with
DataStore, so you only enter them once.

### Cleartext (HTTP) traffic

[`network_security_config.xml`](app/src/main/res/xml/network_security_config.xml) currently sets
`cleartextTrafficPermitted="true"` for **all** hosts, so plain-HTTP streams work anywhere. Many
home and hobby servers only speak HTTP, which is why this is on. If you only use HTTPS servers,
consider restricting cleartext to specific domains:

```xml
<network-security-config>
    <base-config cleartextTrafficPermitted="false" />
    <domain-config cleartextTrafficPermitted="true">
        <domain includeSubdomains="false">192.168.1.50</domain>
    </domain-config>
</network-security-config>
```

### Backups

`android:allowBackup` is `false`, so app settings are not included in Android cloud backups or
device-to-device transfers.

## Permissions

| Permission | Why it is needed |
| --- | --- |
| `INTERNET` | Stream audio from the server. |
| `FOREGROUND_SERVICE` | Keep the playback service alive in the background. |
| `FOREGROUND_SERVICE_MEDIA_PLAYBACK` | Declares the foreground service type (required on Android 14+). |
| `POST_NOTIFICATIONS` | Show the media notification (runtime permission on Android 13+). |
| `USE_LOOPBACK_INTERFACE` | Connect to a server on `127.0.0.1` / `localhost` (Android 17+). |
| `ACCESS_LOCAL_NETWORK` | Connect to a server on your LAN (runtime permission on Android 17+). |

## Project structure

```text
XRadioStream/
├── app/
│   ├── build.gradle.kts                 App module build script
│   ├── proguard-rules.pro               R8 rules for release builds
│   └── src/main/
│       ├── AndroidManifest.xml          Permissions, activity and playback service
│       ├── java/com/xradiostream/app/
│       │   ├── MainViewModel.kt         Connects the UI to PlaybackService
│       │   ├── MainActivity.kt          (not committed yet) Entry point and permissions
│       │   └── PlaybackService.kt       (not committed yet) Media3 session service
│       └── res/
│           ├── values/strings.xml       UI and status strings
│           └── xml/                     Network security, backup and data rules
├── gradle/
│   ├── libs.versions.toml               Version catalog (all dependency versions)
│   └── wrapper/                         Gradle wrapper
├── build.gradle.kts                     Root build script
├── settings.gradle.kts                  Repositories and module list
├── CONTRIBUTING.md
├── LICENSE
└── README.md
```

## Architecture

```text
 MainActivity (Compose UI)
        │ observes
        ▼
 MainViewModel ──── MediaController ───▶ PlaybackService (MediaSessionService)
                     (async connect)             │
                                                 ▼
                                         ExoPlayer ──▶ HTTP/HTTPS stream
```

- **`PlaybackService`** owns the `ExoPlayer` and the `MediaSession`. Because it is a
  `MediaSessionService`, Media3 handles the foreground notification and system media controls.
- **`MainViewModel`** builds a `MediaController` for the service asynchronously and exposes it as
  Compose state. It is `null` until the connection completes, and it is released when the activity
  stops or the ViewModel is cleared.
- **`MainActivity`** hosts the Compose UI, asks for runtime permissions, and calls
  `connectToService` / `releaseController` around its lifecycle.

## Testing

Test dependencies (JUnit 4, coroutines-test, AndroidX Test, Espresso, Compose UI test) are already
declared, but there are no test sources yet.

```bash
./gradlew test                   # local unit tests (app/src/test)
./gradlew connectedAndroidTest   # instrumented tests on a device (app/src/androidTest)
./gradlew lint                   # Android Lint
```

## Troubleshooting

- **`Unresolved reference: PlaybackService` or `MainActivity` not found.** The source files are
  not in the repository yet. See [Project status](#project-status).
- **`SDK location not found`.** Create `local.properties` with `sdk.dir=...` (see
  [Getting started](#getting-started)).
- **Gradle cannot find AGP 9.3.0-rc01.** Update Android Studio to a version that supports it, or
  check that the Google Maven repository is reachable.
- **A LAN or localhost server will not connect on Android 17.** Check that the local network
  permission was granted in **Settings > Apps > XRadioStream > Permissions**.
- **No lock screen controls.** Grant the notification permission (Android 13+).
- **HTTP stream fails.** Confirm the server URL in a desktop browser or VLC first, then check the
  cleartext settings described under [Configuration](#configuration).

## Project status

The committed code is a partial snapshot of the app. These files are referenced but missing:

- `app/src/main/java/com/xradiostream/app/MainActivity.kt`
- `app/src/main/java/com/xradiostream/app/PlaybackService.kt`
- The Compose screens, navigation and DataStore settings code described above

Once they are committed, this README's feature list and architecture section should be checked
against them.

## Contributing

Contributions are welcome. Please read [CONTRIBUTING.md](CONTRIBUTING.md) for the workflow, code
style and pull request checklist.

## License

XRadioStream is released under the [MIT License](LICENSE). Copyright (c) 2026 Shane W Watson.
