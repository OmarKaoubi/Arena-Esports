package com.esport.recruitment_service.controller;

import com.esport.recruitment_service.dto.ApplicationRequest;
import com.esport.recruitment_service.dto.ApplicationResponse;
import com.esport.recruitment_service.service.ApplicationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/applications")
@RequiredArgsConstructor
public class ApplicationController {

    private final ApplicationService applicationService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ApplicationResponse apply(@Valid @RequestBody ApplicationRequest request) {
        return applicationService.apply(request);
    }

    @GetMapping
    public List<ApplicationResponse> findAll(@RequestParam(required = false) Long openingId,
                                             @RequestParam(required = false) Long playerId) {
        return applicationService.findAll(openingId, playerId);
    }

    @GetMapping("/{id}")
    public ApplicationResponse findById(@PathVariable Long id) {
        return applicationService.findById(id);
    }

    @PutMapping("/{id}/accept")
    public ApplicationResponse accept(@PathVariable Long id) {
        return applicationService.accept(id);
    }

    @PutMapping("/{id}/reject")
    public ApplicationResponse reject(@PathVariable Long id) {
        return applicationService.reject(id);
    }

    @PutMapping("/{id}/withdraw")
    public ApplicationResponse withdraw(@PathVariable Long id) {
        return applicationService.withdraw(id);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        applicationService.delete(id);
    }
}
