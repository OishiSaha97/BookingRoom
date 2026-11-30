package com.campusbook.service;

import com.campusbook.config.AppProperties;
import com.campusbook.exception.BusinessRuleException;
import com.campusbook.exception.ErrorCode;
import com.campusbook.exception.PayloadTooLargeException;
import com.campusbook.exception.ResourceNotFoundException;
import com.campusbook.exception.UnsupportedMediaTypeException;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.Locale;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

@Service
public class FileStorageService {

    private static final Logger log = LoggerFactory.getLogger(FileStorageService.class);
    private static final String WEBP_MIME = "image/webp";

    private final AppProperties appProperties;

    public FileStorageService(AppProperties appProperties) {
        this.appProperties = appProperties;
    }

    public record StoredPhoto(Resource resource, MediaType mediaType) {
    }

    public String storeImage(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BusinessRuleException(ErrorCode.BAD_REQUEST, "Uploaded file cannot be empty");
        }

        long maxBytes = appProperties.getUpload().getMaxSizeBytes();
        if (file.getSize() > maxBytes) {
            throw new PayloadTooLargeException(ErrorCode.FILE_TOO_LARGE, "Photo exceeds maximum size of 2 MB");
        }

        String declaredMime = normalizeMime(file.getContentType());
        ImageKind kind = inspectSignature(readPrefix(file));
        if (kind == null || !kind.mime.equals(declaredMime)) {
            throw new UnsupportedMediaTypeException(
                    ErrorCode.INVALID_FILE_TYPE,
                    "Only valid PNG, JPEG, or WEBP images are allowed"
            );
        }

        String storedName = UUID.randomUUID() + kind.ext;
        Path root = uploadRoot();
        try {
            Files.createDirectories(root);
            Path destination = root.resolve(storedName).normalize();
            if (!destination.startsWith(root)) {
                throw new IllegalStateException("Upload target escaped configured folder");
            }
            try (InputStream stream = file.getInputStream()) {
                Files.copy(stream, destination, StandardCopyOption.REPLACE_EXISTING);
            }
            return storedName;
        } catch (IOException ex) {
            throw new IllegalStateException("Could not save room photo", ex);
        }
    }

    public StoredPhoto loadImage(String filename) {
        Path filePath = safeChildPath(filename);
        if (!Files.exists(filePath) || !Files.isReadable(filePath)) {
            throw new ResourceNotFoundException(ErrorCode.ROOM_PHOTO_NOT_FOUND, "Room photo not found");
        }
        try {
            return new StoredPhoto(new UrlResource(filePath.toUri()), mimeForName(filename));
        } catch (IOException ex) {
            throw new IllegalStateException("Could not read room photo", ex);
        }
    }

    public void deleteQuietly(String filename) {
        if (!StringUtils.hasText(filename)) {
            return;
        }
        try {
            Files.deleteIfExists(safeChildPath(filename));
        } catch (Exception ex) {
            log.warn("Failed to remove old photo {}: {}", filename, ex.getMessage());
        }
    }

    private Path uploadRoot() {
        return Paths.get(appProperties.getUpload().getDir()).toAbsolutePath().normalize();
    }

    private Path safeChildPath(String filename) {
        if (!StringUtils.hasText(filename)
                || filename.contains("..")
                || filename.contains("/")
                || filename.contains("\\")) {
            throw new ResourceNotFoundException(ErrorCode.ROOM_PHOTO_NOT_FOUND, "Room photo not found");
        }
        Path root = uploadRoot();
        Path resolved = root.resolve(filename).normalize();
        if (!resolved.startsWith(root)) {
            throw new ResourceNotFoundException(ErrorCode.ROOM_PHOTO_NOT_FOUND, "Room photo not found");
        }
        return resolved;
    }

    private String normalizeMime(String raw) {
        return raw == null ? "" : raw.trim().toLowerCase(Locale.ROOT);
    }

    private byte[] readPrefix(MultipartFile file) {
        try (InputStream stream = file.getInputStream()) {
            return stream.readNBytes(12);
        } catch (IOException ex) {
            throw new IllegalStateException("Could not read uploaded bytes", ex);
        }
    }

    private ImageKind inspectSignature(byte[] head) {
        if (head.length >= 8
                && head[0] == (byte) 0x89 && head[1] == 'P' && head[2] == 'N' && head[3] == 'G'
                && head[4] == 0x0D && head[5] == 0x0A && head[6] == 0x1A && head[7] == 0x0A) {
            return ImageKind.PNG;
        }
        if (head.length >= 3
                && head[0] == (byte) 0xFF && head[1] == (byte) 0xD8 && head[2] == (byte) 0xFF) {
            return ImageKind.JPEG;
        }
        if (head.length >= 12
                && head[0] == 'R' && head[1] == 'I' && head[2] == 'F' && head[3] == 'F'
                && head[8] == 'W' && head[9] == 'E' && head[10] == 'B' && head[11] == 'P') {
            return ImageKind.WEBP;
        }
        return null;
    }

    private MediaType mimeForName(String filename) {
        String lower = filename.toLowerCase(Locale.ROOT);
        if (lower.endsWith(".png")) {
            return MediaType.IMAGE_PNG;
        }
        if (lower.endsWith(".webp")) {
            return MediaType.parseMediaType(WEBP_MIME);
        }
        return MediaType.IMAGE_JPEG;
    }

    private enum ImageKind {
        PNG(MediaType.IMAGE_PNG_VALUE, ".png"),
        JPEG(MediaType.IMAGE_JPEG_VALUE, ".jpg"),
        WEBP(WEBP_MIME, ".webp");

        final String mime;
        final String ext;

        ImageKind(String mime, String ext) {
            this.mime = mime;
            this.ext = ext;
        }
    }
}
