package com.ninelives.safepaws.service;

import com.ninelives.safepaws.dto.PhotoResponse;
import com.ninelives.safepaws.exception.AnnouncementNotFoundException;
import com.ninelives.safepaws.exception.ApiException;
import com.ninelives.safepaws.exception.BadRequestException;
import com.ninelives.safepaws.exception.NotFoundException;
import com.ninelives.safepaws.model.Announcement;
import com.ninelives.safepaws.model.Photo;
import com.ninelives.safepaws.repository.AnnouncementRepository;
import com.ninelives.safepaws.repository.PhotoRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Photos of an announcement: JPG or PNG up to 5 MB, checked by their content, not by the file
 * name, and at most 5 per announcement. The first photo of an announcement becomes its main photo.
 */
@Service
public class PhotoService {

    static final int MAX_PHOTOS = 5;

    private static final long MAX_SIZE = 5 * 1024 * 1024;
    private static final int MAX_FILE_NAME_LENGTH = 255;
    private static final String JPEG = "image/jpeg";
    private static final String PNG = "image/png";
    private static final byte[] JPEG_START = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF};
    private static final byte[] PNG_START = {(byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A};

    private final PhotoRepository photoRepository;
    private final AnnouncementRepository announcementRepository;
    private final CurrentUserService currentUserService;

    public PhotoService(PhotoRepository photoRepository,
                        AnnouncementRepository announcementRepository,
                        CurrentUserService currentUserService) {
        this.photoRepository = photoRepository;
        this.announcementRepository = announcementRepository;
        this.currentUserService = currentUserService;
    }

    /**
     * Saves the files in the order they came. One bad file stops the upload, and the transaction
     * keeps none of them.
     */
    @Transactional
    public List<PhotoResponse> upload(Long announcementId, MultipartFile[] files) {
        Announcement announcement = announcementRepository.findById(announcementId)
                .orElseThrow(() -> new AnnouncementNotFoundException(announcementId));
        currentUserService.requireOwner(announcement);

        if (files == null || files.length == 0) {
            throw new BadRequestException("No files provided");
        }
        // the photos already saved count too, so editing cannot go over the limit either
        if (photoRepository.countByAnnouncement_Id(announcementId) + files.length > MAX_PHOTOS) {
            throw new BadRequestException("An announcement can have at most " + MAX_PHOTOS + " photos");
        }

        boolean hasMain = photoRepository.existsByAnnouncement_IdAndIsMainTrue(announcementId);
        List<PhotoResponse> responses = new ArrayList<>();
        for (MultipartFile file : files) {
            byte[] data = readImage(file);
            Photo photo = photoRepository.saveAndFlush(new Photo(announcement, data, file.getContentType(),
                    file.getOriginalFilename(), !hasMain));
            responses.add(PhotoResponse.from(photo));
            hasMain = true;
        }
        return responses;
    }

    @Transactional(readOnly = true)
    public Photo getPhoto(Long id) {
        return photoRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Photo not found with id: " + id));
    }

    /**
     * The bytes of a JPG or PNG within the limits. The content must start like the declared type,
     * so a renamed file of another kind is refused.
     */
    private static byte[] readImage(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BadRequestException("File is empty");
        }
        if (file.getSize() > MAX_SIZE) {
            throw new ApiException(HttpStatus.CONTENT_TOO_LARGE, "Maximum file size is 5 MB");
        }
        String type = file.getContentType();
        if (!JPEG.equals(type) && !PNG.equals(type)) {
            throw new BadRequestException("Only JPG and PNG images are allowed");
        }
        String fileName = file.getOriginalFilename();
        if (fileName != null && fileName.length() > MAX_FILE_NAME_LENGTH) {
            throw new BadRequestException("File name is too long");
        }

        byte[] data;
        try {
            data = file.getBytes();
        } catch (IOException e) {
            throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "Could not read uploaded file", e);
        }
        if (!startsWith(data, JPEG.equals(type) ? JPEG_START : PNG_START)) {
            throw new BadRequestException("Invalid image file");
        }
        return data;
    }

    private static boolean startsWith(byte[] data, byte[] start) {
        return data.length >= start.length && Arrays.equals(data, 0, start.length, start, 0, start.length);
    }
}
