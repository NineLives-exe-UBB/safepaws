package com.ninelives.safepaws.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Addresses of pages in the web app, for the links the backend sends out: the QR code on the poster
 * and the link in the boost email. The base comes from app.frontend.base-url (FRONTEND_URL).
 */
@Component
public class FrontendLinks {

    private final String baseUrl;

    public FrontendLinks(@Value("${app.frontend.base-url}") String baseUrl) {
        // "http://localhost:4200/" and "http://localhost:4200" give the same links
        this.baseUrl = baseUrl.replaceAll("/+$", "");
    }

    public String announcement(Long announcementId) {
        return baseUrl + "/announcements/" + announcementId;
    }
}
