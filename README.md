# CalmRead — Android (Kotlin + Jetpack Compose)

A calm, anti-algorithm news & long-form reading app inspired by Hushread's UI and UX (**audio Listen / TTS intentionally excluded**).

## Features Included

- **Story Timeline Grouping**: Related articles are clustered into a single Story Card showing source counts and a mini thread preview. Tap to open the chronological **Story Timeline** screen showing how the story unfolded report by report.
- **3 Switchable Layouts**: Toggle effortlessly between **Card**, **Magazine**, and **List** views from the feed toolbar or Settings.
- **Swipe Gestures**:
  - **Swipe Left** on any article → opens the **Quick Take** summary sheet (3 key takeaways without losing your place).
  - **Swipe Right** on any article → saves/removes it from **Saved**.
- **Folders, Tags & Sorting**: Custom folders with emoji icons & accent colors, unread counts, mark-folder-read, tag chips, search bar, and sort rules (`Story Timelines`, `Newest First`, `Oldest First`, `Unread First`).
- **Real RSS/Atom Fetching + Offline-First Room DB**: Subscribe to any RSS/Atom URL, pull to refresh, extract clean readable HTML with Jsoup, and browse pre-seeded bilingual demo stories immediately on first launch.
- **Distraction-Free Full-Screen Reader**:
  - Themes: **System**, **Light** (warm paper), **Sepia** (archival cream), **Dark** (low-strain night), and **E-Ink** (high-contrast monochrome `#FFFFFF` / `#000000` with crisp 1dp borders and zero drop shadows).
  - Typography: Serif, Sans, or Mono; adjustable text size (`14–26sp`), line spacing (`1.35–2.0×`), and horizontal margins (`12–36dp`).
- **Interactive Bilingual Reading (`English ↔ Hindi`)**: Tap **any paragraph** to smoothly reveal or hide its inline Hindi (or English) translation right underneath. Includes an `EN ↔ HI` reveal-all toggle and direction switcher. Seeded articles carry curated offline Hindi translations; live RSS articles use `MyMemory` translation with Room caching.
- **EPUB Export for Kindle / Kobo / E-Ink**: Exports clean, high-contrast `.epub` files natively (via `ZipOutputStream` + `FileProvider`) ready to share straight to e-readers.
- **No Audio / TTS**: Built purely for calm visual reading.

## Project Structure

```
CalmRead/
├── build.gradle.kts
├── settings.gradle.kts
├── gradle/libs.versions.toml
├── gradle/wrapper/gradle-wrapper.properties
└── app/
    ├── build.gradle.kts
    └── src/main/
        ├── AndroidManifest.xml
        ├── res/
        └── java/com/calmread/app/
            ├── CalmReadApp.kt
            ├── MainActivity.kt
            ├── domain/model/Models.kt
            ├── data/
            │   ├── local/ (Entities, Daos, CalmReadDatabase, PreferencesStore)
            │   ├── network/ (RssFeedParser, ArticleExtractor, TranslationService)
            │   ├── export/ (EpubExporter)
            │   ├── seed/ (SeedData — bilingual demo timelines)
            │   └── repository/ (CalmReadRepository)
            └── ui/
                ├── theme/ (Color, Type, Theme — Light/Sepia/Dark/E-Ink)
                ├── components/ (FeedCards, SwipeableArticleCard, QuickTakeSheet, ReaderSettingsSheet)
                ├── screens/ (Home, StoryTimeline, Reader, Folders, Saved, Settings)
                ├── navigation/ (CalmReadNavHost)
                └── viewmodel/ (CalmReadViewModel)
```

## How to Build & Run

1. Open the `CalmRead/` folder in **Android Studio** (Ladybug or newer, JDK 17).
2. Let Gradle sync (it downloads Gradle 8.9 + dependencies automatically from `gradle/libs.versions.toml`).
3. Run on an Android emulator or device (`minSdk 26`, `targetSdk 35`).

> Note: This project was authored on an environment without Android SDK / Gradle CLI installed, so no local APK compile was executed here. Verify Gradle sync and build in Android Studio (or via CI with Android SDK 35).

## Customizing

- **Change Seeded Feeds/Stories**: Edit `app/src/main/java/com/calmread/app/data/seed/SeedData.kt`.
- **Swap Translation Provider**: Edit `app/src/main/java/com/calmread/app/data/network/TranslationService.kt` (e.g., to point at LibreTranslate, Google Cloud Translate, or your own backend).
- **App Name / Branding**: Update `app/src/main/res/values/strings.xml` and `applicationId` in `app/build.gradle.kts`.
