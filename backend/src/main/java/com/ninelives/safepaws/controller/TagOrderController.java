package com.ninelives.safepaws.controller;

import com.ninelives.safepaws.dto.TagOrderRequest;
import com.ninelives.safepaws.dto.TagOrderResponse;
import com.ninelives.safepaws.service.TagOrderService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * SafePaws Tag orders. Needs a token.
 */
@RestController
@RequestMapping("/api/tag-orders")
public class TagOrderController {

    private final TagOrderService tagOrderService;

    public TagOrderController(TagOrderService tagOrderService) {
        this.tagOrderService = tagOrderService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public TagOrderResponse place(@Valid @RequestBody TagOrderRequest request) {
        return tagOrderService.place(request);
    }
}
