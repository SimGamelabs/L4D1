# SimGameLabs L4D1 Android Launcher

Lightweight Kotlin + Jetpack Compose starter for a dedicated Left 4 Dead 1 launcher.

## Included
- SimGameLabs intro screen with “PORT BY SIMGAMELABS”
- Android system folder picker (Storage Access Framework)
- Persisted folder permission attempt and saved selected folder URI
- Custom launcher menu and settings placeholder
- GitHub Actions workflow for a debug APK build

## Current status
**Launcher + first engine layer. Not playable yet.** The engine now checks the selected installation for `left4dead.exe`, `left4dead/`, and `bin/`, checks for a 64-bit ARM host, and reports whether a runtime backend is available. The runtime backend is an explicit interface, not a fake launcher: Wine/Box64, graphics translation, audio/input, and the L4D launch path still need integration and device testing. No Valve game files are included.

## Build
Open the repository in Android Studio with JDK 17 and Android SDK platform 35 installed, then build the debug APK. GitHub Actions also builds the APK and uploads it as an artifact on pushes and manual workflow runs.

## Engine roadmap
1. Verify the current Android build in GitHub Actions and on a device.
2. Integrate a redistributable Wine/Box64 runtime and its required native libraries.
3. Add a game-specific launch profile, graphics backend selection, and input/audio routing.
4. Test against a user-provided legitimate L4D1 installation and tune performance on target hardware.

### Runtime licensing
Winlator upstream: https://github.com/brunodev85/winlator (repository declares LGPL-2.1). Any code or binaries reused from upstream must preserve applicable license notices and source-distribution obligations. Runtime components and their individual licenses must be audited before redistribution.

Do not describe the game as playable until the runtime has been integrated and tested.
