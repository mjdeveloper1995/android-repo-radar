<div align="center">

# 📡 Repo Radar

**Find GitHub repositories and get notified when they ship a release. A native Android app built with Kotlin, Jetpack Compose, Paging 3, Retrofit, Room and WorkManager.**

[![CI](https://github.com/mjdeveloper1995/android-repo-radar/actions/workflows/ci.yml/badge.svg)](https://github.com/mjdeveloper1995/android-repo-radar/actions/workflows/ci.yml)
![Kotlin](https://img.shields.io/badge/Kotlin-2.4-7F52FF?logo=kotlin&logoColor=white)
![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4?logo=jetpackcompose&logoColor=white)
![Min SDK](https://img.shields.io/badge/minSdk-26-3DDC84?logo=android&logoColor=white)
![License](https://img.shields.io/badge/license-MIT-7c3aed)

</div>

<p align="center">
  <img src="docs/screenshots/showcase.png" alt="Repo Radar screens: search with infinite scroll, repo details with releases, release radar with NEW badges, dark mode, background check settings" width="100%"/>
</p>

Search any public GitHub repo, tap the bell, and Repo Radar checks it in the background and sends a notification when a new release lands. No account and no API key needed: results are cached in Room so the app opens instantly and keeps working offline, and release checks use **ETags**, so repos that haven't changed don't count against GitHub's rate limit.

## ✨ Features

| | Feature |
| :---: | --- |
| 🔎 | **Search** all of GitHub with infinite scroll (Paging 3 + `RemoteMediator`), debounced typing, sort (stars, recently updated, best match) and language chips |
| 📴 | **Offline-first**: every page is cached in Room. Reopen a search with no network and the results are still there, with a clear "you're offline" banner |
| 📦 | **Repo details**: stars, forks, issues, topics and the latest releases with readable release notes (Markdown flattened for previews) |
| 📡 | **Radar**: follow repos, see their latest tag, and get **NEW** badges and a tab badge for releases you haven't opened |
| 🔔 | **Background checks** with WorkManager every 6, 12 or 24 hours, optionally on Wi-Fi only. Grouped notifications that deep-link straight to the repo |
| ⏱️ | **Rate-limit aware**: `If-None-Match` ETags turn unchanged checks into free `304`s; a used-up limit shows *when* you can try again |
| 🌗 | Light, dark or system theme, edge-to-edge, links open in Custom Tabs |

## 📱 Screens

| Explore | Repo | Radar | Settings | Dark | Empty radar |
| :---: | :---: | :---: | :---: | :---: | :---: |
| <img src="docs/screenshots/01_explore.png" width="140"/> | <img src="docs/screenshots/02_repo_details.png" width="140"/> | <img src="docs/screenshots/03_radar.png" width="140"/> | <img src="docs/screenshots/04_settings.png" width="140"/> | <img src="docs/screenshots/07_radar_dark.png" width="140"/> | <img src="docs/screenshots/08_radar_empty.png" width="140"/> |

<details>
<summary>▶️ Quick tour (GIF)</summary>
<p align="center"><img src="docs/screenshots/demo.gif" width="300"/></p>
</details>

Screenshots are rendered from the real composables with [Roborazzi](https://github.com/takahirom/roborazzi) on the JVM (`./gradlew :app:recordRoborazziDebug`), using real public repos as sample data, so they always match the code.

## 🏗️ Architecture

Clean Architecture split into Gradle modules. Feature modules only see repository **interfaces** in `core:domain`; they never touch Retrofit, Room or WorkManager.

```mermaid
graph TD
    app[":app<br/>MainActivity · NavHost · Coil · WorkManager setup"]
    subgraph features
        explore[":feature:explore"]
        repo[":feature:repo"]
        radar[":feature:radar"]
        settings[":feature:settings"]
    end
    sync[":sync:work<br/>ReleaseCheckWorker · notifications"]
    designsystem[":core:designsystem<br/>theme · RepoCard · banners"]
    data[":core:data<br/>RemoteMediator · repositories · DataStore"]
    network[":core:network<br/>Retrofit · OkHttp · error mapping"]
    database[":core:database<br/>Room entities · DAOs · PagingSource"]
    domain[":core:domain<br/>contracts · formatting · query building · release diff"]
    model[":core:model<br/>pure Kotlin models"]

    app --> features
    app --> sync
    app --> data
    features --> designsystem
    features --> domain
    sync --> domain
    data --> domain
    data --> network
    data --> database
    designsystem --> domain
    domain --> model
```

**How a search flows:** `ExploreViewModel` debounces the query → `Pager` reads a Room `PagingSource` → `RepoSearchMediator` fetches the next GitHub page into Room in one transaction → Room invalidates and the list updates. The UI never reads the network directly, which is why it works offline and survives process death.

**How a release check works:** `ReleaseCheckWorker` asks GitHub for each followed repo's `/releases/latest` with the last ETag. `304` means nothing changed (and costs nothing). A new release ID with a later date is marked unseen and notified. The first check after following only records a baseline, so following ten repos never fires ten notifications.

| Layer | What's inside |
| --- | --- |
| **UI** | Jetpack Compose + Material 3. Each screen is a stateless `XxxScreen(state, callbacks)` plus a thin `XxxRoute` that wires the `@HiltViewModel`. `LazyPagingItems` load states drive loading, empty, error banner and "load more" footer. |
| **State** | `StateFlow` with `combine` / `flatMapLatest` / `debounce`, `cachedIn(viewModelScope)` for paging, `stateIn(WhileSubscribed(5s))`. |
| **Network** | Retrofit 3 + kotlinx.serialization, one OkHttp client (with disk cache) shared with Coil. HTTP errors become typed `RadarError`s: `Offline`, `RateLimited(resetsAt)`, `NotFound`, `Server(code)`. |
| **Data** | Room with exported schema, `@Relation`, `@Upsert`, case-insensitive lookups, de-duplication across shifting pages, orphan cleanup, a 1-hour cache TTL, GitHub's 1,000-result cap. DataStore for settings. Injectable `java.time.Clock`. |
| **Background** | `@HiltWorker` + `HiltWorkerFactory`, unique periodic work with network/battery constraints, exponential backoff, expedited "check now", POST_NOTIFICATIONS on Android 13+, deep links `reporadar://repo/{owner}/{name}`. |
| **Build** | Version catalog + convention plugins in `build-logic/`, KSP, type-safe Navigation Compose routes, R8 for release (≈ 2.3 MB APK). |

## 🧪 Tests

77 tests, all on the JVM, run on every push by GitHub Actions:

- **Domain** (plain JUnit): compact counts (`53.8k`), relative times, search query building and cache keys, "is this release new?"
- **Network** (MockWebServer): JSON mapping, headers, ETag round trip and `304`, repos without releases, rate limit vs plain `403`, offline
- **Database** (Robolectric + in-memory Room): paging order, orphan cleanup, relations, case-insensitive lookups
- **Paging** (`RemoteMediator`): refresh/append, end of pages, the 1,000 cap, duplicate results, errors keep the cache, cache TTL
- **Radar + worker**: baselines, new releases, `304`s, offline retries, notifications on/off, notification grouping
- **ViewModels** (fakes + Turbine): debounce timing, filters, follow toggles, unseen badges, undo unfollow, settings
- **Screenshots** (Roborazzi): every screen in light and dark

```bash
./gradlew testDebugUnitTest      # everything
./gradlew :app:lintDebug
```

## 🚀 Getting started

Requirements: Android Studio (latest stable) or JDK 17+ with the Android SDK.

```bash
git clone https://github.com/mjdeveloper1995/android-repo-radar.git
cd android-repo-radar
./gradlew :app:installDebug
```

It works without any key (GitHub allows 60 requests an hour, 10 searches a minute). If you hit the limit while developing, add a [personal access token](https://github.com/settings/tokens) with no scopes to `local.properties` (git-ignored) for 5,000 an hour:

```properties
github.token=ghp_yourTokenHere
```

## 🧰 Tech stack

Kotlin 2.4 · Jetpack Compose (BOM 2026.11) · Material 3 · Navigation Compose (type-safe, deep links) · Paging 3 · Retrofit 3 · OkHttp 5 · kotlinx.serialization · Coil 3 · Room · DataStore · WorkManager · Hilt · Custom Tabs · Coroutines & Flow · JUnit · MockWebServer · Turbine · Robolectric · Roborazzi · GitHub Actions

## 👋 Need an app like this?

I'm **Mayur Jain**, a Senior Mobile Developer with 10+ years of building Android (Kotlin, Java) and Flutter apps that real people use every day.

- 🌐 [mayur-bio.web.app](https://mayur-bio.web.app)
- 💼 [LinkedIn](https://www.linkedin.com/in/mayurjain-mobile)
- ✉️ mjdeveloper.ind@gmail.com

Also see: [Pocket Ledger](https://github.com/mjdeveloper1995/android-expense-tracker), an offline-first expense tracker in Kotlin + Compose, and [Flutter Realtime Chat](https://github.com/mjdeveloper1995/flutter-realtime-chat), a production-style Flutter + Firebase chat app.

## 📄 License

[MIT](LICENSE)
