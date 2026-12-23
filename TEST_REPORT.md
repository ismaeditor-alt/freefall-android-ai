# Laporan Pengujian — Freefall Android AI (v1.0.0)

Tarikh Pengujian: 23 Disember 2026  
Persekitaran Binaan: Linux x86_64 (`OpenJDK 21`, `Gradle 8.8`, `Android SDK API 35`, `Build Tools 35.0.0`)

## 1. Keputusan Binaan & Pengesahan APK (LULUS)

| Item | Status | Butiran Sebenar |
|---|---|---|
| Kompilasi Kotlin & Compose (`compileDebugKotlin`, `compileReleaseKotlin`) | **LULUS** | 0 ralat, 0 amaran |
| Lint Vital Release (`lintVitalRelease`) | **LULUS** | 0 ralat kritikal |
| R8 Minification & Resource Shrinking (`minifyReleaseWithR8`) | **LULUS** | Saiz dikecilkan kepada **2.2 MB** |
| Debug APK (`app/build/outputs/apk/debug/app-debug.apk`) | **TERBINA** | 20 MB — SHA-256: `b430f20a16815b5b804b4f9485fcd93c0fc705b308f0c9b82fc3ef53bb564630` |
| Release APK (`app/build/outputs/apk/release/app-release.apk`) | **TERBINA** | 2.2 MB — SHA-256: `7c0c91c82dd5d5e15136a279fea6f7acb14bcabd53b66399f3089e4b0db3b918` |
| Tandatangan APK (`apksigner verify`) | **LULUS** | Sah (`Android Debug` certificate untuk sideload terus) |
| Metadata APK (`aapt2 dump badging`) | **LULUS** | `package='com.freefall.android'`, `minSdk=26` (Android 8.0+), `targetSdk=35` (Android 15) |

## 2. Keputusan Ujian Unit Automatik (`./gradlew testDebugUnitTest`)

**Jumlah: 12 / 12 LULUS (0 gagal, 0 ralat, 0 dilangkau)**

| Suite Ujian | Ujian | Masa | Perkara Disahkan |
|---|---|---|---|
| `SafetyGuardTest` | 5/5 LULUS | 0.012s | Sekatan aplikasi perbankan Malaysia (Maybank MAE, CIMB OCTO, TnG eWallet, Bitwarden), penapisan medan kata laluan/PIN/OTP, sekatan skrin dilindungi, pengesahan wajib untuk hantar mesej/bayar/padam fail |
| `AutomationEngineTest` | 3/3 LULUS | 0.008s | Pengesahan langkah tidak mereka-reka kejayaan apabila pelaksanaan gagal, kehadiran kesemua 4 mod operasi (`GUIDE`, `DRIVE`, `BACKGROUND`, `DRY_RUN`), tetapan lalai selamat (`allowPaidApis=false`, `blockBankingApps=true`, `DRY_RUN`) |
| `LocalOnDeviceProviderTest` | 2/2 LULUS | 0.170s | Penguraian arahan suara Bahasa Melayu berbilang langkah (`"Buka Chrome kemudian tatal ke bawah"`), cari fail, taip teks, dan buka URL |
| `ActionParserTest` | 2/2 LULUS | 0.106s | Pengekstrakan JSON pelan tindakan AI serta fallback selamat untuk teks biasa |

## 3. Senarai Semak Pengujian Peranti Fizikal (Samsung One UI)

Oleh kerana persekitaran pembangunan awan ini ialah pelayan Linux tanpa perkakasan telefon Samsung fizikal atau emulator perkakasan, perkara berikut telah disemak pada peringkat kod & manifest dan perlu disahkan pada telefon anda selepas memasang `app-release.apk`:

| Kategori | Status Kod/Binaan | Nota Kekangan & Alternatif |
|---|---|---|
| Keserasian Android & Samsung One UI | Disahkan `minSdk 26` – `targetSdk 35` | Panduan *Allow restricted settings* terbina dalam `Permission Center` |
| Kebenaran Accessibility & Kawalan Skrin | Manifest & `accessibility_service_config.xml` disahkan | Perlu diaktifkan secara manual oleh pengguna pada peranti |
| Arahan Suara Bahasa Melayu (`ms-MY`) | Logik `SpeechRecognizer` & `TTS` disahkan | Jika wake word berterusan disekat oleh penjimat bateri OEM, **Push-to-Talk** berfungsi serta-merta |
| Sambungan AI (Gemini/OpenAI/Claude/OpenRouter/Ollama) | Router + ujian sambungan + sekatan API berbayar disahkan | Masukkan API key atau URL Ollama di `AI Model Settings` dan tekan **Uji Sambungan** |
| Penggunaan Bateri & RAM | Release APK R8 hanya 2.2 MB, tiada gelung latar belakang aktif bila tidak digunakan | Ukur penggunaan sebenar melalui *Samsung Device Care > Battery & Memory* |
| Emergency Stop | Disambung di TopBar, Floating Overlay, dan Notifikasi | Hentikan `AutomationEngine`, `AccessibilityService`, dan `VoiceEngine` serentak |
