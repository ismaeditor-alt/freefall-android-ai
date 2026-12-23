# Changelog — Freefall Android AI

## [1.0.0] - 2026-12-23
### Added
- Seni bina natif Android menggunakan Kotlin, Jetpack Compose, dan Material Design 3 (Dark Mode & Light Mode, mesra Samsung One UI).
- 10 halaman lengkap: AI Dashboard, Voice Assistant, AI Chat, Screen Understanding, Automation Center, Task History, AI Model Settings, Permission Center, Privacy Center, dan System Settings.
- 4 Mod Operasi AI: Guide Mode, Drive Mode, Background Mode, dan Dry Run Mode.
- Enjin Multi-AI modular untuk Local On-Device (percuma/offline), Ollama, Google Gemini, OpenRouter, OpenAI, dan Claude dengan kawalan kelulusan API berbayar.
- Enjin Automasi 7-peringkat dengan pengesahan keadaan skrin pasca-tindakan dan cuba semula terkawal.
- Perkhidmatan Accessibility (`FreefallAccessibilityService`), tangkapan skrin MediaProjection (`ScreenCaptureService`), Floating Jarvis Foreground Service, dan Quick Settings Tile (`JarvisQuickSettingsTile`).
- Enjin Suara Dwibahasa Bahasa Melayu (`ms-MY`) & Inggeris (`en-US`) dengan Push-to-Talk, wake word `"Hey Jarvis"`, mod perbualan berterusan, dan TTS.
- Pangkalan data Room (`FreefallDatabase`) untuk sejarah tugasan, log langkah, perbualan, dan rutin automasi.
- Penyulitan Android Keystore (`KeystoreManager`) untuk API key dan `SafetyGuard` untuk sekatan aplikasi perbankan & penapisan PIN/OTP/kata laluan.
- GitHub Actions CI workflow (`.github/workflows/android-ci.yml`) untuk ujian unit automatik dan binaan APK artifact.
