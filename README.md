# StudyDeck

**Flashcards that plan your studying around your exam, and sync between your phone and your computer without any account or cloud.**

StudyDeck is a spaced-repetition flashcard app built with **Kotlin Multiplatform** and **Compose Multiplatform** for **Android** and **Desktop** (Windows, macOS, Linux). Write your cards comfortably on your computer, review them on your phone on the bus, and let the exam countdown tell you exactly how much to study each day.

Built for the [Kotlin Multiplatform Contest](https://kotlinconf.com/contest/) 2026.

| Android | Desktop |
|---|---|
| <img src="docs/screenshots/android-review.png.png" alt="Reviewing a card on Android" width="300"> | <img src="docs/screenshots/desktop-decks.png" alt="Deck list on Desktop" width="450"> |
| <img src="docs/screenshots/android-exam.png.png" alt="Exam countdown on Android" width="300"> | <img src="docs/screenshots/desktop-sync.png" alt="Sync screen on Desktop" width="450"> |

---

## Key features

### 📅 Exam countdown mode
Give a deck an exam date and StudyDeck adapts to it:
- **Readiness score:** "Exam in 5 days · 40% ready", with a progress bar (a card counts as learned after 3 successful reviews in a row).
- **Daily target:** "Review about 8 cards a day to be ready in time."
- **Exam-aware scheduling:** review intervals are capped so every card comes back at least once more before the exam, and cards already scheduled past the exam are pulled forward.

### 🔄 Phone ↔ Desktop sync over Wi-Fi
- The desktop app shows its local address and a 6-digit PIN; the phone connects to it over your Wi-Fi.
- Both devices end up with the same decks, cards, review progress, exam dates and deletions.
- Edits made on both devices are merged card by card (newest change wins), and deletions sync too.
- No account, no server, no internet connection: your data never leaves your own devices.

### 🧠 Spaced repetition (SM-2)
- Rate each card **Again / Hard / Good / Easy**; each button shows when the card will come back (10m, 1d, 6d…).
- Forgotten cards return at the end of the session.
- Progress bar and session summary.

### ✨ And also
- Create, edit, rename and delete decks and cards.
- One-tap **sample deck** to try the app immediately.
- **Desktop keyboard shortcuts:** `Space` shows the answer, `1`–`4` rate the card.
- Light and dark theme that follows your system.
- Everything is saved locally and works offline.

---

## Installation

### Requirements
- **JDK 17** or newer
- **Android Studio** (latest stable) with the **Kotlin Multiplatform** plugin, or IntelliJ IDEA
- For Android: an emulator or an Android phone with USB debugging enabled

Clone the project:
```bash
git clone https://github.com/Ahmed-wardi612/StudyDeck.git
cd StudyDeck
```

### Android
**Option 1: install the APK.** Download `StudyDeck.apk` from the [Releases](https://github.com/Ahmed-wardi612/StudyDeck/releases) page, open it on your phone and allow installing from this source.

**Option 2: build from source.**
- In Android Studio: open the project, select the **androidApp** run configuration and a device, then click **Run**.
- Or from the terminal, with a device connected:
  ```bash
  ./gradlew :androidApp:installDebug
  ```
  (On Windows use `gradlew.bat` instead of `./gradlew`.)

### Desktop (Windows, macOS, Linux)
- In Android Studio / IntelliJ: run the **desktopApp** run configuration.
- Or from the terminal:
  ```bash
  ./gradlew :desktopApp:run
  ```

### Running the tests
The shared logic (scheduling, exam planning and sync merging) is covered by unit tests:
```bash
./gradlew :shared:allTests
```

---

## How to sync
1. On your computer, open StudyDeck and click **Sync**. Note the **address** and **PIN** it shows.
   (If Windows asks about network access, allow it for private networks.)
2. On your phone, open StudyDeck and tap **Sync**. Enter the address and PIN, then tap **Sync now**.
3. Done: both devices now have the same data. Sync again whenever you like.

Both devices must be on the same Wi-Fi network. **Testing with the Android emulator?** Use the address `10.0.2.2`, which the emulator uses to reach the computer it runs on.

---

## Architecture: what's shared

Almost all of StudyDeck is written once in `commonMain` and runs on both platforms. Only a few small platform pieces use `expect`/`actual`.

| Source set | What lives there |
|---|---|
| `shared/src/commonMain` | All UI screens (Compose Multiplatform), data models, storage, SM-2 scheduler, exam planning, sync merge logic, sync HTTP client (Ktor) |
| `shared/src/androidMain` | File storage location, Back gesture, **Sync screen for the phone** (enter address + PIN) |
| `shared/src/jvmMain` | File storage location, **Ktor sync server** and **Sync screen for the desktop** (shows address + PIN) |
| `shared/src/commonTest` | Unit tests for the scheduler, exam mode and sync merging |
| `androidApp`, `desktopApp` | Thin entry points that launch the shared `App()` |

### How sync works
```
 Phone (Android)                                 Desktop (JVM)
 ───────────────                                 ─────────────
 SyncClient (Ktor client, commonMain)            SyncServer (Ktor server, jvmMain)
   │  POST /sync  + PIN header                       │
   │  body: this phone's AppData (JSON)  ─────────►  │  mergeAppData(desktop, phone)   ← commonMain
   │                                                 │  save
   │  ◄─────────  merged AppData (JSON)              │
   ▼                                                 ▼
 mergeAppData(phone, merged)  ← commonMain       Both devices now hold the same data
```
- Every deck and card has an `updatedAt` timestamp, and deletions are kept as `deletedIds`, so the same merge function on both sides gives the same result.
- `SyncScreen` is an `expect` composable with a different `actual` UI on each platform: the desktop hosts, the phone connects.

### Tech stack
- Kotlin Multiplatform + Compose Multiplatform (Material 3)
- Ktor (client on both platforms, CIO server on desktop)
- kotlinx.serialization (JSON storage and sync)
- kotlin.test

---

## Project structure
```
StudyDeck/
├── androidApp/      Android entry point (MainActivity)
├── desktopApp/      Desktop entry point (main.kt)
└── shared/
    └── src/
        ├── commonMain/   Shared UI and logic
        ├── commonTest/   Shared tests
        ├── androidMain/  Android-specific code
        └── jvmMain/      Desktop-specific code
```

## Author
[@Ahmed-wardi612](https://github.com/Ahmed-wardi612)
