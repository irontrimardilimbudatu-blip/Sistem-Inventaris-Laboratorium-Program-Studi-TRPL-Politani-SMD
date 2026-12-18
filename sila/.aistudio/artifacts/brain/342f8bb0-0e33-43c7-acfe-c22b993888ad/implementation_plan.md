# Aplikasi Peminjaman Alat dan Bahan Laboratorium TRPL

Aplikasi Android berbahasa Indonesia penuh untuk mengelola siklus hidup peminjaman alat dan penggunaan bahan praktikum di Laboratorium Teknologi Rekayasa Perangkat Lunak (TRPL). Aplikasi mendukung alur kerja lengkap empat aktor (Mahasiswa, Dosen, Laboran, Admin) dengan katalog awal berisi seluruh 51 item dari daftar bahan praktek TRPL, penyimpanan lokal berbasis Room, serta fitur cetak laporan periode oleh Admin.

## User Review & Critical Decisions

> [!IMPORTANT] Seluruh keputusan inti berikut telah dikonfirmasi pada tahap klarifikasi awal dan menjadi acuan arsitektur aplikasi.

- **Bahasa Antarmuka**: Bahasa Indonesia penuh di seluruh layar, label status, formulir, dan laporan cetak sesuai alur Laboratorium TRPL.
- **Autentikasi & Penyimpanan Data**: Login `username` dan `password` secara lokal dengan akun demo siap uji untuk 4 peran (Mahasiswa, Dosen, Laboran, Admin), didukung basis data lokal **Room** agar seluruh transaksi tersimpan persisten di perangkat.
- **Data Katalog Awal**: Seluruh **51 item** dari dokumen *Checklist Pengantaran Bahan Praktek TRPL* dimuat otomatis saat aplikasi pertama kali dijalankan dan diklasifikasikan ke kategori **Alat** (wajib kembali) dan **Bahan** (habis pakai).
- **Tema & Identitas Visual**: Palet **Biru Laboratorium Modern & Teal** yang bersih, profesional, dan berorientasi keterbacaan tinggi.

## 1. Overview & Core Concept

- **What It Does**: Mendigitalisasi proses peminjaman inventaris laboratorium dari pengajuan oleh Mahasiswa/Dosen, verifikasi ketersediaan dan pencatatan pengambilan oleh Laboran, percabangan otomatis antara pengembalian fisik Alat (Baik/Rusak/Hilang) dan pengurangan stok otomatis untuk Bahan habis pakai, hingga pencatatan riwayat dan pencetakan laporan oleh Admin.
- **Target Audience / Persona**:
  - **Mahasiswa & Dosen (Peminjam)**: Mencari alat/bahan, memeriksa stok dan kondisi, mengajukan peminjaman, serta memantau status pengajuan hingga pengembalian.
  - **Laboran**: Memverifikasi kelayakan dan stok pengajuan (Setujui/Tolak dengan alasan), mencatat pengambilan fisik di lab, dan memeriksa kondisi alat saat dikembalikan.
  - **Admin**: Mengawasi keseluruhan data alat/bahan, melihat 6 jenis riwayat & laporan berdasarkan periode, dan mencetak laporan ke PDF/printer Android.
- **Key Value**: Menghilangkan pencatatan manual yang rawan selisih stok dengan memisahkan perilaku stok *Alat* (dikembalikan & dicek kondisinya) dan *Bahan* (habis pakai, stok otomatis berkurang) secara akurat dalam satu alur terpadu.

## 2. User Experience & Visual Design

- **Key User Flows**:
  1. **Login**: Pengguna memasukkan `username` dan `password` (tersedia tombol isi cepat akun demo Mahasiswa, Dosen, Laboran, dan Admin agar pengujian lintas peran langsung berjalan mulus).
  2. **Dashboard**: Menampilkan ringkasan metrik sesuai peran, banner laboratorium TRPL, serta 6 menu utama: *Data Alat*, *Data Bahan*, *Peminjaman*, *Pengembalian*, *Riwayat*, dan *Laporan*.
  3. **Eksplorasi & Detail Item**: Pencarian cepat dan filter ketersediaan pada *Data Alat* / *Data Bahan*. Kartu detail menampilkan nama, spesifikasi teknis, stok tersedia/total, satuan, kondisi, serta tombol langsung *Ajukan Peminjaman*.
  4. **Pengajuan Peminjaman**: Formulir pengisian item, jumlah pinjam, tanggal pinjam, tanggal kembali (otomatis diwajibkan untuk *Alat*, diganti keterangan *Habis Pakai — Tidak Perlu Kembali* untuk *Bahan*), dan keperluan penggunaan.
  5. **Verifikasi & Transaksi Fisik (Laboran)**:
     - Jika stok tidak mencukupi atau tidak layak → **Tolak** disertai alasan penolakan (alur selesai).
     - Jika tersedia → **Setujui** → saat peminjam datang ke lab, Laboran menekan **Catat Pengambilan**.
     - **Cabang Bahan**: Stok langsung berkurang permanen dan transaksi langsung berstatus *Selesai*.
     - **Cabang Alat**: Status menjadi *Digunakan*; saat dikembalikan, Laboran melakukan inspeksi kondisi (*Baik* → stok tersedia kembali; *Rusak* → catat kerusakan & kurangi stok baik; *Hilang* → catat kehilangan & kurangi stok).
  6. **Riwayat & Laporan (Admin)**: Tampilan terstruktur untuk riwayat peminjaman, pengembalian, stok terkini, catatan rusak/hilang, penggunaan bahan, filter rentang tanggal/periode, serta tombol **Cetak / Simpan PDF**.

- **Visual Identity & Theme**:
  - *Aesthetic Direction*: **Clean Academic Tech Lab** — presisi teknis, hierarki kartu yang tegas, dan badge status berkode warna yang mudah dipindai seketika.
  - *Color Palette & Mood*:
    - Primary: Deep Lab Blue (`#1565C0`) dan Accent Teal (`#00897B`) untuk identitas TRPL.
    - Surface & Background: Crisp Ice White (`#F5F8FC`) dan Elevated White (`#FFFFFF`) dengan kontras tinggi.
    - Semantic Status Tokens: Menunggu (`#D97706`), Disetujui (`#16A34A`), Digunakan (`#0284C7`), Selesai/Baik (`#0F766E`), Ditolak/Hilang (`#DC2626`), Rusak (`#EA580C`).
  - *Typography & Hierarchy*: Bundling lokal Google Fonts (`Plus Jakarta Sans` untuk judul & navigasi, `Inter` untuk isi & spesifikasi, `JetBrains Mono` untuk jumlah stok, tanggal, dan kode transaksi).
  - *Component Styling & Layout*: Material 3 `Scaffold`, `NavigationBar` / `NavigationRail` adaptif untuk layar tablet/lipat, kartu statistik 2-kolom dengan aksen ikon, filter chip horizontal, dan bottom sheet detail item.

- **Interactive Feedback & Motion**: Transisi antar tab yang halus (`AnimatedContent`), validasi formulir real-time (pencegahan jumlah pinjam melebihi stok tersedia), dialog konfirmasi untuk penolakan/kerusakan/kehilangan, serta `Snackbar` umpan balik pada setiap perubahan status transaksi.

## 3. Key Product Decisions & Trade-Offs

- **Pemodelan Cabang Alat vs Bahan pada Entitas Transaksi**:
  - *Chosen Approach*: Satu entitas transaksi peminjaman dengan tipe item eksplisit (`ALAT` vs `BAHAN`) dan mesin status yang bercabang otomatis setelah tahap pengambilan dicatat oleh Laboran.
  - *Why*: Menjaga konsistensi riwayat lintas kategori sehingga Admin dapat memfilter seluruh aktivitas dalam satu laporan periode maupun laporan spesifik penggunaan bahan/kerusakan alat.
  - *Alternatives Considered*: Memisahkan tabel transaksi alat dan bahan secara terpisah, yang justru menyulitkan pelaporan gabungan dan pencarian riwayat peminjam.

- **Basis Data Lokal Room dengan Akun Demo 4 Peran**:
  - *Chosen Approach*: Menggunakan Room Database (KSP) dengan *pre-seed* 51 item katalog TRPL dan 4 akun peran bawaan, plus manajemen stok transaksional.
  - *Why*: Memenuhi kebutuhan login `username`/`password` offline secara instan di satu perangkat sehingga alur lengkap dari Mahasiswa hingga cetak laporan Admin dapat diuji langsung tanpa konfigurasi server eksternal.
  - *Alternatives Considered*: Autentikasi cloud dan Firestore, yang memerlukan login Google eksternal dan tidak sesuai dengan permintaan alur login username-password lokal.

- **Cetak Laporan Native Android (`PrintManager` + `PdfDocument`)**:
  - *Chosen Approach*: Menghasilkan dokumen PDF terformat rapi berisi kop Laboratorium TRPL, periode laporan, ringkasan stok/kondisi, dan tabel transaksi menggunakan `PdfDocument` serta dialog cetak bawaan Android.
  - *Why*: Bekerja luring tanpa library pihak ketiga tambahan dan mendukung pencetakan langsung maupun ekspor "Simpan sebagai PDF".

## 4. Technical Architecture & Data Strategy *(Technical Reference)*

- **Architecture & Component Diagram**:

```text
┌──────────────────────────────────────────────────────────────────────┐
│                        UI Layer (Jetpack Compose)                    │
│  ┌───────────┐  ┌────────────┐  ┌───────────────┐  ┌──────────────┐  │
│  │LoginScreen│  │Dashboard & │  │Katalog Detail │  │Verifikasi &  │  │
│  │(4 Roles)  │  │6 Menu Grid │  │& Form Pinjam  │  │Pengembalian  │  │
│  └─────┬─────┘  └─────┬──────┘  └───────┬───────┘  └──────┬───────┘  │
│        └──────────────┴────────┬────────┴─────────────────┘          │
│                                ▼                                     │
│                    ┌───────────────────────┐                         │
│                    │  Riwayat & Laporan    │                         │
│                    │  (+ PdfPrintHelper)   │                         │
│                    └───────────┬───────────┘                         │
└────────────────────────────────┼─────────────────────────────────────┘
                                 ▼
┌──────────────────────────────────────────────────────────────────────┐
│                      State & ViewModel Layer                         │
│   AuthViewModel  │  InventoryViewModel  │  LoanWorkflowViewModel     │
│                     ReportViewModel                                  │
└────────────────────────────────┬─────────────────────────────────────┘
                                 ▼
┌──────────────────────────────────────────────────────────────────────┐
│                   Repository & Persistence Layer                     │
│  ┌──────────────────────┐        ┌────────────────────────────────┐  │
│  │   LabRepository      │◄──────►│  Room Database (KSP)           │  │
│  │  (Atomic Stock Ops)  │        │  • UserEntity (4 Peran)        │  │
│  └──────────────────────┘        │  • LabItemEntity (51 Item TRPL)│  │
│                                  │  • LoanRequestEntity (Siklus)  │  │
│                                  │  • ConditionLogEntity (Rusak/  │  │
│                                  │    Hilang/Penggunaan Bahan)    │  │
│                                  └────────────────────────────────┘  │
└──────────────────────────────────────────────────────────────────────┘
```

- **Data Model & State**:
  - **UserEntity**: `id`, `username`, `password`, `fullName`, `identityNumber` (NIM/NIP), `role` (`MAHASISWA`, `DOSEN`, `LABORAN`, `ADMIN`).
  - **LabItemEntity**: `id`, `code`, `name`, `specification`, `category` (`ALAT` / `BAHAN`), `unit` (`Unit` / `Buah`), `totalStock`, `availableStock`, `damagedCount`, `lostCount`.
  - **LoanTransactionEntity**: `id`, `transactionCode`, `itemId`, `itemName`, `itemCategory`, `borrowerId`, `borrowerName`, `borrowerRole`, `quantity`, `borrowDateMillis`, `expectedReturnDateMillis`, `actualReturnDateMillis`, `purpose`, `status` (`MENUNGGU_VERIFIKASI`, `DITOLAK`, `DISETUJUI`, `DIGUNAKAN`, `SELESAI`), `rejectionReason`, `verifiedBy`, `pickedUpBy`, `returnCondition` (`BAIK`, `RUSAK`, `HILANG`, `HABIS_PAKAI`), `conditionNote`, `createdAtMillis`.

- **Interactive Component & State Mapping**:
  - **Login**: Memvalidasi `username` dan `password` terhadap `UserEntity` di Room; menyimpan sesi pengguna aktif di `StateFlow` dan mengarahkan ke `Dashboard`.
  - **Katalog (Alat/Bahan) & Pengajuan**: Mencari/memfilter `LabItemEntity` secara reaktif melalui `Flow`; saat form dikirim, memvalidasi `quantity in 1..availableStock`, tanggal pinjam/kembali, dan keperluan lalu menyisipkan `LoanTransactionEntity` berstatus `MENUNGGU_VERIFIKASI`.
  - **Verifikasi & Pengambilan (Laboran)**:
    - *Tolak*: Wajib mengisi `rejectionReason`, status berubah ke `DITOLAK`.
    - *Setujui*: Mengecek ketersediaan stok terkini dan mengubah status menjadi `DISETUJUI`.
    - *Catat Pengambilan*: Jika `BAHAN`, `availableStock` dan `totalStock` langsung berkurang permanen dan status menjadi `SELESAI` (`HABIS_PAKAI`). Jika `ALAT`, `availableStock` berkurang sementara dan status menjadi `DIGUNAKAN`.
  - **Pengembalian Alat (Laboran)**: Pada transaksi `ALAT` berstatus `DIGUNAKAN`, pilihan inspeksi mengubah status ke `SELESAI` dan memperbarui stok secara atomik (`BAIK` → kembalikan ke `availableStock`; `RUSAK` → tambah `damagedCount`; `HILANG` → tambah `lostCount`) beserta catatan kondisi.
  - **Laporan & Cetak (Admin)**: Mengagregasi transaksi dan stok sesuai periode tanggal yang dipilih ke 6 kategori laporan dan mengekspor dokumen A4 siap cetak melalui `PrintManager`.
