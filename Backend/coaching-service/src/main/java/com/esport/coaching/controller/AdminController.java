package com.esport.coaching.controller;

import com.esport.coaching.dto.AdminStatsResponse;
import com.esport.coaching.dto.BookingResponse;
import com.esport.coaching.dto.OfferResponse;
import com.esport.coaching.entity.BookingStatus;
import com.esport.coaching.service.AdminService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 🛡️ Endpoints ADMIN.
 * Protection 1 : SecurityConfig → "/api/coaching/admin/**" hasRole("ADMIN")
 * Protection 2 : @PreAuthorize sur la classe (défense en profondeur)
 */
@RestController
@RequestMapping("/api/coaching/admin")
@PreAuthorize("hasRole('ADMIN')")
public class AdminController {

    private final AdminService adminService;

    public AdminController(AdminService adminService) {
        this.adminService = adminService;
    }

    /** 📊 Tableau de bord. */
    @GetMapping("/stats")
    public AdminStatsResponse stats() {
        return adminService.stats();
    }

    /** 📋 Toutes les réservations : /admin/bookings ou /admin/bookings?status=PENDING */
    @GetMapping("/bookings")
    public List<BookingResponse> allBookings(@RequestParam(required = false) BookingStatus status) {
        return adminService.allBookings(status);
    }

    /** 🚫 Désactiver une offre (modération). */
    @PatchMapping("/offers/{id}/deactivate")
    public OfferResponse deactivateOffer(@PathVariable Long id) {
        return adminService.deactivateOffer(id);
    }
}