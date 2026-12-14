package com.ninelives.safepaws.controller;

import com.ninelives.safepaws.dto.StatsResponse;
import com.ninelives.safepaws.service.StatsService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Public platform statistics endpoint.
 */
@RestController
public class StatsController {

    private final StatsService statsService;

    public StatsController(StatsService statsService) {
        this.statsService = statsService;
    }

    @GetMapping("/api/stats")
    public StatsResponse getStats() {
        return statsService.getStats();
    }
}
