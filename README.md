# Sistem Pengelolaan Seminar

Aplikasi desktop Java Swing untuk pengelolaan seminar Universitas Hasyim Asy'ari.
Aplikasi memiliki dua peran:

- **Admin**: Dashboard, Data Seminar, Kelola Peserta & Kehadiran, Kelola Sertifikat, dan Laporan.
- **Mahasiswa**: melihat seminar dan riwayat keikutsertaan.

Data aplikasi disimpan di database MySQL `db_seminar` melalui JDBC
(`src/main/java/id/ac/unhasy/seminar/data/KoneksiDB.java`).

## Persyaratan

- JDK 17 atau lebih baru
- Apache Maven 3.8 atau lebih baru
- XAMPP (MySQL/MariaDB) yang berjalan di port 3306

Driver MySQL (`mysql-connector-j`) dan PDFBox diunduh otomatis oleh Maven dari `pom.xml`,
jadi tidak perlu menambahkan file `.jar` secara manual.

## Struktur folder

Project ini memakai struktur standar Maven. Kode Java ada di
`src/main/java/id/ac/unhasy/seminar/`, dikelompokkan per package:

| Folder | Isi |
|---|---|
| `app/` | Jendela utama: `LoginFrame`, `MainFrame` (Admin), `StudentHomeFrame` (Mahasiswa) |
| `data/` | Koneksi dan akses database: `KoneksiDB`, `TesKoneksi`, dan class `MySql...Repository` |
| `model/` | Class data: `Seminar`, `Participant`, `UserAccount`, `CertificateRecord`, dll. |
| `service/` | Logika aplikasi: login, penerbitan sertifikat, laporan, PDF |
| `ui/admin/` | Panel halaman Admin: Dashboard, Seminar, Peserta, Sertifikat, Laporan |
| `ui/common/` | Komponen tampilan yang dipakai bersama |

File lain:

- `src/main/resources/seminar-posters/`: poster seminar bawaan
- `src/test/java/`: unit test
- `gambar/`: logo dan gambar tampilan aplikasi
- `db_seminar.sql`: struktur database MySQL
- `pom.xml`: daftar library dan pengaturan build Maven

## Menyiapkan database

1. Jalankan Apache dan MySQL dari XAMPP Control Panel.
2. Buka `http://localhost/phpmyadmin`, lalu pilih tab **Impor**.
3. Pilih file `db_seminar.sql` dari folder project ini, lalu klik **Impor**.
   Database `db_seminar` beserta 6 tabelnya akan dibuat otomatis.

Pengaturan koneksi ada di `KoneksiDB.java`:

```
URL  : jdbc:mysql://localhost:3306/db_seminar
USER : root
PASS : (kosong, bawaan XAMPP)
```

Sesuaikan jika port atau password MySQL di komputer kamu berbeda.

Untuk mengecek koneksi, jalankan class `TesKoneksi.java`. Jika berhasil, akan muncul
`BERHASIL tersambung ke: db_seminar`.

## Menjalankan aplikasi

Dari direktori proyek:

```powershell
mvn clean package
java -jar target/sistem-pengelolaan-seminar-1.0.0.jar
```

Saat pertama kali dijalankan dengan tabel kosong, aplikasi otomatis mengisi data dummy
(7 seminar dan 12 peserta) ke database.

## Struktur database

| Tabel | Isi |
|---|---|
| `seminar` | Data seminar |
| `participant` | Identitas peserta |
| `registration` | Pendaftaran peserta ke seminar dan status kehadiran |
| `user_account` | Akun login Admin dan Mahasiswa |
| `certificate` | Sertifikat yang sudah diterbitkan |
| `certificate_template` | Desain template sertifikat per seminar |

## Kelola Sertifikat

Sertifikat diterbitkan sebagai PDF untuk peserta berstatus Hadir pada seminar berstatus Selesai.
File PDF dan gambar template disimpan di `%APPDATA%\SistemPengelolaanSeminar\files` pada Windows,
sedangkan nomor sertifikat dan pengaturan template disimpan di database.
Template bawaan tersedia jika Admin belum mengunggah desain sendiri.
