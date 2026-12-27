# Program Schedule Calendar (Compose Multiplatform / KMP)

A **Kotlin Multiplatform + Compose Multiplatform** Gradle application that runs on **Chrome Desktop**, **Chrome Mobile** (via WebAssembly / `wasmJs`), and **Android**.

It displays a dynamic **3-month calendar** (current month through the next 2 months—for example, **December 2026, January 2027, and February 2027**), automatically generates countdown reminder entries based on customizable 14-day settings, uses the **Autumn Maple** color palette, and persists everything in **`program_schedule.json`**.

---

## 1. Features Implemented

- **Full-Screen Single Month View with Navigation Arrows**
  - **Single Month View**: Displays **one month at a time** filling 100% of the available screen height and width.
  - **Previous (`<`) & Next (`>`) Arrows**: Integrated into the month header bar for effortless month-by-month navigation.
  - **Disabled Stack Navigation**: The **Previous Arrow (`<`)** automatically disables (`enabled = false`) when on the starting month in the stack, preventing backward navigation past the initial month.
  - **Responsive Layouts**: Full-screen 7-column calendar grid on desktop/tablets and month date list view on mobile (`< 600.dp`).
- **Firebase Firestore Cloud Sync (Local-First)**
  - **Firestore REST Interop**: Syncs full schedule JSON data using lightweight REST endpoints on both Android and Web (`wasmJs`).
  - **Local-First UX**: Renders instantly from local cache on startup, then reconciles changes from Firestore in the background.
  - **Debounced Pushing**: Automatically debounces cloud writes (~800ms) on schedule modifications.
  - **Firebase Auth Support**: Integrated email/password sign-in in Settings UI to secure Firestore document read/writes.
- **Add Entry Dialog**: Click any day cell to add a new program entry:
  - **Title** (required `String`)
  - **Type** dropdown: `IE`, `PCS`, `Hatha Yoga`, `Devi Sadhna`, `Upa Yoga`, `Janani`, `Others`
  - Shows a live preview of which auto-entries will be created before saving.
  - Shows existing entries on that date with a **Delete** button (deleting a primary program also removes its linked auto-entries).
- **Automatic Countdown Entries**: When you add a program on `programDate`, every selected day offset `n` in Settings creates an entry on `programDate - n days` with the text `"{n} days for {Program}"` (or `"1 day for {Program}"` when `n == 1`), colored with a softer shade of that program's color.
- **Settings Page** (Settings icon in the top toolbar):
  - Lists all 7 programs in order with two lines of 7 selectable circles below each:
    - **A week before:** `Day-14`, `Day-13`, `Day-12`, `Day-11`, `Day-10`, `Day-9`, `Day-8`
    - **Program Week:** `Day-7`, `Day-6`, `Day-5`, `Day-4`, `Day-3`, `Day-2`, `Day-1`
  - Tapping a circle toggles selection immediately and saves to `program_schedule.json`.
  - Includes **Export JSON** (downloads `program_schedule.json` in Chrome / writes to Downloads on Android), **Reset Defaults**, and a live JSON preview box.

---

## 2. Project Structure

```text
ProgramScheduleCalendar/
├── program_schedule.json                 # Root JSON config & entries file
├── README.md                             # This guide
├── settings.gradle.kts
├── build.gradle.kts
├── gradle.properties
├── gradle/
│   ├── libs.versions.toml                # All Kotlin / Compose / AGP versions
│   └── wrapper/gradle-wrapper.properties # Targets Gradle 8.11.1
└── composeApp/
    ├── build.gradle.kts                  # Android + WasmJs targets & dependencies
    └── src/
        ├── commonMain/
        │   ├── composeResources/files/
        │   │   └── program_schedule.json # Bundled seed JSON
        │   └── kotlin/com/example/programcalendar/
        │       ├── App.kt                # Root composable & Calendar/Settings navigation
        │       ├── model/
        │       │   └── ScheduleModels.kt # ProgramType colors/defaults, CalendarEntry, YearMonthKey
        │       ├── data/
        │       │   ├── DefaultScheduleData.kt
        │       │   ├── ScheduleRepository.kt # Auto-entry math, toggle, delete, JSON read/write
        │       │   └── ScheduleStorage.kt    # expect interface for platform persistence
        │       ├── theme/
        │       │   └── AutumnTheme.kt    # Autumn Maple Material 3 palette
        │       └── ui/
        │           ├── CalendarScreen.kt     # Top bar, legend, 600dp responsive switch
        │           ├── DesktopCalendarGrid.kt# 3-month full-screen grid
        │           ├── MobileCalendarList.kt # 2-week (14-row) vertical scrolling list
        │           ├── AddEntryDialog.kt     # Dialog with required title & type dropdown
        │           └── SettingsScreen.kt     # 7 programs x 14 selectable day circles
        ├── androidMain/
        │   ├── AndroidManifest.xml
        │   └── kotlin/com/example/programcalendar/
        │       ├── MainActivity.kt
        │       └── data/ScheduleStorage.android.kt
        └── wasmJsMain/
            ├── resources/
            │   ├── index.html
            │   └── styles.css
            └── kotlin/com/example/programcalendar/
                ├── main.kt
                └── data/ScheduleStorage.wasmJs.kt
```

---

## 3. Color Palette & Program Colors

Theme colors are taken directly from the attached Autumn Maple palette in `theme/AutumnTheme.kt`:

| Swatch | Hex | Usage |
| :--- | :--- | :--- |
| Deep Espresso | `#5C2813` | Top toolbar, month headers, primary buttons |
| Warm Cinnamon | `#9F5818` | Secondary accent, weekend headers |
| Soft Sand | `#E5BA85` | Subtitles, container accents |
| Golden Amber | `#EEAC32` | Highlight & Hatha Yoga program |
| Autumn Orange | `#F76D22` | Today highlight, focused inputs, IE program |

Each program type in `model/ScheduleModels.kt` has its own unique primary color and a close lighter shade for auto-entries:

| Program Type | Primary Color | Auto-Entry Shade | Default Days Before |
| :--- | :--- | :--- | :--- |
| **IE** | `#F76D22` | `#FDE2D2` | `14, 7, 5, 3, 2, 1` |
| **PCS** | `#9F5818` | `#EFE0D1` | `3, 2, 1` |
| **Hatha Yoga** | `#EEAC32` | `#FCF0D1` | `7, 5, 3, 2, 1` |
| **Devi Sadhna** | `#B83B1D` | `#F5D8D1` | `2, 1` |
| **Upa Yoga** | `#6B7A3B` | `#E3E8D3` | `3, 2, 1` |
| **Janani** | `#D47A42` | `#F8E5D8` | `3, 2, 1` |
| **Others** | `#5C2813` | `#E6DBD5` | `2, 1` |

---

## 4. `program_schedule.json` Format & Storage

```json
{
  "schemaVersion": 1,
  "programConfigs": {
    "IE": [14, 7, 5, 3, 2, 1],
    "PCS": [3, 2, 1],
    "Hatha Yoga": [7, 5, 3, 2, 1],
    "Devi Sadhna": [2, 1],
    "Upa Yoga": [3, 2, 1],
    "Janani": [3, 2, 1],
    "Others": [2, 1]
  },
  "entries": [
    {
      "id": "entry_1766750000000_0",
      "dateIso": "2026-12-26",
      "title": "Winter IE Batch",
      "typeName": "IE",
      "isAutoEntry": false,
      "parentEntryId": null,
      "daysBefore": null
    },
    {
      "id": "entry_1766750000000_0_auto_1",
      "dateIso": "2026-12-12",
      "title": "14 days for IE",
      "typeName": "IE",
      "isAutoEntry": true,
      "parentEntryId": "entry_1766750000000_0",
      "daysBefore": 14
    }
  ]
}
```

### How persistence works on each platform
- **Android**: Reads and writes directly to `context.filesDir/program_schedule.json`. Clicking **Export JSON** also writes a copy to the device's `Downloads/program_schedule.json`.
- **Web (Chrome Desktop & Chrome Mobile)**: Because web browsers block direct silent writes to local disk paths for security, live edits read/write automatically to `window.localStorage` under the key `"program_schedule.json"`. Clicking **Export JSON** in the Settings page downloads the updated `program_schedule.json` file so you can drop it into your project root folder.

---

## 5. How to Run the Project

### Prerequisites
- **Android Studio Ladybug (2024.2.1+)** or newer (or IntelliJ IDEA 2024.3+)
- **JDK 17** or **JDK 21** configured in Android Studio (`Settings → Build, Execution, Deployment → Build Tools → Gradle → Gradle JDK`)
- Modern **Google Chrome** (supports WasmGC for Compose Web)

### Step A: Open in Android Studio
1. Unzip `ProgramScheduleCalendar.zip`.
2. Open Android Studio → **Open** → select the `ProgramScheduleCalendar` folder.
3. Wait for Gradle Sync to download **Gradle 8.11.1** and all dependencies automatically.
   *(If you run from the terminal before opening in Android Studio, run `gradle wrapper` once or use Android Studio's bundled Gradle sync.)*

### Step B: Run on Chrome Desktop (Web)
Open the Android Studio Terminal inside the project root and run:
```bash
./gradlew :composeApp:wasmJsBrowserDevelopmentRun
```
*(On Windows: `gradlew.bat :composeApp:wasmJsBrowserDevelopmentRun`)*

Chrome will open automatically at `http://localhost:8080`. Resize the browser window narrower than `600px` (or open Chrome DevTools device toolbar `F12 → Ctrl+Shift+M`) to see it switch automatically between the **full-screen 3-month desktop grid** and the **2-week vertical mobile list**.

### Step C: Run on Chrome Mobile (Real Phone)
To test on your Android/iOS phone over the same Wi-Fi network:
1. Run the dev server bound to all interfaces:
   ```bash
   ./gradlew :composeApp:wasmJsBrowserDevelopmentRun --args="--host 0.0.0.0"
   ```
   Or build the static web bundle:
   ```bash
   ./gradlew :composeApp:wasmJsBrowserDistribution
   ```
   and serve `composeApp/build/dist/wasmJs/productionExecutable/` with any static server (e.g., `python3 -m http.server 8080`).
2. Find your computer's local IP (e.g., `192.168.1.20`) and open `http://<YOUR_IP>:8080` in **Chrome Mobile**.

### Step D: Run as a Native Android App
1. Select the **`composeApp`** run configuration in Android Studio's toolbar.
2. Choose an Android Emulator or connected phone and click **Run ▶**.

---

## 6. Quick Customization Guide

- **Change program colors or default reminder days**: Edit the `ProgramType` enum in `composeApp/src/commonMain/kotlin/com/example/programcalendar/model/ScheduleModels.kt`.
- **Add or rename a program type**: Add an entry to `ProgramType` in `ScheduleModels.kt` and update `program_schedule.json`. The UI dropdown, legend, and Settings screen update automatically.
- **Change the desktop ↔ mobile breakpoint**: Update `MOBILE_BREAKPOINT = 600.dp` in `ui/CalendarScreen.kt`.
- **Change the number of visible days on mobile**: Edit `val rowHeight: Dp = (maxHeight / 14f)` in `ui/MobileCalendarList.kt`.
- **Change the countdown wording**: Edit `labelText` inside `ScheduleRepository.addEntryWithAutoEntries()` in `data/ScheduleRepository.kt`.
- **Change theme colors**: Edit `AutumnPalette` in `theme/AutumnTheme.kt`.
