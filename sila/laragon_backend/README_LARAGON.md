# Backend Database Laragon — LabTRPL

Folder ini berisi skema database MySQL dan REST API PHP siap pakai untuk dijalankan di **Laragon**.

## Langkah Pemasangan di Laragon (Windows)

1. **Salin folder backend ke folder web Laragon**:
   - Salin seluruh isi folder `laragon_backend` ke `C:\laragon\www\labtrpl\`.
2. **Jalankan Laragon**:
   - Buka Laragon dan klik **Start All** (pastikan Apache & MySQL aktif).
3. **Impor Database MySQL**:
   - Buka **Database** (HeidiSQL atau `http://localhost/phpmyadmin`).
   - Impor file `database_lab_trpl.sql` — skema `db_lab_trpl` (`users`, `lab_items`, `loan_transactions`) beserta seluruh **51 item katalog TRPL** akan otomatis dibuat (termasuk dukungan login kampus di `api/auth_campus.php` dan login Google di `api/auth_google.php`).
4. **Hubungkan dari Aplikasi Android**:
   - Pada aplikasi **LabTRPL**, buka pengaturan **Database MySQL Laragon** di halaman Login atau di Dashboard.
   - **Emulator Android**: Gunakan `http://10.0.2.2/labtrpl/api/`
   - **HP Android Fisik (Wi-Fi yang sama dengan PC)**: Cek IPv4 PC (misal `192.168.1.15`), lalu masukkan `http://192.168.1.15/labtrpl/api/`
   - Tekan **Simpan & Tes**.
