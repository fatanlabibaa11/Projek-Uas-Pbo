# Panduan Integrasi SmartHome Hub D02 (Untuk Alpa & Fais)

Dokumen ini menjelaskan kontrak **model**, **repository**, **service**, **endpoint**, serta **komponen UI** yang sudah tersedia di branch `feature/foundation` agar pengembangan tahap berikutnya dapat berjalan paralel tanpa bentrok.

---

## 1. Kontrak Model & Repository yang Sudah Tersedia

| Model | Tabel Database | Repository | Catatan Penting |
|---|---|---|---|
| `Room` | `rooms` | `RoomRepository` | Gunakan `findAllWithDetails()` atau `findByIdWithDetails(id)` untuk menghindari `LazyInitializationException` karena `spring.jpa.open-in-view=false`. |
| `EnvironmentCondition` | `environment_conditions` | `EnvironmentConditionRepository` | Komposisi 1..1 dari `Room`. Memiliki `temperature`, `lightIntensity`, `personPresent`, dan `isDark()`. |
| `SmartDevice` (`Lamp`, `AirConditioner`, `Fan`, `Television`) | `smart_devices` | `SmartDeviceRepository` | Strategi `SINGLE_TABLE` dengan kolom diskriminator `device_type`. Gunakan `Hibernate.unproxy(device)` bila perlu mengecek `instanceof` subclass. |
| `Schedule` | `schedules` | `ScheduleRepository` | Mendukung jadwal lintas tengah malam via `Schedule.execute(LocalTime)`. |
| `AutomationRule` | `automation_rules` | `AutomationRuleRepository` | Mendukung `evaluate(EnvironmentCondition)` dan `runAction()` dengan asosiasi ke `Room` dan `targetDevices`. |
| `ActivityHistory` | `activity_histories` | `ActivityHistoryRepository` | Simpan `roomNameSnapshot` agar riwayat tetap terbaca meskipun ruangan/perangkat dihapus. |
| `EnergyMonitor` | *(Domain non-entity)* | — | Menyediakan `calculateUsage(SmartDevice)`, `calculateUsageKwh(SmartDevice, double)`, `estimateCost(...)`, dan `applyEnergySaving(List<SmartDevice>)`. |

---

## 2. Kontrak Service & Endpoint Tahap Pertama

### Layanan Aktif (Siap Dipakai Langsung)
- **`RoomService`** (`RoomServiceImpl`): `getAllRooms()`, `getRoomById(id)`, `createRoom(form)`, `updateRoom(id, form)`, `deleteRoom(id)`.
- **`DeviceService`** (`DeviceServiceImpl`): `getDevicesByRoom(roomId)`, `getDeviceById(deviceId)`, `setDevicePower(deviceId, turnOn)`, `updateDeviceSettings(deviceId, request)`.
- **`ActivityHistoryService`** (`ActivityHistoryServiceImpl`):
  - `recordDeviceActivity(activityType, description, device)` — gunakan tipe `"MANUAL"`, `"SCHEDULE"`, `"AUTOMATION"`, atau `"ENERGY_SAVING"`.
  - `recordAutomationActivity(description, device, rule)`
  - `recordSystemActivity(activityType, description, roomName)`
  - `getRecentActivities(limit)` & `getAllActivities()`
- **`EnergyService`** (`EnergyServiceImpl`): `getEnergySummary()`, `calculateDevicePower(deviceId)`, `getTariffPerKwh()`.
- **`DashboardService`** (`DashboardServiceImpl`): `getDashboardSummary()`.

### Endpoint Aktif
- **MVC Halaman:**
  - `GET /` atau `GET /dashboard` → `dashboard.html`
  - `GET /rooms` → `rooms.html`
  - `POST /rooms`, `POST /rooms/{id}/edit`, `POST /rooms/{id}/delete`
  - `GET /devices` (`?roomId={id}`) → `devices.html`
  - Placeholder Tahap 2: `GET /schedules`, `GET /sensors`, `GET /automation`, `GET /energy`, `GET /history`
- **REST API Perangkat:**
  - `GET /api/devices?roomId={roomId}` → `List<DeviceResponseDto>`
  - `GET /api/devices/{id}` → `DeviceResponseDto`
  - `POST /api/devices/{id}/power` (body: `{"status": true|false}`) → `DeviceResponseDto`
  - `PATCH /api/devices/{id}/settings` (body sesuai tipe: `{"temperature": 24}`, `{"brightness": 80}`, `{"speed": 2}`, atau `{"channel": 7}`) → `DeviceResponseDto`

---

## 3. Catatan Integrasi untuk Alpa (Penjadwalan, Simulasi Sensor, Otomatisasi & Hemat Energi)

Alpa bertanggung jawab atas modul **KF-04 (Jadwal)**, **KF-05 (Simulasi Sensor)**, dan **KF-06 (Otomatisasi & Mode Hemat Energi)**:

1. **Implementasikan interface kontrak yang sudah dibuat di `com.smarthome.d02.service`:**
   - `ScheduleService` → buat `ScheduleServiceImpl` di `service/impl/`.
   - `SensorSimulationService` → buat `SensorSimulationServiceImpl` di `service/impl/`.
   - `AutomationService` → buat `AutomationServiceImpl` di `service/impl/`.
2. **Alur Simulasi Sensor + Otomatisasi (Sequence Diagram 2 & Activity Diagram 2):**
   - Pada `SensorSimulationServiceImpl.updateEnvironmentCondition(...)`, ubah nilai `EnvironmentCondition` melalui setter domain (`setTemperature`, `setLightIntensity`, `setPersonPresent`) lalu simpan.
   - Langsung panggil `automationService.evaluateRulesForRoom(roomId)`.
   - Di dalam `evaluateRulesForRoom`, ambil aturan aktif via `AutomationRuleRepository`, evaluasi memakai `rule.evaluate(env)`, jalankan `rule.runAction()`, simpan perangkat yang berubah ke `SmartDeviceRepository`, dan catat ke `activityHistoryService.recordAutomationActivity(...)`.
   - Bila mode hemat energi aktif, jalankan `new EnergyMonitor(energyService.getTariffPerKwh()).applyEnergySaving(devices)` dan catat perangkat yang dimatikan dengan `activityType = "ENERGY_SAVING"`.
3. **Alur Penjadwalan (Sequence Diagram 3):**
   - Gunakan `Schedule.createSchedule(device, onTime, offTime)` dan `Schedule.execute(LocalTime.now())`.
   - Aktifkan `@EnableScheduling` pada class konfigurasi terpisah atau di `SmartHomeApplication` jika ingin menjalankan `executeDueSchedules` secara periodik.
   - Catat perubahan perangkat dari jadwal melalui `activityHistoryService.recordDeviceActivity("SCHEDULE", ..., device)`.
4. **Mengganti Halaman Placeholder:**
   - Hapus route `/schedules`, `/sensors`, `/automation` dari `PlaceholderPageController` lalu buat controller masing-masing (`ScheduleController`, `SensorController`, `AutomationController`) dengan template Thymeleaf yang tetap memakai `th:replace="~{fragments/layout :: shell(~{::section})}"`.
   - Pada `dashboard.html`, kartu "Mode hemat energi" saat ini menampilkan link ke `/automation` — Alpa dapat menghubungkannya ke toggle live `AutomationService.isEnergySavingModeActive()` setelah service tersebut diimplementasikan.

---

## 4. Catatan Integrasi untuk Fais (Monitoring Listrik & Riwayat Aktivitas)

Fais bertanggung jawab atas modul **KF-07 (Monitoring Listrik)** dan **KF-08 (Riwayat Aktivitas)**:

1. **Memperluas `EnergyService` & `EnergyServiceImpl` (KF-07):**
   - `EnergyMonitor` sudah menyediakan perhitungan daya sesaat (`calculateUsage`), energi dalam kWh (`calculateUsageKwh`), dan estimasi biaya (`estimateCost`).
   - Tambahkan method baru di `EnergyService` (misalnya breakdown energi per tipe perangkat `LAMP`, `AC`, `FAN`, `TV` serta simulasi grafik per periode `00–04` s.d. `20–24`) tanpa memecah kontrak `getEnergySummary()` yang dipakai `DashboardService`.
   - Buat `EnergyController` untuk `GET /energy` (dan hapus route `/energy` di `PlaceholderPageController`).
2. **Memperluas `ActivityHistoryService` & `ActivityHistoryServiceImpl` (KF-08):**
   - Seluruh aksi manual dari `DeviceServiceImpl` dan `RoomServiceImpl` sudah otomatis tersimpan ke tabel `activity_histories`.
   - Tambahkan query filter berdasarkan **periode** (`Hari ini`, `7 hari`, `Semua`), **sumber** (`MANUAL`, `SCHEDULE`, `AUTOMATION`, `ENERGY_SAVING`), dan **ruangan** pada `ActivityHistoryRepository` dan `ActivityHistoryService`.
   - Buat `HistoryController` untuk `GET /history` (dan hapus route `/history` di `PlaceholderPageController`).

---

## 5. Konvensi UI & Git Tim

- **UI Konsisten:** Selalu gunakan `th:replace="~{fragments/layout :: shell(~{::section})}"`, kelas komponen dari `components.css` (`.card`, `.btn`, `.badge`, `.toggle-switch`, `.data-table`), CSS variables dari `tokens.css`, dan ikon SVG dari `fragments/icons.html`. Hindari pemakaian emoji sebagai ikon UI.
- **Badge Tag Navigasi:** Saat suatu halaman selesai dipindahkan dari `PlaceholderPageController`, hapus `<span class="nav-dev-tag">Tahap 2</span>` untuk menu tersebut pada `fragments/layout.html`.
- **Database Lokal:** Jangan pernah melakukan commit terhadap folder `/data/` (`*.mv.db`, `*.trace.db`).
- **Alur Branch Git:** Buat branch fitur masing-masing (mis. `feature/scheduling-automation` dan `feature/energy-history`) dari branch fondasi yang sudah disetujui, lalu ajukan Pull Request sebelum merge ke `main`.
