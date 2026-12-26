<div align="center">

<img src="./docs/images/app_icon.jpg" alt="Ikon Aplikasi SakuTahun" width="96" style="border-radius: 22px;" />

# SakuTahun

**Aplikasi pencatat keuangan pribadi 1 tahun, target tabungan, evaluasi bulanan, & laporan PDF elegan untuk Android.**

[![Platform](https://img.shields.io/badge/Platform-Android-0F3D32?style=for-the-badge&logo=android&logoColor=white)](./app)
[![Kotlin](https://img.shields.io/badge/Kotlin-Jetpack%20Compose-1E6F50?style=for-the-badge&logo=kotlin&logoColor=white)](./app/build.gradle.kts)
[![Material 3](https://img.shields.io/badge/UI-Material%20Design%203-C58B2A?style=for-the-badge)](./app/src/main/java/com/example/ui/theme)
[![License](https://img.shields.io/badge/License-All%20Rights%20Reserved-B3261E?style=for-the-badge)](./LICENSE)

<br />

<img src="./docs/images/banner.jpg" alt="Banner SakuTahun" width="100%" />

</div>

---

> [!IMPORTANT]
> ### 🔒 Pemberitahuan Penggunaan (Wajib Hubungi Pemilik)
> Proyek **SakuTahun** bersifat **All Rights Reserved (Hak Cipta Dilindungi)**.
> Jika Anda melakukan **`git clone`**, ingin mencoba, memodifikasi, atau memakai aplikasi ini untuk kebutuhan pribadi maupun komersial, **harap hubungi pemilik terlebih dahulu untuk meminta izin**:
>
> - **Email Pemilik:** **[saidhafiz321@gmail.com](mailto:saidhafiz321@gmail.com)**
> - **Subjek Email:** `Izin Penggunaan Aplikasi SakuTahun`
> - **Ketentuan Lengkap:** Baca [`LICENSE`](./LICENSE) dan [`NOTICE.md`](./NOTICE.md)

---

## ✨ Fitur-Fitur Utama

| Fitur | Keterangan |
| :--- | :--- |
| **Ringkasan & Arus Kas Bulanan** | Pantau total **pemasukan**, **pengeluaran**, **saldo bersih (surplus/defisit)**, dan **rasio tabungan** dalam satu tampilan bersih. |
| **Siklus Bulan Kustom (Tanggal Gajian)** | Atur tanggal mulai siklus **1–28** (misalnya gajian tanggal **25** → siklus dihitung **25 – 24 bulan berikutnya**) agar transaksi tidak terhitung dua kali. |
| **Tabungan & Target (Celengan)** | Buat banyak target tabungan (*Dana Darurat, Liburan, Gadget, Rumah*, dll.), setor/tarik cepat, saran dari surplus bulan ini, dan hitung otomatis **saran nabung per bulan**. |
| **Evaluasi Bulanan & Rekap 1 Tahun** | Verdict status otomatis (*Sangat Hemat, Terkendali, Waspada, Melebihi Target*), grafik **donat kategori**, perbandingan vs bulan lalu, keseimbangan *Kebutuhan / Wajib / Keinginan*, dan **tren 12 bulan**. |
| **Heatmap Kalender Interaktif** | Lihat kepadatan pengeluaran & pemasukan harian dalam satu siklus (mendukung lintas bulan untuk siklus gajian). |
| **Pengeluaran Rutin & Pengingat** | Simpan tagihan tetap bulanan dengan tanggal jatuh tempo **1–31** (otomatis menyesuaikan hari terakhir pada bulan pendek seperti Februari) + **notifikasi pengingat harian & tagihan**. |
| **Ekspor Laporan PDF A4, CSV & Bagikan** | Cetak laporan **PDF A4 bergrafik** (bulanan & 1 tahun, lengkap dengan kartu ringkasan, grafik donat/batang, tabel rincian, dan tombol **Buka PDF**), ekspor **CSV (Excel)**, atau bagikan ringkasan teks. |
| **Mode Terang, Gelap & Sistem** | Tampilan **Material 3** dengan palet *Deep Emerald & Warm Gold* yang nyaman di mode **Terang**, **Gelap**, atau mengikuti tema ponsel. |
| **Penyimpanan Ganda (Cloud & Lokal)** | Mendukung sinkronisasi **Cloud Firestore + Google Sign-In**, sekaligus **Mode Lokal (Room)** lengkap dengan fitur **migrasi otomatis** ke cloud saat login. |

---

## 🖼️ Cuplikan Aset Visual Aplikasi

<table align="center">
  <tr>
    <td align="center" width="50%">
      <img src="./docs/images/hero_preview.jpg" alt="Ilustrasi Layar Masuk SakuTahun" width="100%" />
      <br /><sub><b>Ilustrasi Utama & Perencanaan 1 Tahun</b></sub>
    </td>
    <td align="center" width="50%">
      <img src="./docs/images/empty_state.jpg" alt="Ilustrasi Buku Catatan SakuTahun" width="100%" />
      <br /><sub><b>Ilustrasi Status Kosong yang Bersih</b></sub>
    </td>
  </tr>
</table>

---

## 🛠️ Teknologi yang Digunakan

- **Bahasa & UI:** Kotlin, Jetpack Compose, Material Design 3
- **Arsitektur:** MVVM + `StateFlow` / `collectAsStateWithLifecycle` + Repository Pattern (`SakuDataSource`)
- **Cloud Backend:** Firebase Authentication (Google Sign-In via Jetpack Credential Manager) & Cloud Firestore dengan Security Rules ketat per pengguna
- **Penyimpanan Lokal:** Room Database (SQLite) dengan migrasi skema eksplisit
- **Laporan PDF:** Android Native `PdfDocument` + `Canvas` (grafik vektor A4 tajam tanpa library eksternal berat)
- **Notifikasi:** `AlarmManager` + `NotificationCompat` (`POST_NOTIFICATIONS`)
- **Ekspor Data:** Storage Access Framework (`CreateDocument` untuk PDF & CSV tanpa izin penyimpanan luas)
- **Gambar & Aset:** Coil

---

## 📁 Struktur Proyek Singkat

```text
├── app/src/main/java/com/example/
│   ├── data/                # Model data, Repository Firestore, Room Lokal & Migrator
│   ├── ui/
│   │   ├── auth/            # Layar masuk Google & Mode Lokal
│   │   ├── components/      # Grafik donat, batang, heatmap, kartu arus kas, sheet transaksi
│   │   ├── screens/         # Beranda, Riwayat, Tabungan, Evaluasi, Rencana 1 Tahun
│   │   └── theme/           # Palet warna Light/Dark, Tipografi, & preferensi tema
│   ├── util/                # Mesin evaluasi, Formatter Rupiah, Ekspor CSV & Generator PDF
│   └── MainActivity.kt      # Navigasi adaptif (Bottom Bar / Rail) & alur ekspor
├── firestore.rules          # Aturan keamanan Firestore berbasis kepemilikan pengguna
├── firestore.test.js        # Pengujian otomatis aturan keamanan Firestore
├── firebase-blueprint.json  # Skema koleksi database Firestore
├── docs/images/             # Aset gambar untuk README
├── LICENSE                  # Lisensi tertutup (All Rights Reserved)
└── NOTICE.md                # Pemberitahuan izin penggunaan bagi yang melakukan clone
```

---

## 🔐 Sebelum Melakukan `git clone` / Menjalankan

1. **Hubungi pemilik** di **[saidhafiz321@gmail.com](mailto:saidhafiz321@gmail.com)** untuk meminta izin penggunaan.
2. Setelah mendapat izin, Anda perlu menyiapkan proyek **Firebase** milik Anda sendiri (Firestore + Google Sign-In) dan menyesuaikan konfigurasi lokal proyek — kunci/konfigurasi pribadi milik pemilik tidak boleh disalahgunakan.
3. Disarankan untuk menjaga repositori ini dalam mode **Private** di GitHub apabila kode sumber bersifat pribadi.

---

## 📬 Kontak & Hak Cipta

Dibuat & dimiliki oleh **SakuTahun Owner**  
Email: **[saidhafiz321@gmail.com](mailto:saidhafiz321@gmail.com)**

© 2026 **SakuTahun**. Seluruh hak cipta dilindungi undang-undang (**All Rights Reserved**).
