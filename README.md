# SimGameLabs L4D1 Android Launcher

Lightweight Kotlin + Jetpack Compose starter for a dedicated Left 4 Dead 1 launcher.

## Included
- SimGameLabs intro screen with “PORT BY SIMGAMELABS”
- Android system folder picker (Storage Access Framework)
- Persisted folder permission attempt and saved selected folder URI
- Custom launcher menu and settings placeholder
- GitHub Actions workflow for a debug APK build

## Current status
**Launcher + first engine layer. Not playable yet.** The engine now checks the selected installation for `left4dead.exe`, `left4dead/`, and `bin/`, checks for a 64-bit ARM host, and reports whether a runtime backend is available. An experimental runtime-directory adapter now checks for Box64, Wine, and a prepared Wine prefix under app-private `filesDir/l4d-runtime/`, and routes Start Game through the backend only when readiness checks pass. The repository still does not include those runtime binaries, a prepared prefix, graphics translation drivers, or complete audio/input integration; the game is not yet playable. SAF folder providers that do not expose a safe native path are rejected rather than passed incorrectly to Wine. No Valve game files are included.

## Build
Open the repository in Android Studio with JDK 17 and Android SDK platform 35 installed, then build the debug APK. GitHub Actions also builds the APK and uploads it as an artifact on pushes and manual workflow runs.

## Engine roadmap
1. Verify the current Android build in GitHub Actions and on a device.
2. Package/build a license-compliant arm64 Box64 + Wine runtime and required libraries under the expected runtime directory.
3. Add safe game-folder staging/mounting, then integrate a game-specific launch profile, graphics backend selection, and input/audio routing.
4. Test against a user-provided legitimate L4D1 installation and tune performance on target hardware.

### Runtime licensing
Winlator upstream: https://github.com/brunodev85/winlator (repository declares LGPL-2.1). Any code or binaries reused from upstream must preserve applicable license notices and source-distribution obligations. Runtime components and their individual licenses must be audited before redistribution.

Do not describe the game as playable until the runtime has been integrated and tested.


## Runtime bundle import

The launcher now has an **Install Runtime Bundle** menu item. It imports a ZIP selected by the user into app-private storage, rejects ZIP path traversal, limits extraction to 6 GiB / 100,000 entries, and validates the required layout before activation.

The ZIP must have these paths at its root:

```text
bin/box64
wine/bin/wine
wine/lib/...
prefix/...
lib/...
```

The bundle must be built for Android arm64 and include every required shared library and a correctly prepared Wine prefix. The app does not download or redistribute third-party runtime binaries automatically. Import success only confirms file layout; it does not verify ELF ABI/dependencies, graphics-driver compatibility, audio, or successful game execution.

Before redistributing a bundle, audit the license of every component and comply with source/notices obligations. The upstream Winlator repository is LGPL-2.1: https://github.com/brunodev85/winlator
