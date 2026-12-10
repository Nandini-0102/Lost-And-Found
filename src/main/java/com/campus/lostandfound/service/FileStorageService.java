package com.campus.lostandfound.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.*;
import java.util.Iterator;
import java.util.Locale;
import java.util.UUID;

@Service
public class FileStorageService {
    private static final long MAX_PIXELS = 24_000_000L;

    @Value("${file.upload-dir}")
    private String uploadDir;

    public String storeFile(MultipartFile file) {
        if (file == null || file.isEmpty()) return null;
        if (file.getSize() > 2 * 1024 * 1024) {
            throw new IllegalArgumentException("Photo must be 2 MB or smaller.");
        }
        Path destination = null;
        try (ImageInputStream input = ImageIO.createImageInputStream(file.getInputStream())) {
            if (input == null) throw new IllegalArgumentException("The uploaded file is not a supported image.");
            Iterator<ImageReader> readers = ImageIO.getImageReaders(input);
            if (!readers.hasNext()) throw new IllegalArgumentException("The uploaded file is not a supported image.");
            ImageReader reader = readers.next();
            try {
                reader.setInput(input, true, true);
                String format = reader.getFormatName().toLowerCase(Locale.ROOT);
                if (!format.equals("jpeg") && !format.equals("jpg") && !format.equals("png") && !format.equals("gif")) {
                    throw new IllegalArgumentException("Only valid JPEG, PNG, or GIF images are allowed.");
                }
                int width = reader.getWidth(0);
                int height = reader.getHeight(0);
                if (width < 1 || height < 1 || (long) width * height > MAX_PIXELS) {
                    throw new IllegalArgumentException("Image dimensions are too large.");
                }
                BufferedImage image = reader.read(0);
                if (image == null) throw new IllegalArgumentException("Could not decode this image.");

                Path directory = Paths.get(uploadDir).toAbsolutePath().normalize();
                Files.createDirectories(directory);
                String filename = UUID.randomUUID() + ".png";
                destination = directory.resolve(filename).normalize();
                if (!destination.startsWith(directory)) throw new IllegalArgumentException("Invalid image path.");
                if (!ImageIO.write(image, "png", destination.toFile())) {
                    throw new IllegalArgumentException("Could not safely process this image.");
                }
                return "/uploads/" + filename;
            } finally {
                reader.dispose();
            }
        } catch (IllegalArgumentException ex) {
            throw ex;
        } catch (IOException ex) {
            if (destination != null) {
                try { Files.deleteIfExists(destination); } catch (IOException ignored) {}
            }
            throw new IllegalArgumentException("Could not read the uploaded image.", ex);
        }
    }

    public void deleteStoredFile(String publicPath) {
        if (publicPath == null || !publicPath.startsWith("/uploads/")) return;
        String filename = publicPath.substring("/uploads/".length());
        if (filename.contains("/") || filename.contains("\\") || filename.isBlank()) return;
        Path directory = Paths.get(uploadDir).toAbsolutePath().normalize();
        try {
            Files.deleteIfExists(directory.resolve(filename).normalize());
        } catch (IOException ignored) {
            // The database operation remains authoritative; a later cleanup can remove an orphan.
        }
    }
}
