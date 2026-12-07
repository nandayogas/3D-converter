# NL 3D CONVERTER

Aplikasi Android (Kotlin, Jetpack Compose, minSdk 29) untuk menyiapkan model 3D offline, khususnya untuk asset Godot 4.

## Status saat ini (v0.1.0)

Ini adalah **kerangka awal**, belum aplikasi lengkap.

Sudah ada:
- Import file lewat Storage Access Framework, menampilkan nama, ukuran, dan format.
- Deteksi format dari ekstensi (OBJ, FBX, STL, DAE, PLY, GLTF).
- Validator header GLB 2.0 (`utils/GlbValidator.kt`), siap dipakai untuk memvalidasi hasil export.
- Tema Material 3 dengan aksen pink dan latar charcoal.

Belum ada (sengaja, belum dibuat palsu):
- Konversi ke GLB. Tombolnya dinonaktifkan.
- Assimp, glTF-Transform, dan Filament belum dipasang. Dependency-nya harus diverifikasi dulu sebelum ditambahkan.
- Viewer 3D, optimasi tekstur, dan History/Settings.

## Build

Requirement: Android Studio (Hedgehog atau lebih baru) dengan JDK 17.

1. Buka folder ini di Android Studio.
2. Biarkan Gradle sync selesai. Android Studio akan membuat `gradle wrapper` dan `local.properties` sendiri.
3. Build APK debug: **Build → Build Bundle(s) / APK(s) → Build APK(s)**, atau dari terminal `./gradlew assembleDebug`.
4. Hasil: `app/build/outputs/apk/debug/app-debug.apk`.

Catatan: versi AGP, Kotlin, dan Compose BOM di kode ini belum dikompilasi di lingkungan pembuatan. Jika sync gagal, cek kompatibilitas versi di Android Studio.

## Struktur

```
app/src/main/java/com/nl/converter3d/
  MainActivity.kt        UI utama (Home)
  ui/theme/Theme.kt      Warna dan tema
  utils/ModelFormat.kt   Daftar format impor dan deteksi ekstensi
  utils/GlbValidator.kt  Validasi header GLB 2.0
```

Modul lain dari spesifikasi (`importer/`, `converter/`, `exporter/`, `viewer/`, `materials/`, `storage/`) akan ditambahkan saat fiturnya diimplementasikan.

## Fitur baru di v0.2.0

- **Paste HTML three.js → GLB**: tempel HTML yang berisi scene three.js, tekan Render, lalu Export GLB.
  - Scene harus tersedia sebagai `window.scene = scene;` di HTML Anda.
  - three.js v0.176.0 dimuat dari CDN jsDelivr, jadi fitur ini membutuhkan koneksi internet.
  - Hasil export divalidasi dengan `GlbValidator` sebelum disimpan. Scene tanpa mesh dibatalkan.
  - Shader kustom dan efek post-processing tidak ikut terekspor oleh `GLTFExporter`.
