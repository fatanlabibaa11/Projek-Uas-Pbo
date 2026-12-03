package com.smarthome.d02.controller;

import com.smarthome.d02.dto.RoomFormDto;
import com.smarthome.d02.dto.RoomSummaryDto;
import com.smarthome.d02.exception.ResourceNotFoundException;
import com.smarthome.d02.exception.ValidationException;
import com.smarthome.d02.service.RoomService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * Controller MVC untuk manajemen ruangan (KF-02: Tambah, Ubah, Hapus ruangan).
 */
@Controller
@RequestMapping("/rooms")
public class RoomController {

    private final RoomService roomService;

    public RoomController(RoomService roomService) {
        this.roomService = roomService;
    }

    @GetMapping
    public String listRooms(Model model) {
        model.addAttribute("rooms", roomService.getAllRooms());
        if (!model.containsAttribute("roomForm")) {
            model.addAttribute("roomForm", new RoomFormDto());
        }
        model.addAttribute("activeMenu", "rooms");
        model.addAttribute("pageTitle", "Ruangan");
        model.addAttribute("breadcrumb", "Ruangan");
        return "rooms";
    }

    @GetMapping("/status")
    @ResponseBody
    public List<RoomSummaryDto> roomStatus() {
        return roomService.getAllRooms();
    }

    @PostMapping
    public String createRoom(
            @Valid @ModelAttribute("roomForm") RoomFormDto roomForm,
            BindingResult bindingResult,
            RedirectAttributes redirectAttributes) {
        if (bindingResult.hasErrors()) {
            String message = bindingResult.getFieldError() != null
                    ? bindingResult.getFieldError().getDefaultMessage()
                    : "Nama ruangan tidak valid.";
            redirectAttributes.addFlashAttribute("errorMessage", message);
            return "redirect:/rooms";
        }
        try {
            var created = roomService.createRoom(roomForm);
            redirectAttributes.addFlashAttribute(
                    "successMessage", "Ruangan '" + created.roomName() + "' berhasil ditambahkan.");
        } catch (ValidationException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/rooms";
    }

    @PostMapping("/{id}/edit")
    public String updateRoom(
            @PathVariable Long id,
            @Valid @ModelAttribute RoomFormDto roomForm,
            BindingResult bindingResult,
            RedirectAttributes redirectAttributes) {
        if (bindingResult.hasErrors()) {
            String message = bindingResult.getFieldError() != null
                    ? bindingResult.getFieldError().getDefaultMessage()
                    : "Nama ruangan tidak valid.";
            redirectAttributes.addFlashAttribute("errorMessage", message);
            return "redirect:/rooms";
        }
        try {
            var updated = roomService.updateRoom(id, roomForm);
            redirectAttributes.addFlashAttribute(
                    "successMessage", "Ruangan berhasil diperbarui menjadi '" + updated.roomName() + "'.");
        } catch (ValidationException | ResourceNotFoundException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/rooms";
    }

    @PostMapping("/{id}/delete")
    public String deleteRoom(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        try {
            roomService.deleteRoom(id);
            redirectAttributes.addFlashAttribute(
                    "successMessage", "Ruangan dan perangkat terkait berhasil dihapus.");
        } catch (ResourceNotFoundException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/rooms";
    }
}
