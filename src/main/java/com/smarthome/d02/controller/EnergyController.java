package com.smarthome.d02.controller;

import com.smarthome.d02.dto.EnergyReportDto;
import com.smarthome.d02.exception.ValidationException;
import com.smarthome.d02.service.EnergyService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class EnergyController {

    private final EnergyService energyService;

    public EnergyController(EnergyService energyService) {
        this.energyService = energyService;
    }

    @GetMapping("/energy")
    public String energyPage(@RequestParam(defaultValue = "week") String period, Model model) {
        EnergyReportDto report = energyService.getEnergyReport(period);
        model.addAttribute("report", report);
        model.addAttribute("period", report.period());
        model.addAttribute("maxTrendKwh", report.trend().stream()
                .mapToDouble(point -> point.energyKwh())
                .max()
                .orElse(0.0));
        model.addAttribute("activeMenu", "energy");
        model.addAttribute("pageTitle", "Monitoring listrik");
        model.addAttribute("breadcrumb", "Monitoring listrik");
        return "energy";
    }

    @PostMapping("/energy/tariff")
    public String updateTariff(
            @RequestParam double tariffPerKwh,
            RedirectAttributes redirectAttributes) {
        try {
            energyService.updateTariff(tariffPerKwh);
            redirectAttributes.addFlashAttribute("successMessage", "Tarif listrik berhasil disimpan.");
        } catch (ValidationException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/energy";
    }
}
