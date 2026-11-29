# SmartHome Hub D02

Fondasi aplikasi web simulasi rumah pintar **SmartHome Hub D02** (Tugas UAS Pemrograman Berorientasi Objek / PBO), dibangun menggunakan arsitektur berlapis **Spring Boot** (`model`, `repository`, `service`, `controller`, `view`) dengan persistensi database **H2 berbasis file** dan antarmuka **Dark Indigo / Purple / Blue**.

---

## Teknologi yang Digunakan

- **Java 17** (target kompilasi bytecode `--release 17`, kompatibel dijalankan pada JDK 17–25)
- **Spring Boot 3.5.16** (`spring-boot-starter-web`, `spring-boot-starter-thymeleaf`, `spring-boot-starter-data-jpa`, `spring-boot-starter-validation`)
- **Maven Wrapper (`mvnw` / `mvnw.cmd`)** dengan Apache Maven 3.9.16
- **H2 Database** (mode file `./data/smarthome-db`)
- **HTML5, CSS3 (CSS Variables), JavaScript (Vanilla Fetch API)** dengan ikon SVG inline

---

## Struktur Proyek

```text
projek uas pbo/
├── .mvn/wrapper/                  # Konfigurasi Maven Wrapper
├── docs/
│   └── INTEGRATION_GUIDE.md       # Kontrak model, service, endpoint & catatan integrasi Alpa & Fais
├── src/
│   ├── main/
│   │   ├── java/com/smarthome/d02/
│   │   │   ├── config/            # DataSeeder (inisialisasi data awal)
│   │   │   ├── controller/        # DashboardController, RoomController, DeviceController, PlaceholderPageController
│   │   │   ├── dto/               # DTO form, respons API, dan ringkasan dashboard
│   │   │   ├── exception/         # ResourceNotFoundException, ValidationException, GlobalExceptionHandler
│   │   │   ├── model/             # 11 class domain sesuai UML
│   │   │   ├── repository/        # Spring Data JPA repositories
│   │   │   └── service/           # Kontrak interface + implementasi tahap 1 (service/impl)
│   │   └── resources/
│   │       ├── static/css/        # tokens.css, base.css, components.css
│   │       ├── static/js/         # app.js, devices.js
│   │       ├── templates/         # layout, icons, dashboard, rooms, devices, placeholder, error-page
│   │       └── application.properties
│   └── test/                      # Unit test OOP & integration test MockMvc
├── .gitignore
├── mvnw / mvnw.cmd
├── pom.xml
└── README.md
```

---

## Implementasi Konsep OOP (Sesuai Design Class Diagram)

| Konsep OOP | Implementasi di Kode |
|---|---|
| **Abstraction** | `SmartDevice` dideklarasikan sebagai `abstract class` dengan method abstrak `getPowerConsumption()`, `getDeviceType()`, `getDeviceTypeLabel()`, dan `getControlSummary()`. |
| **Inheritance** | `Lamp`, `AirConditioner`, `Fan`, dan `Television` mewarisi atribut dan perilaku dasar dari `SmartDevice` (`turnOn()`, `turnOff()`, `getStatus()`). |
| **Polymorphism** | `Room.getTotalPower()` dan `EnergyMonitor.calculateUsage(SmartDevice)` memanggil `device.getPowerConsumption()` tanpa bergantung pada tipe konkret subclass; setiap perangkat menghitung daya sesuai parameter masing-masing. |
| **Encapsulation** | Field domain bersifat `private` / `protected` dengan validasi batas di setter (`Lamp.setBrightness` 0–100, `AirConditioner.setTemperature` 16–30, `Fan.setSpeed` 1–3, `Television.setChannel` 1–999, `Room.setRoomName`). |
| **Composition** | `Room` memiliki komposisi 1..0..* ke `SmartDevice` dan 1..1 ke `EnvironmentCondition` (`CascadeType.ALL`, `orphanRemoval = true`). |
| **Aggregation** | `SmartDevice` memiliki relasi agregasi 1..0..* terhadap `Schedule`. |
| **Association** | `AutomationRule` berasosiasi dengan `Room` dan `SmartDevice` (`@ManyToMany`); `ActivityHistory` berasosiasi ke `SmartDevice` dan `AutomationRule`. |
| **Dependency** | `AutomationRule.evaluate(EnvironmentCondition)` membaca `EnvironmentCondition`; `EnergyMonitor` menghitung konsumsi daya dari `SmartDevice`. |

---

## Cara Menjalankan Aplikasi

Pastikan **JDK 17 atau lebih baru** sudah terpasang di sistem Anda. Tidak perlu menginstal Maven secara global karena proyek sudah menyertakan Maven Wrapper.

### Windows (PowerShell / CMD)
```powershell
.\mvnw.cmd spring-boot:run
```

### Linux / macOS
```bash
./mvnw spring-boot:run
```

Setelah server berjalan, buka browser:
- **Aplikasi Web:** `http://localhost:8080`
- **H2 Database Console:** `http://localhost:8080/h2-console`
  - JDBC URL: `jdbc:h2:file:./data/smarthome-db;AUTO_SERVER=TRUE;DB_CLOSE_DELAY=-1`
  - Username: `sa`
  - Password: *(kosongkan)*

### Menjalankan Pengujian Otomatis
```powershell
.\mvnw.cmd test
```

---

## Ruang Lingkup Tahap Pertama vs Tahap Berikutnya

### Selesai di Tahap Pertama (`feature/foundation`)
- Inisialisasi repository Git, struktur proyek, dan konfigurasi H2 persisten berbasis file.
- Seluruh 11 class domain UML + repository JPA.
- **Dashboard (`/`):** ringkasan perangkat aktif, rata-rata suhu ruangan, ringkasan listrik (Watt, kWh, estimasi biaya), kondisi tiap ruangan, dan aktivitas terbaru.
- **Manajemen Ruangan (`/rooms`):** tambah, ubah nama, dan hapus ruangan dengan validasi nama & konfirmasi dampak perangkat.
- **Kontrol Perangkat (`/devices`):** pilih ruangan, toggle ON/OFF, atur suhu AC (16–30 °C), kecerahan lampu (0–100%), kecepatan kipas (Level 1–3), dan channel TV (1–999) secara persisten.
- Pencatatan otomatis perubahan status dan pengaturan perangkat ke `ActivityHistoryService`.
- Data awal simulasi otomatis (`DataSeeder`) ketika database masih kosong.
- Fondasi UI Dark Indigo/Purple/Blue responsif desktop & ponsel serta halaman dasar untuk 5 menu tahap berikutnya.

### Tahap Kedua (Untuk Alpa & Fais)
Lihat panduan lengkap kontrak model, service, endpoint, dan pembagian modul pada [INTEGRATION_GUIDE.md](docs/INTEGRATION_GUIDE.md).
