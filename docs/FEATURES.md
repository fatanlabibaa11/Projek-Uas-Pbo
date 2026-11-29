# Fitur SmartHome Hub D02

## Dashboard dan perangkat

- Dashboard merangkum ruangan, perangkat aktif, suhu, Watt aktif, kWh harian yang tercatat, biaya, grafik per jam, dan aktivitas terbaru.
- Kontrol perangkat mendukung ON/OFF dan parameter lampu, AC, kipas, serta TV. Perubahan disimpan ke H2 dan dicatat dengan sumber MANUAL.
- Jadwal mendukung aksi ON/OFF harian dan lintas tengah malam; perubahan perangkat dicatat sebagai SCHEDULE.
- Simulasi sensor memperbarui suhu, lux, dan keberadaan orang, lalu langsung mengevaluasi aturan otomatisasi.
- Perubahan hasil aturan dicatat sebagai AUTOMATION. Mode hemat energi memprioritaskan pemadaman perangkat yang tidak diperlukan dan mencatat ENERGY_SAVING.

## Monitoring listrik

Halaman `/energy` menampilkan tren harian per jam atau mingguan per hari, daya aktif per perangkat, energi historis, biaya perkiraan, dan kontribusi tiap perangkat.

1. Model domain menghasilkan daya perangkat dalam Watt dan mengembalikan nol saat perangkat mati.
2. Setiap aktivitas perangkat menyimpan snapshot status dan daya efektif saat itu. Snapshot dapat terbentuk dari aksi manual, jadwal, otomatisasi, atau hemat energi.
3. Perangkat aktif dihitung untuk interval antara dua snapshot status/daya. Energi setiap segmen adalah `daya Watt × durasi jam ÷ 1000`.
4. Segmen dijumlahkan ke jam/hari yang sesuai. Biaya memakai `kWh × tarif Rupiah/kWh`.
5. Tarif dapat diubah di halaman Monitoring listrik. Nilainya persisten dalam tabel pengaturan H2; properti aplikasi menjadi nilai awal.

Catatan: histori lama yang dibuat sebelum snapshot status/daya tersedia tidak dapat memberikan durasi yang akurat. Aplikasi tidak mengarang penggunaan masa lalu; pengukuran dimulai dari snapshot yang tersedia.

## Riwayat aktivitas

Halaman `/history` mengurutkan aktivitas terbaru dan menyediakan filter:

- rentang tanggal inklusif;
- ruangan dan perangkat;
- jenis MANUAL, SCHEDULE, AUTOMATION, ENERGY_SAVING, atau SYSTEM.

Snapshot nama/ID membantu mempertahankan konteks riwayat saat perangkat atau ruangan dihapus.

## Animasi dan aksesibilitas

- Lampu menyala dengan glow yang dipengaruhi brightness aktual.
- Indikator lingkaran AC mengikuti suhu target; animasi kipas mengikuti level kecepatan dan hanya berjalan saat perangkat ON.
- Sensor berdenyut saat simulasi dikirim; alur sensor → aturan → perangkat berjalan selama evaluasi dan menunjukkan hasil bila perangkat berubah.
- Grafik menggunakan transisi batang; toggle menggunakan transisi CSS yang sudah ada.
- Kontrol yang menunggu request menampilkan sheen loading dan `aria-busy`.
- Konten halaman memakai transisi ringan. Semua animasi non-esensial dinonaktifkan/diringankan untuk `prefers-reduced-motion`.

Tidak ada referensi `Preview_Animasi_SmartHome_D02.html` atau diagram UML terpisah di direktori proyek yang diberikan; gaya mengikuti tokens dan kontrak pada dokumen integrasi yang tersedia.
