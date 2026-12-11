package com.esport.recruitment_service.controller;

import com.esport.recruitment_service.dto.OpeningRequest;
import com.esport.recruitment_service.dto.OpeningResponse;
import com.esport.recruitment_service.enums.OpeningStatus;
import com.esport.recruitment_service.service.OpeningService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/openings")
@RequiredArgsConstructor
public class OpeningController {

    private final OpeningService openingService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public OpeningResponse create(@Valid @RequestBody OpeningRequest request) {
        return openingService.create(request);
    }

    @GetMapping
    public List<OpeningResponse> findAll(@RequestParam(required = false) Long gameId,
                                         @RequestParam(required = false) OpeningStatus status,
                                         @RequestParam(required = false) Long organizationId) {
        return openingService.findAll(gameId, status, organizationId);
    }

    @GetMapping("/{id}")
    public OpeningResponse findById(@PathVariable Long id) {
        return openingService.findById(id);
    }

    @PutMapping("/{id}")
    public OpeningResponse update(@PathVariable Long id, @Valid @RequestBody OpeningRequest request) {
        return openingService.update(id, request);
    }

    @PutMapping("/{id}/close")
    public OpeningResponse close(@PathVariable Long id) {
        return openingService.close(id);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        openingService.delete(id);
    }
}
