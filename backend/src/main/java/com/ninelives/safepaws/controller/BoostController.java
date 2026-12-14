package com.ninelives.safepaws.controller;

import com.ninelives.safepaws.dto.AnnouncementResponse;
import com.ninelives.safepaws.dto.BoostRequest;
import com.ninelives.safepaws.service.BoostService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/announcements")
public class BoostController {

    private final BoostService boostService;

    public BoostController(BoostService boostService) {
        this.boostService = boostService;
    }

    @PostMapping("/{id}/boost")
    public AnnouncementResponse boost(
            @PathVariable Long id,
            @Valid @RequestBody BoostRequest request) {

        return boostService.boost(
                id,
                request.cardDetails(),
                request.email()
        );
    }
}
