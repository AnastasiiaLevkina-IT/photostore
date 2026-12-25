
package com.photostore.photostore.service;

import com.photostore.photostore.exception.BusinessException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.util.UUID;

@Service
public class ImageService {

    private static final long MAX_FILE_SIZE = 5L * 1024 * 1024;

    private static final String URL_PREFIX = "/uploads/products/";

    @Value("${app.upload.product-images-dir:uploads/products}")
    private String uploadDirectory;

    public String uploadProductImage(MultipartFile file) {

        if (file == null || file.isEmpty()) {
            throw new BusinessException("Выберите изображение");
        }

        if (file.getSize() > MAX_FILE_SIZE) {
            throw new BusinessException(
                    "Размер изображения не должен превышать 5 МБ"
            );
        }

        try {
            byte[] content = file.getBytes();
            String extension = detectImageExtension(content);

            if (extension == null) {
                throw new BusinessException(
                        "Файл не является корректным JPG, PNG или WEBP изображением"
                );
            }

            Path directory = getUploadDirectory();
            Files.createDirectories(directory);

            String fileName = UUID.randomUUID() + extension;
            Path target = directory.resolve(fileName).normalize();

            if (!target.startsWith(directory)) {
                throw new BusinessException("Недопустимый путь к файлу");
            }

            Files.write(
                    target,
                    content,
                    StandardOpenOption.CREATE_NEW,
                    StandardOpenOption.WRITE
            );

            return URL_PREFIX + fileName;

        } catch (IOException ex) {
            throw new BusinessException(
                    "Не удалось сохранить изображение"
            );
        }
    }

    public void deleteProductImage(String imageUrl) {

        if (imageUrl == null || imageUrl.isBlank()
                || !imageUrl.startsWith(URL_PREFIX)) {
            return;
        }

        String fileName = imageUrl.substring(URL_PREFIX.length());

        if (!fileName.matches(
                "[0-9a-fA-F-]{36}\\.(jpg|jpeg|png|webp)"
        )) {
            return;
        }

        try {
            Path directory = getUploadDirectory();
            Path image = directory.resolve(fileName).normalize();

            if (image.startsWith(directory)) {
                Files.deleteIfExists(image);
            }
        } catch (IOException ex) {

        }
    }

    private Path getUploadDirectory() {
        return Paths.get(uploadDirectory)
                .toAbsolutePath()
                .normalize();
    }

    private String detectImageExtension(byte[] data) {

        if (data.length >= 3
                && (data[0] & 0xFF) == 0xFF
                && (data[1] & 0xFF) == 0xD8
                && (data[2] & 0xFF) == 0xFF) {
            return ".jpg";
        }

        if (data.length >= 8
                && (data[0] & 0xFF) == 0x89
                && data[1] == 0x50
                && data[2] == 0x4E
                && data[3] == 0x47
                && data[4] == 0x0D
                && data[5] == 0x0A
                && data[6] == 0x1A
                && data[7] == 0x0A) {
            return ".png";
        }

        if (data.length >= 12
                && data[0] == 'R'
                && data[1] == 'I'
                && data[2] == 'F'
                && data[3] == 'F'
                && data[8] == 'W'
                && data[9] == 'E'
                && data[10] == 'B'
                && data[11] == 'P') {
            return ".webp";
        }

        return null;
    }
}
