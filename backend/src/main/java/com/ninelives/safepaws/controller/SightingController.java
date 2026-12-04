package com.ninelives.safepaws.controller;

import com.ninelives.safepaws.dto.SightingRequest;
import com.ninelives.safepaws.dto.SightingResponse;
import com.ninelives.safepaws.service.SightingService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * "I saw it here" sightings of a lost pet. Reading is public; adding and deleting need a token.
 */
@RestController
public class SightingController {

    private final SightingService sightingService;

    public SightingController(SightingService sightingService) {
        this.sightingService = sightingService;
    }

    @PostMapping("/announcements/{id}/sightings")
    @ResponseStatus(HttpStatus.CREATED)
    public SightingResponse create(
            @PathVariable Long id,
            @Valid @RequestBody SightingRequest request) {
        return sightingService.create(id, request);
    }

    @GetMapping("/announcements/{id}/sightings")
    public List<SightingResponse> findByAnnouncementId(@PathVariable Long id) {
        return sightingService.findByAnnouncementId(id);
    }

    @DeleteMapping("/sightings/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        sightingService.delete(id);
    }
}
