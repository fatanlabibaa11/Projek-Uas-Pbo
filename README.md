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

