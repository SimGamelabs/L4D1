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
