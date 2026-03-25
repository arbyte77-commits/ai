# Beach Chase (Android 2D Game)

Beach Chase is a lightweight 2D cartoon-style Android game built with **Kotlin + Canvas (SurfaceView)**.

## Gameplay
- The orange character is the **runner** (player).
- The blue character is the **chaser** (AI).
- Use on-screen **left/right touch buttons** to move.
- Survive as long as possible.
- If the chaser touches the runner, the round ends.
- Score is based on survival time.
- Tap **Restart** to play again.

## Features implemented
- ✅ Android native app (Kotlin)
- ✅ Forced **landscape orientation**
- ✅ 16:9 virtual resolution with scaling to device screens
- ✅ 2D beach environment (sky/sea/sand)
- ✅ Touch controls
- ✅ Simple chase AI
- ✅ Collision detection
- ✅ Survival timer + score + best score
- ✅ Restart flow after game over
- ✅ Simple sound effects using `ToneGenerator`
- ✅ Difficulty increases over time (chaser gets faster)

## Project structure

```text
BeachChase/
├── build.gradle.kts
├── settings.gradle.kts
├── gradle.properties
└── app/
    ├── build.gradle.kts
    ├── proguard-rules.pro
    └── src/main/
        ├── AndroidManifest.xml
        ├── java/com/example/beachchase/
        │   ├── MainActivity.kt
        │   └── BeachChaseGameView.kt
        └── res/
            ├── layout/activity_main.xml
            └── values/
                ├── strings.xml
                └── themes.xml
```

## How to run in Android Studio
1. Open Android Studio.
2. Select **Open** and choose this project folder (`/workspace/ai`).
3. Let Gradle sync.
4. Connect an Android phone (USB debugging) or launch an emulator.
5. Press **Run**.

## How to build APK
### Debug APK (Android Studio)
- `Build > Build Bundle(s) / APK(s) > Build APK(s)`

### Debug APK (command line)
If your machine has Gradle set up:
```bash
gradle :app:assembleDebug
```
APK output path:
```text
app/build/outputs/apk/debug/app-debug.apk
```

## Performance notes
- Uses a custom game loop with capped frame delta.
- Minimal allocations in update loop.
- No heavy physics engine or large textures.
- Works well for mid-range devices.

## Customization ideas
- Replace drawn circles with sprite sheets.
- Add a full start menu and pause menu.
- Replace tone sounds with `.ogg` assets via `SoundPool`.
- Add multiple beach maps and obstacles.
