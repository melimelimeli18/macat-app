<h1 align="center">MaCat</h1>

<p align="center">
  <b>Snap a cat → it turns into a transparent sticker → collect, make collages, and map your cats.</b><br>
  Android app (Kotlin + Jetpack Compose). Everything runs on your phone; no photos are uploaded.
</p>

<p align="center">
  <img alt="Android" src="https://img.shields.io/badge/Android-8.0%2B-3DDC84?logo=android&logoColor=white">
  <img alt="Kotlin" src="https://img.shields.io/badge/Kotlin-Jetpack%20Compose-7F52FF?logo=kotlin&logoColor=white">
  <img alt="ML Kit" src="https://img.shields.io/badge/ML%20Kit-on--device-4285F4?logo=google&logoColor=white">
</p>

<table>
  <tr>
    <td width="33%" valign="top"><img src="screenshots/01-my-cats.png" width="100%"><h3>My Cats</h3>Your collection of cat stickers.</td>
    <td width="33%" valign="top"><img src="screenshots/02-patpat.png" width="100%"><h3>PatPat</h3>Pick a cat, then tap <i>Pat the Cat</i>.</td>
    <td width="33%" valign="top"><img src="screenshots/03-templates.png" width="100%"><h3>Templates</h3>Monthly collages ready to share.</td>
  </tr>
</table>

## Features

- **Camera + cat detection**: ML Kit Image Labeling and Object Detection.
- **Automatic stickers**: ML Kit Subject Segmentation cuts the cat out as a transparent PNG.
- **Import from gallery**: uses the Photo Picker, so no full gallery permission is needed.
- **Collages & sharing**: collage templates exported at 1080 px for Instagram/WhatsApp.
- **Cat Map**: MapLibre + OpenFreeMap; locations are stored only on your phone.
- **PatPat**: pet your cats with a hand animation.

## Installation

### Option 1: install the APK

1. Download the latest APK from the [Releases](../../releases) page.
2. Open it on your Android phone (8.0+) and allow **Install unknown apps** if asked.
3. Open MaCat and grant camera permission (and location if you want to use the map).

### Option 2: build from source

Requires **JDK 17+** and Android SDK Platform **37.2** (`compileSdk` 37.2, required by Compose 1.13).

```bash
git clone https://github.com/melimelimeli18/macat-app.git
cd macat-app
echo "sdk.dir=/path/to/Android/Sdk" > local.properties   # if it doesn't exist yet
./gradlew :app:assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

> [!TIP]
> No real cat around? Open ⚙ (in Camera, Map, or Templates) → **Load 12 sample cats** (*Muat 12 kucing contoh*). The sample photos go through the same sticker pipeline and are spread over 5 spots near you (or Jakarta if location permission is off).

> [!NOTE]
> The ML Kit Subject Segmentation module is downloaded automatically through Google Play Services the first time it's used, so the phone needs Play Services and an internet connection once.

## Project structure

```
app/src/main/java/com/macat/app/
  MacatApp.kt            AppContainer (manual DI)
  navigation/            NavHost + bottom nav (Camera, My Cats, PatPat, Map, Templates, Stats)
  feature/onboarding/    Splash, onboarding, camera permission
  feature/camera/        CameraX + live detection, sticker processing, location permission
  feature/stickers/      My Cats, sticker detail, delete, rename
  feature/patpat/        PatPat: pick a cat and pet its head
  feature/templates/     Templates, collage editor, sticker picker, share
  feature/map/           Cat Map (MapLibre + OpenFreeMap), spot popup, spot gallery
  feature/stats/         Collection stats
  feature/settings/      Settings
  cv/                    ML Kit: labeling, object detection, subject segmentation, sticker maker
  collage/               JSON templates (assets/templates) + Canvas renderer
  data/                  Room, DataStore, repositories, demo seeder
  ui/                    Design tokens + "chunky" components
```

## Privacy

- No photos are uploaded. Locations stay on your phone and are never included in collages.
- Camera photos are saved to the gallery (`Pictures/MaCat`).
