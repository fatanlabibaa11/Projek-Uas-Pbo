package com.smarthome.d02.controller;

import com.smarthome.d02.service.AutomationService;
import com.smarthome.d02.service.DashboardService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * Controller untuk halaman utama Dashboard SmartHome Hub D02 (KF-01).
 */
@Controller
public class DashboardController {

    private final DashboardService dashboardService;
    private final AutomationService automationService;

    public DashboardController(DashboardService dashboardService, AutomationService automationService) {
        this.automationService = automationService;
        this.dashboardService = dashboardService;
    }

    @GetMapping({"/", "/dashboard"})
    public String showDashboard(Model model) {
        var summary = dashboardService.getDashboardSummary();
        model.addAttribute("summary", summary);
        model.addAttribute("maxDashboardTrendKwh", summary.energyReport().trend().stream()
                .mapToDouble(point -> point.energyKwh())
                .max()
                .orElse(0.0));
        model.addAttribute("activeMenu", "dashboard");
        model.addAttribute("pageTitle", "Dashboard");
        model.addAttribute("breadcrumb", "Dashboard");
        model.addAttribute("energySavingActive", automationService.isEnergySavingModeActive());
        return "dashboard";
    }
}
