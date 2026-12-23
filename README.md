# Freefall Android AI — Personal Assistant 2027

**Freefall Android AI** ialah pembantu AI peribadi Android berasaskan konsep [walidboulanouar/freefall](https://github.com/walidboulanouar/freefall) yang dibina semula secara natif menggunakan **Kotlin, Jetpack Compose, Material Design 3, Android Accessibility Service, MediaProjection API, SpeechRecognizer/TTS, Room Database, dan Android Keystore** — tanpa root dan tanpa memerlukan komputer selepas dipasang.

## Audit Repositori Rujukan (`walidboulanouar/freefall`)
- Repositori asal `freefall` ialah ejen suara + skrin untuk **macOS (Swift + Python)**, Windows dan Linux (preview), **tanpa sokongan Android terbina dalam**.
- Konsep seni bina yang digunakan semula secara natif ke Android:
  - **Element Table (`ScreenParser.kt`)**: menukar hierarki skrin kepada jadual elemen berindeks berserta tapisan medan sensitif (`SecureFieldMask`).
  - **Multi-Provider AI Router (`AiEngineRouter.kt`)**: menyokong Local On-Device, Ollama, Google Gemini, OpenRouter, OpenAI, dan Claude dengan keutamaan percuma/tempatan.
  - **Dry Run & Safety Controls**: pratonton langkah tanpa menyentuh skrin serta pengesahan keselamatan eksplisit.

## Ciri Utama
- **Arahan Suara Dwibahasa**: Bahasa Melayu (`ms-MY`) & Inggeris (`en-US`) dengan TTS dua hala.
- **4 Mod Operasi AI**:
  1. `Guide Mode` — panduan langkah demi langkah.
  2. `Drive Mode` — kawalan skrin dengan kebenaran & pengesahan pasca-tindakan.
  3. `Background Mode` — tugasan latar belakang patuh had Android.
  4. `Dry Run Mode` — pelan tindakan tanpa menyentuh skrin.
- **Jarvis Voice Assistant**: Orb suara masa nyata, sokongan wake word `"Hey Jarvis"` dengan alternatif **Push-to-Talk**, Floating AI Assistant, Quick Settings Tile, Notifikasi Kawalan AI, dan butang **Emergency STOP** sentiasa kelihatan.
- **6 Enjin AI Modular**: Local On-Device (percuma/offline), Ollama (LAN), Google Gemini, OpenRouter, OpenAI, Claude — dengan sekatan automatik ke atas API berbayar sehingga diluluskan pengguna.
- **10 Halaman UI/UX Mesra Samsung One UI** (Dark Mode & Light Mode):
  AI Dashboard, Voice Assistant, AI Chat, Screen Understanding, Automation Center, Task History, AI Model Settings, Permission Center, Privacy Center, System Settings.

## Dokumentasi
- [Panduan Pemasangan (INSTALLATION.md)](INSTALLATION.md)
- [Panduan Pengguna (USER_GUIDE.md)](USER_GUIDE.md)
- [Keselamatan & Privasi (SECURITY.md)](SECURITY.md)
- [Laporan Pengujian (TEST_REPORT.md)](TEST_REPORT.md)
- [Sejarah Perubahan (CHANGELOG.md)](CHANGELOG.md)
