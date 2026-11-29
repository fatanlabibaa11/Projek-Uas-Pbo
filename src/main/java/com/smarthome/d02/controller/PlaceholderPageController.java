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
