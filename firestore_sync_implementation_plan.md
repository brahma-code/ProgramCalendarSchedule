# Firebase Firestore Sync — Implementation Plan

**Project:** Program Schedule Calendar (Compose Multiplatform / KMP — Android + Web `wasmJs`)  
**Goal:** Replace single-device JSON persistence with **local-first + Firebase Firestore cloud sync** so every device (Chrome Desktop, Chrome Mobile, and Android) sees the exact same updated `program_schedule.json` data when hosted on GitHub Pages.

---

## 1. Architecture Overview

Instead of bundling heavy platform-specific Firebase SDKs (which complicate `wasmJs` interop and webpack builds), this plan uses the **Firestore REST API** directly with your existing `kotlinx.serialization.json` setup:

```text
┌─────────────────────────────────────────────────────────────────┐
│                          commonMain                             │
│  App.kt  ──►  ScheduleRepository                                │
│                  ├── Local Cache (instant UI startup)           │
│                  │     ├── Android: files/program_schedule.json │
│                  │     └── Web: localStorage["program_schedule"]│
│                  └── RemoteScheduleStore (expect/actual)        │
│                        ├── Android: HttpURLConnection (IO)      │
│                        └── Web (wasmJs): window.fetch()         │
└───────────────────────────────┬─────────────────────────────────┘
                                │ HTTPS (JSON + Bearer idToken)
                                ▼
               ┌────────────────────────────────┐
               │       Firebase Firestore       │
               │  /schedules/program_schedule   │
               └────────────────────────────────┘
```

### Key Design Decisions
- **Single-document mirror:** Stores the serialized `program_schedule.json` string inside one Firestore document (`jsonPayload`), guaranteeing 100% schema parity with offline **Export JSON** backups.
- **Local-first UX:** App always renders immediately from local cache, then fetches the latest document in the background. Edits write locally immediately and debounce cloud pushes by ~800 ms.
- **Cross-platform simplicity:** Zero extra JS/native SDKs; works cleanly on Chrome Desktop, Chrome Mobile (`wasmJs`), and Android.

---

## 2. Firestore Data Schema

- **Collection:** `schedules`
- **Document ID:** `program_schedule` (or a per-user ID if you later support multiple users)

| Field | Firestore Type | Example Value | Purpose |
| :--- | :--- | :--- | :--- |
| `schemaVersion` | `integer` | `1` | Future migration compatibility |
| `jsonPayload` | `string` | `{"schemaVersion":1,"programConfigs":{...},"entries":[...]}` | Exact serialized `program_schedule.json` |
| `updatedAt` | `string` (ISO-8601) | `"2026-12-26T16:20:00Z"` | Last write timestamp for conflict detection |

### REST Endpoint URL
```text
https://firestore.googleapis.com/v1/projects/{PROJECT_ID}/databases/(default)/documents/schedules/{DOC_ID}
```

- **Read (`GET`):** Returns `fields.jsonPayload.stringValue` and `fields.updatedAt.stringValue`.
- **Write (`PATCH`):** Append `?updateMask.fieldPaths=schemaVersion&updateMask.fieldPaths=jsonPayload&updateMask.fieldPaths=updatedAt` so only those fields are updated.

### Sample `PATCH` Request Body
```json
{
  "fields": {
    "schemaVersion": { "integerValue": "1" },
    "jsonPayload": { "stringValue": "{\"schemaVersion\":1,\"programConfigs\":{...},\"entries\":[]}" },
    "updatedAt": { "stringValue": "2026-12-26T16:20:00Z" }
  }
}
```

---

## 3. Firebase Console Setup

1. Open the [Firebase Console](https://www.google.com/search?q=https%3A%2F%2Fconsole.firebase.google.com%2F) and create a new project.
2. Go to **Build → Firestore Database → Create database** and choose **Production mode**.
3. Go to **Build → Authentication → Sign-in method** and enable **Email/Password** (or **Google**). Create your user account and copy its **UID**.
4. Go to **Project Settings → General** and copy:
   - **Project ID**
   - **Web API Key**
5. Go to **Firestore Database → Rules**, replace `<YOUR_UID>`, and publish:

```javascript
rules_version = '2';
service cloud.firestore {
  match /databases/{database}/documents {
    match /schedules/{docId} {
      allow read, write: if request.auth != null && request.auth.uid == "<YOUR_UID>";
    }
  }
}
```

> **Security note:** Never ship permanent `allow read, write: if true;` rules on a publicly hosted GitHub Pages app. Always authenticate requests and scope the rule to your UID.

---

## 4. File-by-File Code Changes

### Files to Add
1. `composeApp/src/commonMain/kotlin/com/example/programcalendar/model/FirestoreConfig.kt`
2. `composeApp/src/commonMain/kotlin/com/example/programcalendar/data/RemoteScheduleStore.kt`
3. `composeApp/src/androidMain/kotlin/com/example/programcalendar/data/RemoteScheduleStore.android.kt`
4. `composeApp/src/wasmJsMain/kotlin/com/example/programcalendar/data/RemoteScheduleStore.wasmJs.kt`

### Files to Update
1. `composeApp/src/commonMain/kotlin/com/example/programcalendar/data/ScheduleRepository.kt`
2. `composeApp/src/commonMain/kotlin/com/example/programcalendar/App.kt`
3. `composeApp/src/commonMain/kotlin/com/example/programcalendar/ui/SettingsScreen.kt`
4. `composeApp/src/commonMain/kotlin/com/example/programcalendar/ui/CalendarScreen.kt` (optional small sync dot/status in top bar)

---

## 5. Step-by-Step Implementation Details

### Step 1: Configuration & Sync State (`commonMain/model/FirestoreConfig.kt`)
```kotlin
package com.example.programcalendar.model

import kotlinx.serialization.Serializable

@Serializable
data class FirestoreConfig(
    val enabled: Boolean = false,
    val projectId: String = "",
    val apiKey: String = "",
    val collection: String = "schedules",
    val documentId: String = "program_schedule",
    val idToken: String = "" // Obtained via Firebase Auth REST API
)

sealed interface SyncStatus {
    data object LocalOnly : SyncStatus
    data object Syncing : SyncStatus
    data class Synced(val timestampIso: String) : SyncStatus
    data class Error(val message: String) : SyncStatus
}
```

### Step 2: Remote Store Interface (`commonMain/data/RemoteScheduleStore.kt`)
```kotlin
package com.example.programcalendar.data

import com.example.programcalendar.model.FirestoreConfig

data class RemoteDocument(
    val jsonPayload: String,
    val updatedAtIso: String
)

interface RemoteScheduleStore {
    suspend fun fetchLatest(config: FirestoreConfig): Result<RemoteDocument?>
    suspend fun pushSchedule(
        config: FirestoreConfig,
        jsonPayload: String,
        updatedAtIso: String
    ): Result<Unit>
}

expect fun createRemoteScheduleStore(): RemoteScheduleStore
```

### Step 3: Build Firestore REST JSON Payload Helper (Shared in `commonMain`)
Use `kotlinx.serialization.json` (`buildJsonObject`, `Json.parseToJsonElement`) so string escaping inside `jsonPayload` is always valid:
- For **write**: wrap `schemaVersion`, `jsonPayload`, and `updatedAt` in Firestore `fields`.
- For **read**: extract `root["fields"]["jsonPayload"]["stringValue"]` and `root["fields"]["updatedAt"]["stringValue"]`.
- If the HTTP response is `404`, return `Result.success(null)` (document not created yet).

### Step 4: Platform HTTP Implementations (`actual`)
- **`androidMain/data/RemoteScheduleStore.android.kt`**
  - Execute `HttpURLConnection` inside `withContext(Dispatchers.IO)`.
  - Attach `Authorization: Bearer ${config.idToken}` when `idToken` is non-blank.
  - Set `requestMethod = "PATCH"` (note: some older Android JVMs require `POST` with header `X-HTTP-Method-Override: PATCH`).
- **`wasmJsMain/data/RemoteScheduleStore.wasmJs.kt`**
  - Use browser `window.fetch(url, init)` and `.await()` from `kotlinx.coroutines`.
  - Send `Content-Type: application/json` and `Authorization: Bearer ${config.idToken}` headers.

### Step 5: Authentication Flow (Optional but Recommended)
Call Firebase Auth REST API once per device from the Settings screen:
```text
POST https://identitytoolkit.googleapis.com/v1/accounts:signInWithPassword?key={API_KEY}
```
Body:
```json
{
  "email": "<user-email>",
  "password": "<password>",
  "returnSecureToken": true
}
```
- Store the returned `idToken` and `refreshToken` in device-only storage (`localStorage` on Web, encrypted preferences / internal file on Android).
- Refresh expired tokens via `POST https://securetoken.googleapis.com/v1/token?key={API_KEY}` with `grant_type=refresh_token`.
- Never commit `password`, `refreshToken`, or `idToken` into your Git repository.

### Step 6: Local-First + Debounced Cloud Sync (`App.kt` & `ScheduleRepository.kt`)
1. **On app startup (`LaunchedEffect(Unit)`):**
   - Render immediately from `repository.loadSchedule()` (local cache).
   - If `firestoreConfig.enabled`, set `syncStatus = SyncStatus.Syncing` and call `remoteStore.fetchLatest(config)`.
   - If remote document exists and differs from local (or `remote.updatedAtIso > localLastUpdated`), save remote JSON to local cache and update Compose state.
   - If remote document is `null` (first run), push the current local schedule to Firestore to initialize it.
2. **On every user edit (add entry, delete entry, toggle day circle):**
   - Immediately save to local cache and update UI state (instant feedback).
   - Cancel any pending sync job and launch a coroutine with `delay(800)` (debounce) before calling `remoteStore.pushSchedule(...)`.
   - Update `syncStatus` to `Synced(nowIso)` on success or `Error(message)` on failure (keeping the local copy intact).

### Step 7: Settings Screen Additions (`SettingsScreen.kt`)
Add a **Cloud Sync (Firebase Firestore)** card below the existing program day-circle sections:
- Toggle switch: **Enable Firestore Sync**
- Text fields: **Project ID**, **Web API Key**, **Document ID** (default `program_schedule`)
- Sign-in fields (email/password) to obtain the Auth `idToken`
- Buttons: **Sync Now** (manual pull/refresh) and **Push Local to Cloud**
- Status badge displaying `Local only`, `Syncing…`, `Synced • <time>`, or error text
- Keep the existing **Export JSON** button for offline backups.

---

## 6. Conflict Handling Strategy

| Scenario | Behavior |
| :--- | :--- |
| Same user, single active device | Debounced `PATCH` succeeds cleanly; next device reads latest on launch |
| Offline edit on mobile | Saved locally immediately; user taps **Sync Now** (or auto-retries on reconnect) |
| Two devices edit while both open | Compare `updatedAtIso` before pushing; if remote is newer, show prompt (`Keep Local` / `Load Cloud`) |
| Token expired (`401` / `403`) | Automatically call refresh-token endpoint once and retry request |

---

## 7. Verification & Testing Checklist

- [ ] **First-time seed:** Enable sync on Desktop, push default schedule, verify `/schedules/program_schedule` appears in Firebase Console.
- [ ] **Cross-device sync (Desktop → Mobile):** Add an `IE` entry on Chrome Desktop, wait ~1–2 seconds for `Synced`, open the GitHub Pages URL on Chrome Mobile, verify both the main entry and all configured auto-entries appear.
- [ ] **Settings sync:** Toggle a day circle (`Day-14`) on Mobile, refresh Desktop, verify Settings reflects the toggle.
- [ ] **Delete propagation:** Delete a primary program entry on one device, confirm its linked auto-entries disappear on the other device after sync.
- [ ] **Offline resilience:** Disable network, add an entry, reload page, verify it remains saved locally; reconnect and tap **Sync Now**.
- [ ] **Security check:** Attempt an unauthenticated `GET`/`PATCH` against your Firestore URL (e.g. via incognito `curl`) and confirm Firebase returns `403 Permission Denied`.

---

## 8. Building & Deploying to GitHub Pages

1. Build the production WebAssembly bundle:
   ```bash
   ./gradlew :composeApp:wasmJsBrowserDistribution
   ```
2. Publish the contents of `composeApp/build/dist/wasmJs/productionExecutable/` to your `gh-pages` branch (or deploy via a GitHub Actions workflow on push to `main`).
3. Open `https://<username>.github.io/<repo>/` on both Chrome Desktop and Chrome Mobile, enter your Firestore config once per device in **Settings → Cloud Sync**, and sign in.
