package com.esport.match_tournament_service.admin;

import com.esport.match_tournament_service.dto.PageResponse;
import com.esport.match_tournament_service.enums.PlayerStatus;
import com.esport.match_tournament_service.security.CurrentUser;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.web.bind.annotation.*;

/** Réservé au rôle ADMIN (voir SecurityConfig : /api/admin/**). */
@RestController
@RequestMapping("/api/admin/users")
@RequiredArgsConstructor
public class AdminUserController {

    private final AdminUserService service;

    @GetMapping
    public PageResponse<AdminUserResponse> list(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) PlayerStatus status,
            @PageableDefault(size = 15, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {
        return service.list(q, status, pageable);
    }

    @PutMapping("/{id}/block")
    public AdminUserResponse block(@PathVariable String id) {
        return service.block(id, CurrentUser.id());
    }

    @PutMapping("/{id}/unblock")
    public AdminUserResponse unblock(@PathVariable String id) {
        return service.unblock(id, CurrentUser.id());
    }

    @DeleteMapping("/{id}")
    public AdminUserResponse delete(@PathVariable String id) {
        return service.delete(id, CurrentUser.id());
    }
}
