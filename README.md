# 🎮 Merge Master — Android Game

A 2048-style number merge puzzle game with a clean **sketch / hand-drawn wireframe aesthetic**.

---

## 📁 Project Structure

```
MergeMaster/
├── app/src/main/
│   ├── java/com/mergemaster/game/
│   │   ├── GameEngine.kt          ← Pure game logic (rotate→merge→rotate)
│   │   ├── GameBoardView.kt       ← Custom canvas-drawn board view
│   │   ├── HomeActivity.kt        ← Home screen (left wireframe)
│   │   ├── GameActivity.kt        ← Gameplay screen (right wireframe)
│   │   ├── SwipeGestureDetector.kt← Swipe input handler
│   │   └── PrefsManager.kt        ← SharedPreferences for scores/settings
│   ├── res/
│   │   ├── layout/
│   │   │   ├── activity_home.xml  ← Home screen UI
│   │   │   └── activity_game.xml  ← Game screen UI
│   │   ├── drawable/              ← All sketch-style button backgrounds
│   │   └── values/
│   │       ├── colors.xml
│   │       ├── strings.xml
│   │       └── styles.xml
│   └── AndroidManifest.xml
├── build.gradle
├── settings.gradle
└── gradle.properties
```

---

## 🚀 Setup in Android Studio

1. **Open Android Studio** → File → Open → select the `MergeMaster` folder
2. Wait for Gradle sync to complete
3. Connect a device or start an emulator (API 24+)
4. Click **Run ▶**

---

## 🎮 Game Logic — How It Works

### Single Merge Function (Direction-Agnostic)

All 4 directions use **one** merge algorithm:

```
move(direction):
  1. Rotate grid so direction maps to LEFT
  2. Apply mergeLeft() to every row
  3. Rotate grid back to original orientation
  4. If board changed → spawn new tile
```

### Merge Row Algorithm

```
Input:  [2, 0, 2, 4]
Step 1 Compress:  [2, 2, 4]
Step 2 Merge:     [4, 0, 4]   ← double-merge prevented by skipping merged tile
Step 3 Compress:  [4, 4, 0, 0]
```

**Double-merge bug is fixed**: `[2,2,2,2]` → `[4,4,0,0]` ✅  (NOT `[8,0,0,0]`)

### Grid Rotations

| Direction | Rotate Before | Rotate After |
|-----------|--------------|--------------|
| LEFT      | none         | none         |
| RIGHT     | rotate 180°  | rotate 180°  |
| UP        | rotate CCW   | rotate CW    |
| DOWN      | rotate CW    | rotate CCW   |

---

## ✨ Features

| Feature | Status |
|---------|--------|
| 4×4 grid (classic) | ✅ |
| 5×5 grid (medium) | ✅ |
| 6×6 grid (hard) | ✅ |
| Swipe input | ✅ |
| Merge pop animation | ✅ |
| Spawn fade-in animation | ✅ |
| Undo (3 uses) | ✅ |
| Shuffle (3 uses) | ✅ |
| Boost (3 uses) | ✅ |
| Score + Best Score | ✅ |
| Progress bar to 2048 | ✅ |
| Game Over detection | ✅ |
| Win (2048) detection | ✅ |
| Daily Reward | ✅ |
| Persistent best score | ✅ |
| Sketch / wireframe UI | ✅ |

---

## 🎨 UI Design — Sketch Aesthetic

The UI exactly matches the wireframe:
- **White/off-white** backgrounds (`#FAFAFA`)
- **Dark ink** strokes (`#1A1A1A`) on all cards and buttons
- **Rounded corners** (16–20dp) throughout
- **Bold typography** with letter spacing
- Tile colors progress from white (2) → orange (8–32) → gold (128–512) → green (2048)

---

## 🔧 Extending the Game

### Add a new grid size
In `PrefsManager.getGridSize()` — already supports 4, 5, 6.

### Add Time Attack mode
In `GameActivity`, add a `CountDownTimer` that fires every second and calls `updateUI()`.

### Add themed skins
Add a color map in `GameBoardView.tileColors` and a skin selector in Settings.

### Add ads (AdMob)
- Interstitial: show every 3 games in `GameActivity.showGameOverDialog()`
- Rewarded: offer in exchange for Undo/Shuffle/Boost when count is 0

---

## 📋 Requirements

- Android Studio Hedgehog (2023.1.1) or newer
- Kotlin 1.9+
- minSdk 24 (Android 7.0)
- targetSdk 34

---

## 🐛 Known Bugs to Avoid (Already Fixed)

| Bug | Fix Applied |
|-----|-------------|
| Double merge `[2,2,2,2]→[8,0,0,0]` | Skip index after merge ✅ |
| Game over detected too early | Check both empty cells AND adjacents ✅ |
| Board unchanged triggers spawn | Only spawn when `boardChanged == true` ✅ |
| Tiles merge twice in one move | `i++` after merge in mergeRow ✅ |
