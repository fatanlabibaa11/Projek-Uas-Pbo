# Instalasi dan Menjalankan SmartHome Hub D02

## Prasyarat

- JDK 25 LTS terpasang dan tersedia pada `PATH`.
- Windows PowerShell.
- Browser modern.
- Koneksi internet saat pertama kali Maven Wrapper perlu mengunduh distribusi Maven atau dependensi.

Pastikan versi Java:

```powershell
java -version
```

Output harus menunjukkan Java 25.

## Menyiapkan proyek

Buka PowerShell pada direktori `Projek-Uas-Pbo`. Gunakan Maven Wrapper agar versi Maven sesuai konfigurasi proyek:

```powershell
.\mvnw.cmd clean test
```

## Menjalankan aplikasi

```powershell
.\mvnw.cmd spring-boot:run
```

Kemudian kunjungi `http://localhost:8080`. Hentikan proses dengan `Ctrl+C`.

## Database lokal dan konfigurasi

- Database H2 tersimpan di `data/smarthome-db`.
- Data ruangan, perangkat, aktivitas, tarif, jadwal, dan aturan tetap ada setelah halaman di-refresh atau aplikasi dimulai ulang.
- Jangan menghapus/commit file `data/*.mv.db` atau `data/*.trace.db`.
- Tarif bawaan dapat diubah pada properti `smarthome.energy.tariff-per-kwh` di `src/main/resources/application.properties`.
- Tarif yang disimpan dari UI akan tersimpan di database lokal dan menggantikan nilai default tersebut.
- Port default aplikasi adalah `8080`.

## Validasi sebelum demo

```powershell
.\mvnw.cmd test
```

Ikuti checklist di [DEMO_CHECKLIST.md](DEMO_CHECKLIST.md). Pengujian integrasi memakai database in-memory; data demo lokal tidak diubah oleh rangkaian tersebut.
