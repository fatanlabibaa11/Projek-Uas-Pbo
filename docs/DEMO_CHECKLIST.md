# Checklist Kesiapan Demonstrasi UAS

## Persiapan

- [ ] JDK 25 aktif (`java -version`).
- [ ] `.\mvnw.cmd clean test` berhasil.
- [ ] Jalankan `.\mvnw.cmd spring-boot:run`, lalu buka `http://localhost:8080`.
- [ ] Pastikan database lokal berisi data contoh; jangan commit atau menghapus `data/`.
- [ ] Uji dashboard pada lebar desktop dan ponsel.

## Sembilan area fitur

- [ ] **Dashboard:** ringkasan ruangan, suhu, status, energi, biaya, grafik, aktivitas.
- [ ] **Ruangan:** tambah, ubah nama, hapus; pastikan validasi nama duplikat/kosong.
- [ ] **Perangkat:** kontrol lampu, AC, kipas, TV; cek perubahan status/parameter dan riwayat.
- [ ] **Jadwal:** buat dan uji jadwal ON/OFF, termasuk jendela lintas tengah malam.
- [ ] **Sensor:** ubah suhu, lux, keberadaan penghuni; amati respons aturan.
- [ ] **Otomatisasi:** buat aturan, aktif/nonaktifkan, uji pemicu, dan periksa aktivitas.
- [ ] **Hemat energi:** aktifkan; pastikan perangkat yang tidak diperlukan dimatikan dan sumber aktivitas tepat.
- [ ] **Monitoring listrik:** bandingkan Watt perangkat, interval ON, kWh, tarif, biaya, tren harian/mingguan, kontribusi.
- [ ] **Riwayat:** uji filter tanggal, ruangan, perangkat, sumber; periksa jadwal dan aksi otomatis.

## Persistensi dan UI

- [ ] Ubah perangkat, tarif, jadwal, aturan, dan sensor; refresh halaman dan pastikan nilainya tetap.
- [ ] Hentikan lalu mulai ulang aplikasi; pastikan database H2 lokal mempertahankan data, tarif, dan mode hemat energi.
- [ ] Uji empty state ketika tidak ada hasil/filter yang cocok.
- [ ] Uji error input tarif/parameter; pastikan pengguna menerima pesan yang jelas.
- [ ] Uji toggle, lampu, AC, kipas, sensor, grafik, dan alur otomatisasi pada status ON/OFF yang berbeda.
- [ ] Aktifkan `prefers-reduced-motion` di browser dan pastikan animasi dihentikan/dikurangi.
- [ ] Periksa layout desktop dan mobile, termasuk scroll tabel/filter.

## Target performa yang perlu dicatat saat demo

- [ ] Ukur waktu dashboard dari navigasi hingga konten siap; target < 3 detik.
- [ ] Ukur waktu dari kontrol/status dikirim sampai tampilan diperbarui; target < 2 detik.
- [ ] Catat browser, ukuran layar, dan hasil pengukuran. Target ini perlu diverifikasi pada mesin demo, bukan dianggap lulus dari unit test.

## Status otomatis

- [ ] Hasil `.\mvnw.cmd test`: ____________________
- [ ] Integrasi/persistensi H2: ____________________
- [ ] Desktop/mobile: ____________________
- [ ] Dashboard < 3 detik: ____________________
- [ ] Pembaruan status < 2 detik: ____________________
- [ ] Temuan dan tindak lanjut: ____________________
