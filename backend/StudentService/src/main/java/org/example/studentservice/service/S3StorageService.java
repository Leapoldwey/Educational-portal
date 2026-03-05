package org.example.studentservice.service;

import org.springframework.web.multipart.MultipartFile;

public interface S3StorageService {
    String uploadPhoto(String folder, MultipartFile file);

    void deletePhoto(String key);
}
