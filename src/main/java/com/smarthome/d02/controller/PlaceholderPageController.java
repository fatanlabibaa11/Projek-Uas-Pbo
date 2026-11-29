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
