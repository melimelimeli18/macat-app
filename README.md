<h1 align="center">MaCat</h1>

<p align="center">
  <b>Potret kucing → otomatis jadi stiker transparan → koleksi, kolase, dan peta kucing.</b><br>
  Aplikasi Android (Kotlin + Jetpack Compose). Semua diproses di HP, tanpa upload foto.
</p>

<p align="center">
  <img alt="Android" src="https://img.shields.io/badge/Android-8.0%2B-3DDC84?logo=android&logoColor=white">
  <img alt="Kotlin" src="https://img.shields.io/badge/Kotlin-Jetpack%20Compose-7F52FF?logo=kotlin&logoColor=white">
  <img alt="ML Kit" src="https://img.shields.io/badge/ML%20Kit-on--device-4285F4?logo=google&logoColor=white">
</p>

<table>
  <tr>
    <td width="33%" valign="top"><img src="screenshots/01-my-cats.png" width="100%"><h3>My Cats</h3>Koleksi stiker kucing hasil jepretan.</td>
    <td width="33%" valign="top"><img src="screenshots/02-detail.png" width="100%"><h3>Detail Stiker</h3>Badan kucing transparan di atas container bulat.</td>
    <td width="33%" valign="top"><img src="screenshots/03-patpat.png" width="100%"><h3>PatPat</h3>Pilih kucing, lalu tekan <i>Pat the Cat</i>.</td>
  </tr>
  <tr>
    <td width="33%" valign="top"><img src="screenshots/04-templates.png" width="100%"><h3>Templates</h3>Kolase bulanan siap dibagikan.</td>
    <td width="33%" valign="top"><img src="screenshots/05-map.png" width="100%"><h3>Peta Kucing</h3>Spot kucing di sekitar kamu.</td>
    <td width="33%" valign="top"><img src="screenshots/06-stats.png" width="100%"><h3>Stats</h3>Ringkasan koleksi kucingmu.</td>
  </tr>
</table>

## Fitur

- **Kamera + deteksi kucing**: ML Kit Image Labeling & Object Detection.
- **Stiker otomatis**: ML Kit Subject Segmentation memotong badan kucing jadi PNG transparan.
- **Impor dari galeri**: lewat Photo Picker, tanpa izin galeri penuh.
- **Kolase & share**: template kolase, ekspor 1080 px ke Instagram/WhatsApp.
- **Peta Kucing**: MapLibre + OpenFreeMap; lokasi hanya disimpan di HP.
- **PatPat**: elus kucingmu dengan animasi tangan.

## Instalasi

### Opsi 1: pasang APK

1. Unduh APK terbaru dari halaman [Releases](../../releases).
2. Buka file di HP Android (8.0+), izinkan **Install unknown apps** bila diminta.
3. Buka MaCat, beri izin kamera (dan lokasi kalau mau pakai Peta).

### Opsi 2: build dari source

Butuh **JDK 17+** dan Android SDK Platform **37.2** (`compileSdk` 37.2; Compose 1.13 mensyaratkannya).

```bash
git clone https://github.com/melimelimeli18/macat.git
cd macat
echo "sdk.dir=/path/ke/Android/Sdk" > local.properties   # kalau belum ada
./gradlew :app:assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

> [!TIP]
> Mau coba tanpa kucing sungguhan? Buka ⚙ (di Kamera, Peta, atau Templates) → **Muat 12 kucing contoh**. Foto contoh diproses lewat pipeline stiker yang sama dan disebar ke 5 spot di sekitar lokasi kamu (atau Jakarta kalau izin lokasi tidak ada).

> [!NOTE]
> Modul ML Kit Subject Segmentation diunduh otomatis lewat Google Play Services saat pertama dipakai, jadi HP perlu Play Services dan koneksi internet sekali.

## Struktur

```
app/src/main/java/com/macat/app/
  MacatApp.kt            AppContainer (DI manual)
  navigation/            NavHost + bottom nav (Kamera, My Cats, PatPat, Peta, Templates, Stats)
  feature/onboarding/    Splash, Onboarding, Izin Kamera
  feature/camera/        CameraX + deteksi live, proses stiker, izin lokasi
  feature/stickers/      My Cats, Detail Stiker, hapus, ganti nama
  feature/patpat/        PatPat: pilih kucing, elus kepalanya
  feature/templates/     Templates, Editor Kolase, Pilih Stiker, Share
  feature/map/           Peta Kucing (MapLibre + OpenFreeMap), Popup Spot, Galeri Spot
  feature/stats/         Statistik koleksi
  feature/settings/      Pengaturan
  cv/                    ML Kit: labeling, object detection, subject segmentation, pembuat stiker
  collage/               Template JSON (assets/templates) + renderer Canvas
  data/                  Room, DataStore, repository, demo seeder
  ui/                    Token desain + komponen "chunky"
```

## Privasi

- Tidak ada foto yang diunggah. Lokasi hanya disimpan di HP dan tidak ikut di kolase.
- Foto kamera disimpan ke Galeri (`Pictures/MaCat`).
