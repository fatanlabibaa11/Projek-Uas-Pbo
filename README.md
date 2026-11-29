# SmartHome Hub D02

SmartHome Hub D02 adalah aplikasi simulasi rumah pintar untuk UAS PBO. Aplikasi menggunakan arsitektur berlapis Spring Boot yang sudah ada (`model`, `repository`, `service`, `controller`, `view`), database H2 lokal, dan UI responsif bertema Dark Indigo / Purple / Blue.

## Prasyarat

- JDK 25 LTS
- Windows PowerShell (contoh perintah di bawah memakai Maven Wrapper Windows)
- Browser modern

Versi Java 25 adalah target kompilasi dan runtime. Maven Wrapper mengunduh versi Maven yang dipatok proyek saat pertama kali dijalankan.

## Instalasi dan menjalankan

1. Pastikan JDK 25 aktif:

   ```powershell
   java -version
   ```

2. Dari folder proyek, jalankan pengujian dan kompilasi:

   ```powershell
   .\mvnw.cmd clean test
   ```

3. Jalankan aplikasi:

   ```powershell
   .\mvnw.cmd spring-boot:run
   ```

4. Buka `http://localhost:8080`.

Database H2 memakai file `data/smarthome-db` dan dipertahankan setelah refresh maupun restart. Folder database lokal tidak boleh dimasukkan ke commit. Tarif awal dapat diatur lewat `smarthome.energy.tariff-per-kwh` di `src/main/resources/application.properties`; perubahan dari halaman Monitoring listrik disimpan ke database dan mengungguli tarif awal.

Panduan setup lebih lengkap ada di [docs/INSTALLATION.md](docs/INSTALLATION.md).

## Fitur utama

1. Dashboard dengan status ruangan/perangkat, konsumsi listrik harian, dan aktivitas terbaru.
2. Manajemen ruangan dan kontrol perangkat (manual, parameter, status persisten).
3. Jadwal perangkat harian dan lintas tengah malam.
4. Simulasi sensor suhu, cahaya, dan keberadaan penghuni.
5. Aturan otomatisasi dan mode hemat energi, termasuk prioritas mode hemat energi.
6. Monitoring energi harian/mingguan, daya dalam Watt, energi dalam kWh, biaya, dan kontribusi per perangkat.
7. Riwayat aktivitas dengan filter tanggal, ruangan, perangkat, dan jenis sumber.
8. Animasi status perangkat, sensor, grafik, alur otomasi, transisi, serta loading; animasi mengikuti data aplikasi.
9. UI responsif dengan empty state, pesan validasi, notifikasi sukses/gagal, dan dukungan `prefers-reduced-motion`.

Penjelasan perilaku, perhitungan, keterbatasan telemetri, dan alur fitur tersedia di [docs/FEATURES.md](docs/FEATURES.md). Daftar kesiapan demo ada di [docs/DEMO_CHECKLIST.md](docs/DEMO_CHECKLIST.md).

## Perhitungan energi

- Daya sesaat dihitung dalam Watt menggunakan `SmartDevice.getPowerConsumption()`, termasuk status ON/OFF dan parameter subclass.
- Energi historis dihitung sebagai `Watt × durasi jam ÷ 1000 = kWh`, dari snapshot status/daya yang dicatat pada aktivitas perangkat.
- Biaya dihitung sebagai `kWh × tarif Rupiah/kWh`, dibulatkan ke Rupiah terdekat.
- Grafik menggunakan aktivitas yang terekam. Konsumsi sebelum aplikasi mulai mencatat snapshot energi tidak direka ulang.
- Kartu estimasi pada ringkasan lama menggunakan durasi simulasi `smarthome.energy.assumed-daily-hours`; halaman monitoring menampilkan konsumsi historis yang benar-benar terekam.

## Pengujian

```powershell
.\mvnw.cmd test
```

Pengujian integrasi menggunakan H2 in-memory terpisah dari database lokal. Cakupan termasuk rendering halaman, API kontrol perangkat, validasi, penyimpanan riwayat, dan perhitungan energi berbasis durasi. Checklist tes manual UAS tercantum di [docs/DEMO_CHECKLIST.md](docs/DEMO_CHECKLIST.md).

## Konsep OOP

| Konsep | Implementasi |
|---|---|
| Abstraction | `SmartDevice` abstrak dengan kontrak daya dan informasi tipe |
| Inheritance | `Lamp`, `AirConditioner`, `Fan`, `Television` |
| Polymorphism | Daya perangkat dihitung melalui implementasi subclass |
| Encapsulation | Validasi nilai domain pada setter |
| Composition | `Room` memiliki perangkat dan kondisi lingkungan |
| Aggregation | Perangkat memiliki jadwal |
| Association | Aturan otomatisasi, perangkat, dan catatan aktivitas |
| Dependency | Aturan memakai kondisi sensor; monitoring memakai daya perangkat |

## Struktur

- `src/main/java`: domain, repository, service, controller
- `src/main/resources/templates`: halaman Thymeleaf
- `src/main/resources/static`: CSS dan JavaScript
- `src/test`: uji domain dan integrasi
- `docs`: panduan integrasi, fitur, instalasi, dan demo

Lihat [docs/INTEGRATION_GUIDE.md](docs/INTEGRATION_GUIDE.md) untuk kontrak integrasi tim yang sudah diperbarui.
