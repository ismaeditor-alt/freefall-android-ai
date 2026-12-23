# Panduan Pemasangan APK — Freefall Android AI

Aplikasi ini **tidak memerlukan komputer atau root** selepas APK dimuat turun ke telefon Android anda.

## 1. Muat Turun APK
Anda boleh mendapatkan APK melalui dua cara:
1. **Terus dari build ini**: `app/build/outputs/apk/release/app-release.apk` atau `app/build/outputs/apk/debug/app-debug.apk`.
2. **Melalui GitHub Actions (Cloud CI)**:
   - Buka repositori GitHub anda di pelayar telefon.
   - Pergi ke tab **Actions** → pilih workflow **Freefall Android AI CI & APK Build**.
   - Muat turun artifact `freefall-android-ai-release-apk` atau `freefall-android-ai-debug-apk`, kemudian ekstrak fail `.apk`.

## 2. Pasang pada Telefon Android / Samsung One UI
1. Ketik fail `.apk` yang dimuat turun dalam aplikasi **My Files**.
2. Jika diminta, benarkan **Install unknown apps** untuk pelayar atau **My Files**.
3. Ketik **Install** → **Open**.

## 3. Tetapan Kebenaran (Penting untuk Samsung One UI / Android 13–15)
Buka halaman **Permission Center** di dalam aplikasi:
1. **Mikrofon & Notifikasi**: Ketik *Minta Kebenaran* dan pilih *While using the app*.
2. **Display Over Other Apps (Floating Jarvis)**: Ketik *Buka Overlay* → aktifkan **Freefall Android AI**.
3. **Accessibility Service**:
   - Pada Android 13–15 (termasuk Samsung One UI 5/6/7), jika pilihan **Freefall AI Screen & Control** dikelabukan (*Restricted setting*):
     1. Pergi ke **Settings > Apps > Freefall Android AI** (atau ketik *Buka App Info* dalam Permission Center).
     2. Ketik ikon **3 titik (⋮)** di penjuru atas kanan → pilih **Allow restricted settings** dan sahkan biometrik/PIN anda.
     3. Kembali ke **Settings > Accessibility > Installed apps > Freefall AI Screen & Control** dan aktifkan.
4. **Pengecualian Bateri (Samsung)**: Tetapkan bateri aplikasi kepada **Unrestricted** supaya One UI tidak mematikan perkhidmatan Jarvis secara tiba-tiba.

## 4. Kemas Kini Versi Aplikasi
- Buka **System Settings > Semak Kemas Kini APK** untuk menyemak keluaran GitHub Releases terkini.
- Untuk menerbitkan versi baharu secara automatik melalui GitHub Actions, cipta tag seperti `v1.0.1` dan push ke GitHub — workflow akan membina APK baharu dan melampirkannya pada GitHub Release.
