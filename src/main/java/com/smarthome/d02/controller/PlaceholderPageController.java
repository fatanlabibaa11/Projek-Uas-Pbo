package com.smarthome.d02.controller;

import java.util.List;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * Controller halaman dasar (placeholder) untuk modul-modul yang dijadwalkan pada tahap pengembangan berikutnya.
 */
@Controller
public class PlaceholderPageController {

    @GetMapping("/schedules")
    public String schedulesPage(Model model) {
        populatePlaceholder(
                model,
                "schedules",
                "Jadwal",
                "KF-04",
                "Atur waktu menyala dan mati perangkat secara otomatis berdasarkan jadwal harian.",
                "ScheduleService",
                "Schedule & SmartDevice",
                "Alpa / Tahap 2",
                List.of(
                        "Membuat, mengaktifkan, menonaktifkan, dan menghapus jadwal perangkat (misal 18.00 → 06.00).",
                        "Mendukung jadwal lintas tengah malam melalui metode Schedule.execute(LocalTime).",
                        "Mencatat eksekusi jadwal otomatis ke ActivityHistoryService dengan sumber 'Jadwal'."
                )
        );
        return "placeholder";
    }

    @GetMapping("/sensors")
    public String sensorsPage(Model model) {
        populatePlaceholder(
                model,
                "sensors",
                "Simulasi sensor",
                "KF-05",
                "Ubah nilai suhu, intensitas cahaya, dan keberadaan orang secara virtual per ruangan.",
                "SensorSimulationService",
                "EnvironmentCondition & Room",
                "Alpa / Tahap 2",
                List.of(
                        "Mengatur suhu (10–45 °C), intensitas cahaya (0–1.000 lx), dan status keberadaan orang per ruangan.",
                        "Memicu evaluasi aturan otomatisasi otomatis melalui AutomationService.evaluateRulesForRoom(roomId).",
                        "Menampilkan panel hasil evaluasi kondisi dan perubahan status perangkat."
                )
        );
        return "placeholder";
    }

    @GetMapping("/automation")
    public String automationPage(Model model) {
        populatePlaceholder(
                model,
                "automation",
                "Otomatisasi",
                "KF-06",
                "Susun aturan jika–maka berbasis sensor serta aktifkan mode hemat energi otomatis.",
                "AutomationService",
                "AutomationRule & EnergyMonitor",
                "Alpa / Tahap 2",
                List.of(
                        "Membuat dan mengelola aturan berbasis kondisi sensor (contoh: jika suhu > 30 °C, nyalakan AC).",
                        "Mengaktifkan mode hemat energi menggunakan EnergyMonitor.applyEnergySaving(devices).",
                        "Mencatat setiap eksekusi aturan dan penghematan energi ke ActivityHistoryService."
                )
        );
        return "placeholder";
    }

    @GetMapping("/energy")
    public String energyPage(Model model) {
        populatePlaceholder(
                model,
                "energy",
                "Monitoring listrik",
                "KF-07",
                "Pantau grafik konsumsi energi (kWh), daya aktif (W), dan estimasi biaya pemakaian listrik.",
                "EnergyService",
                "EnergyMonitor & SmartDevice",
                "Fais / Tahap 2",
                List.of(
                        "Menampilkan grafik penggunaan energi per periode waktu dan rincian per tipe perangkat.",
                        "Memperluas EnergyService untuk menghitung kWh historis dan estimasi biaya berdasarkan tarif/kWh.",
                        "Menyinkronkan ringkasan energi pada halaman Monitoring Listrik dengan kartu KPI Dashboard."
                )
        );
        return "placeholder";
    }

    @GetMapping("/history")
    public String historyPage(Model model) {
        populatePlaceholder(
                model,
                "history",
                "Riwayat aktivitas",
                "KF-08",
                "Telusuri seluruh log perubahan status perangkat, jadwal, otomatisasi, dan penghematan energi.",
                "ActivityHistoryService",
                "ActivityHistory",
                "Fais / Tahap 2",
                List.of(
                        "Menampilkan tabel riwayat aktivitas lengkap dengan filter periode, sumber, dan ruangan.",
                        "Memanfaatkan pencatatan real-time yang sudah terhubung dari kontrol manual tahap pertama.",
                        "Menyediakan paginasi dan tampilan responsif pada perangkat desktop maupun ponsel."
                )
        );
        return "placeholder";
    }

    private void populatePlaceholder(
            Model model,
            String activeMenu,
            String pageTitle,
            String requirementCode,
            String description,
            String serviceContract,
            String domainModels,
            String ownerNote,
            List<String> plannedCapabilities) {
        model.addAttribute("activeMenu", activeMenu);
        model.addAttribute("pageTitle", pageTitle);
        model.addAttribute("breadcrumb", pageTitle);
        model.addAttribute("requirementCode", requirementCode);
        model.addAttribute("featureDescription", description);
        model.addAttribute("serviceContract", serviceContract);
        model.addAttribute("domainModels", domainModels);
        model.addAttribute("ownerNote", ownerNote);
        model.addAttribute("plannedCapabilities", plannedCapabilities);
    }
}
