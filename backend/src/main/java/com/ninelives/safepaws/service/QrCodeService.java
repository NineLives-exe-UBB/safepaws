package com.ninelives.safepaws.service;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.EncodeHintType;
import com.google.zxing.WriterException;
import com.google.zxing.client.j2se.MatrixToImageWriter;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Map;

/**
 * The QR code on the poster: a PNG that opens the announcement in the web app.
 */
@Service
public class QrCodeService {

    private static final int QR_SIZE = 300;

    private final FrontendLinks frontendLinks;

    public QrCodeService(FrontendLinks frontendLinks) {
        this.frontendLinks = frontendLinks;
    }

    public byte[] generateQrCode(Long announcementId) {
        String url = frontendLinks.announcement(announcementId);

        try (ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            BitMatrix matrix = new QRCodeWriter().encode(
                    url, BarcodeFormat.QR_CODE, QR_SIZE, QR_SIZE, Map.of(EncodeHintType.MARGIN, 1));
            MatrixToImageWriter.writeToStream(matrix, "PNG", output);
            return output.toByteArray();
        } catch (WriterException | IOException e) {
            throw new IllegalStateException("Failed to generate QR code for announcement " + announcementId, e);
        }
    }
}
