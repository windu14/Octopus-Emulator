<div align="center">

# 🐙 Octopus Emulator

**Emulator Android modern yang berfokus eksklusif pada Game Boy Advance (GBA) dan Nintendo DS (NDS) dengan desain Material 3 Expressive.**

[![Platform](https://img.shields.io/badge/Platform-Android_8.0%2B-3DDC84?style=for-the-badge&logo=android&logoColor=white)](https://developer.android.com)
[![UI](https://img.shields.io/badge/UI-Jetpack_Compose_%E2%80%A2_M3_Expressive-4285F4?style=for-the-badge&logo=jetpackcompose&logoColor=white)](https://m3.material.io)
[![Cores](https://img.shields.io/badge/Core-mGBA_%26_melonDS_DS-6750A4?style=for-the-badge)](https://www.libretro.com)
[![License](https://img.shields.io/badge/Lisensi-GPLv3-blue?style=for-the-badge)](LICENSE)
[![AI-Assisted](https://img.shields.io/badge/Pengembangan-AI--Assisted-orange?style=for-the-badge)](#pengembang--transparansi-ai)

</div>

---

## 📖 Tentang Proyek

**Octopus Emulator** adalah *fork* yang direfaktor dan dikurasi secara khusus dari [**Swordfish90/Lemuroid**](https://github.com/Swordfish90/Lemuroid). Berbeda dari emulator multi-sistem umum, Octopus Emulator memangkas seluruh konsol lawas di luar ekosistem genggam Nintendo generasi GBA/NDS agar seluruh fokus tertuju pada performa tinggi, kestabilan *core* modern, kompatibilitas shader OpenGL ES, serta pengalaman sentuh dan visual **Material 3 Expressive** yang bersih di ponsel, tablet, *foldable*, hingga *Android gaming handheld*.

---

## 🎮 Konsol & Core yang Didukung

| Konsol | Core Libretro | Sorotan Utama |
| :--- | :--- | :--- |
| **Game Boy Advance (GBA)** | **mGBA** (`libmgba_libretro_android.so`) | Akurasi tinggi, *save state* stabil, *fast-forward*, dukungan cheat Action Replay / GameShark / CodeBreaker, serta kompatibilitas luas untuk ROM hack. |
| **Nintendo DS (NDS)** | **melonDS DS** (`libmelondsds_libretro_android.so`) | **FreeBIOS bawaan & Direct Boot** (langsung main tanpa perlu impor BIOS/firmware manual), akselerasi **ARM64 JIT Recompiler**, dukungan layar sentuh ganda, serta mikrofon. |

---

## ✨ Fitur Utama

### 🎨 Antarmuka Material 3 Expressive
- Dibangun 100% menggunakan **Kotlin**, **Jetpack Compose**, dan **Material 3** murni tanpa campuran komponen Material 2.
- Mendukung **Dynamic Color** (Android 12+) dengan palet netral Octopus sebagai *fallback*, serta animasi berbasis *spring physics* (`MaterialTheme.motionScheme`).
- Navigasi adaptif (`FloatingNavigationBar` di ponsel dan `NavigationRail` di layar lebar) dilengkapi **Skin Floating Bar** bertema **Kucing** dan **Gurita**.
- **Global Notification Pill** ekspresif di bagian atas layar game untuk memantau status *core*, cheat, patch, dan verifikasi kompilasi GPU shader secara *real-time* (mendukung ketuk atau geser ke atas untuk menutup cepat).

### 🕹️ Sistem Skin Controller Transparan (Multi-Slot)
- **Impor Bebas via SAF:** Tambahkan beberapa skin controller PNG transparan tanpa menimpa skin maupun kalibrasi lama.
- **Auto-Crop Push & Directional D-Pad:** Efek tekan fisik halus per tombol langsung dari satu berkas gambar skin tanpa *ghosting*.
- **Kalibrasi Interaktif:** Atur area layar (*Fit* atau *Stretch*), posisi/ukuran setiap tombol, serta efek audio klik mekanikal/taktil dengan kontrol volume khusus.

### 🖥️ Pipeline Shader GBA & NDS (OpenGL ES)
- **Preset Bawaan Optimal:** *Auto*, *Sharp*, *Smooth*, *CRT*, *LCD*, hingga *HD Upscale (CUT/CUT2/CUT3)* yang telah diaudit untuk kompatibilitas GLSL ES pada GPU Android modern.
- **Impor Shader Custom (`.glsl`):** Pilih folder shader via SAF untuk memakai shader 1-pass RetroArch/GLSL. Dilengkapi *preprocessor* otomatis (`#version`, `#pragma parameter`, makro `COMPAT_*`, pemisahan tahap `VERTEX`/`FRAGMENT`, serta *binding* uniform RetroArch seperti `MVPMatrix`, `TextureSize`, `InputSize`, `OutputSize`, dan `FrameCount`).
- **Verifikasi GPU Real-Time & Fallback Aman:** Jika shader custom gagal dikompilasi di GPU, aplikasi menampilkan alasan galat GLSL secara jelas dan otomatis kembali ke shader default tanpa layar hitam atau *crash*.

### 🛠️ Fitur Pendukung Gameplay
- **ROM Patcher Bawaan:** Terapkan patch **IPS**, **UPS**, dan **BPS** langsung dari aplikasi tanpa memodifikasi berkas ROM asli.
- **Cheat Manager In-Game:** Kelola dan aktifkan kode cheat secara langsung saat bermain melalui antarmuka JNI Libretro.
- **Editor Layar & Bingkai:** Sesuaikan skala, posisi, dan gaya bingkai layar saat memakai kontroler standar.
- **Manajemen Koleksi Cepat:** Filter koleksi berdasarkan GBA, NDS, atau ROM yang sudah di-patch, lengkap dengan pencarian instan, tampilan *grid/list*, dan *collapsible floating toolbar*.

---

## 👨‍💻 Pengembang & Transparansi AI

Proyek ini dikembangkan dan dipelihara secara personal oleh **Windu** menggunakan pendekatan **AI-Assisted Development** (pengembangan dibantu kecerdasan buatan).

> **Catatan Transparansi:** Arsitektur refaktor, peningkatan antarmuka Material 3 Expressive, penyesuaian *preprocessor* shader, hingga dokumentasi pada *repository* ini disusun oleh **Windu** dengan kolaborasi intensif bersama asisten AI. Masukan, laporan *bug*, maupun kontribusi *pull request* dari komunitas sangat diterima untuk terus menyempurnakan kualitas emulator ini.

---

## 🏗️ Cara Build (Headless / GitHub Actions)

Octopus Emulator dirancang agar dapat dikompilasi secara *headless* melalui Gradle maupun GitHub Actions:

```bash
# Build Release APK (arm64-v8a / konfigurasi proyek)
./gradlew :lemuroid-app:assembleRelease
```

> Pastikan **Android SDK** dan **NDK** telah terpasang (untuk kompilasi modul native `libretrodroid` dan *core* Libretro).

---

## 🙏 Kredit & Apresiasi

Octopus Emulator tidak akan ada tanpa karya luar biasa dari para pengembang *open-source* berikut:

- [**Filippo Scognamiglio (`Swordfish90`)**](https://github.com/Swordfish90) — Pencipta [**Lemuroid**](https://github.com/Swordfish90/Lemuroid) dan [**LibretroDroid**](https://github.com/Swordfish90/LibretroDroid) yang menjadi fondasi utama proyek ini.
- [**Tim Libretro & RetroArch**](https://www.libretro.com/) — Pengembang spesifikasi API Libretro, infrastruktur *core*, serta ekosistem shader GLSL.
- [**Vicki Pfau (`endrift`) & Kontributor mGBA**](https://mgba.io/) — Pengembang *core* emulator Game Boy Advance (**mGBA**).
- [**Jesse Talavera (`JesseTG`)**](https://github.com/JesseTG/melonds-ds), [**Arisotura (`StapleButter`)**](https://melonds.kuribo64.net/), & **Kontributor melonDS / melonDS DS** — Pengembang *core* modern Nintendo DS (**melonDS DS**) beserta dukungan FreeBIOS & Direct Boot.

---

## ⚖️ Lisensi & Penafian Legal

Octopus Emulator didistribusikan di bawah lisensi [**GNU General Public License v3.0 (GPLv3)**](LICENSE), mengikuti lisensi proyek hulu Lemuroid dan LibretroDroid.

- **Tanpa ROM & BIOS:** Aplikasi dan *repository* ini **tidak menyertakan, menghosting, maupun mendistribusikan** berkas ROM game komersial, aset berhak cipta, atau berkas BIOS resmi.
- Pengguna bertanggung jawab penuh untuk menyediakan cadangan ROM legal dari kartrid milik pribadi.
- *Game Boy Advance* dan *Nintendo DS* adalah merek dagang terdaftar milik Nintendo Co., Ltd. Proyek ini bersifat independen dan tidak berafiliasi dengan Nintendo.
