# Panduan Pengguna — Freefall Android AI (Jarvis)

## 1. Memilih Mod Operasi AI
Anda boleh menukar mod pada bila-bila masa di **AI Dashboard** atau **Automation Center**:
- **Dry Run Mode (Lalai / Paling Selamat)**: AI menganalisis arahan & skrin lalu memaparkan senarai langkah tanpa menekan apa-apa.
- **Guide Mode**: AI memberi panduan langkah demi langkah secara suara/teks.
- **Drive Mode**: AI mengawal skrin (buka aplikasi, tekan butang, tatal, taip) dengan semakan keselamatan & pengesahan skrin selepas setiap langkah.
- **Background Mode**: Menjalankan tugasan yang dibenarkan di latar belakang tanpa mengganggu skrin hadapan.

## 2. Menggunakan Jarvis Voice Assistant
1. Buka **Voice Assistant** atau tambah **Jarvis AI** ke **Quick Settings Tile** (panel tarik turun Samsung).
2. Pilih bahasa **Bahasa Melayu** atau **English**.
3. Ketik orb bulat di tengah (**Push-to-Talk**) dan sebut arahan anda, contohnya:
   - `"Buka Chrome kemudian tatal ke bawah"`
   - `"Baca skrin"`
   - `"Cari fail invois"`
   - `"Taip Selamat pagi"`
   - `"Layari google.com"`
4. Anda boleh mengaktifkan **Wake Word "Hey Jarvis"** atau **Mod Perbualan Berterusan** di bawah orb. Jika OEM Android menghentikan pendengaran latar belakang untuk jimat bateri, Push-to-Talk kekal tersedia serta-merta.

## 3. Memilih Enjin AI (Multi AI Engine)
Buka **AI Model Settings**:
- **Local On-Device AI**: Aktif secara lalai, **percuma & luar talian**.
- **Ollama**: Masukkan URL pelayan LAN/Tailscale anda (cth: `http://192.168.1.100:11434`).
- **Google Gemini / OpenRouter**: Masukkan API key (disulitkan dalam Android Keystore) dan ketik **Uji Sambungan**.
- **OpenAI / Claude (Berbayar)**: Disekat secara lalai. Aktifkan suis **Benarkan API Berbayar** hanya jika anda meluluskan penggunaan berbayar.

## 4. Emergency STOP
- Butang merah **STOP** sentiasa berada di bar atas aplikasi, pada pil **Floating Jarvis**, dan dalam **Notifikasi Kawalan AI**.
- Menekan **STOP** akan menghentikan semua tindakan automasi, pengecaman suara, dan bacaan suara serta-merta.
