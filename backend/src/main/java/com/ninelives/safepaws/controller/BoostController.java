package com.ninelives.safepaws.controller;

import com.ninelives.safepaws.dto.AnnouncementResponse;
import com.ninelives.safepaws.dto.BoostRequest;
import com.ninelives.safepaws.service.BoostService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Boosting an announcement with a demo card payment. Needs a token; only the owner can boost.
 */
@RestController
@RequestMapping("/announcements")
public class BoostController {

    private final BoostService boostService;

    public BoostController(BoostService boostService) {
        this.boostService = boostService;
    }

    /**
     * Returns the announcement with its new boostedUntil.
     */
    @PostMapping("/{id}/boost")
    public AnnouncementResponse boost(@PathVariable Long id, @Valid @RequestBody BoostRequest request) {
        return boostService.boost(id, request.card(), request.email());
    }
}
