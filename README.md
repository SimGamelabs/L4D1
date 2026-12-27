# SimGameLabs L4D1 Android Launcher

Lightweight Kotlin + Jetpack Compose starter for a dedicated Left 4 Dead 1 launcher.

## Included
- SimGameLabs intro screen with “PORT BY SIMGAMELABS”
- Android system folder picker (Storage Access Framework)
- Persisted folder permission attempt and saved selected folder URI
- Custom launcher menu and settings placeholder
- GitHub Actions workflow for a debug APK build

## Current status
**Launcher starter only.** This does not yet run Left 4 Dead. Wine/Box64/DXVK and L4D-specific executable compatibility are not integrated. The Play button explicitly reports that runtime integration is pending. No Valve game files are included.

## Build
Open the repository in Android Studio with JDK 17 and Android SDK platform 35 installed, then build the debug APK. GitHub Actions also builds the APK and uploads it as an artifact on pushes and manual workflow runs.

## Next milestones
1. Verify launcher build and folder selection on a real Android device.
2. Add robust folder validation for the user's own game installation.
3. Research and integrate a legally distributable Wine/Box64-based runtime.
4. Test the actual L4D executable and profile performance on target hardware.

Do not describe the game as playable until the runtime has been integrated and tested.
