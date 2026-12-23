# Dasar Keselamatan & Privasi — Freefall Android AI

## Prinsip Keselamatan Teras
1. **Tanpa Root & Patuh Android**: Aplikasi hanya menggunakan API rasmi Android (`AccessibilityService`, `MediaProjection`, `SpeechRecognizer`, `TileService`, `Android Keystore`). Tiada pemintasan sekatan OS atau `FLAG_SECURE`.
2. **Perlindungan Kata Laluan, PIN & OTP**:
   - `ScreenParser` menapis semua nod dengan `isPassword == true` serta kata kunci sensitif (`password`, `kata laluan`, `PIN`, `OTP`, `TAC`, `CVV`) menjadi `[REDACTED_SENSITIVE_FIELD]`.
   - `SafetyGuard` menyekat sebarang percubaan AI untuk menaip atau membaca medan sensitif tersebut.
3. **Sekatan Aplikasi Perbankan & Dompet Digital**:
   - Aplikasi perbankan Malaysia dan antarabangsa (Maybank MAE/M2U, CIMB OCTO, Public Bank, RHB, HLB, Bank Islam, Touch 'n Go eWallet, Boost, Samsung Wallet, Google Wallet, pengurus kata laluan & authenticator) disekat secara lalai daripada bacaan dan kawalan automatik.
4. **Pengesahan Pengguna Wajib**:
   - Sebelum menghantar mesej, membuat pembayaran/pemindahan, memadam fail/aplikasi, mengambil tangkapan skrin, atau mengubah tetapan sensitif, dialog pengesahan akan muncul. Jika ditolak, tugasan dihentikan serta-merta.
5. **Penyulitan API Key (Android Keystore)**:
   - Semua API key disimpan dalam `EncryptedSharedPreferences` dengan `MasterKey` berasaskan `AES256_GCM` dan dikecualikan daripada cloud backup (`backup_rules.xml`, `data_extraction_rules.xml`).
6. **Ketelusan Penuh & Emergency Stop**:
   - Tiada rakaman skrin atau mikrofon tersembunyi. Tangkapan skrin `MediaProjection` hanya menangkap 1 bingkai selepas dialog kebenaran sistem dan terus dimatikan.
   - Status semasa (`AI Sedang Melihat Skrin` / `AI Sedang Mengawal Skrin`) dipaparkan secara nyata pada bar atas, overlay terapung, dan notifikasi berserta butang **Emergency STOP**.
