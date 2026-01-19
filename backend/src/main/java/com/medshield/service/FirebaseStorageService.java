package com.medshield.service;

import com.google.cloud.storage.Blob;
import com.google.cloud.storage.BlobId;
import com.google.cloud.storage.BlobInfo;
import com.google.cloud.storage.Storage;
import com.google.cloud.storage.StorageOptions;
import com.google.firebase.cloud.StorageClient;
import com.medshield.model.FileMetadata;
import com.medshield.repository.FileMetadataRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class FirebaseStorageService {

    private final FileMetadataRepository fileMetadataRepository;

    @Value("${firebase.storage.bucket:}")
    private String storageBucket;

    /**
     * Upload file to Firebase Storage
     */
    public FileMetadata uploadFile(MultipartFile file, Long userId, String category) throws IOException {
        if (storageBucket == null || storageBucket.isEmpty()) {
            throw new IllegalStateException("Firebase storage bucket not configured");
        }

        // Generate unique file name
        String originalFilename = file.getOriginalFilename();
        String extension = originalFilename != null && originalFilename.contains(".")
                ? originalFilename.substring(originalFilename.lastIndexOf("."))
                : "";
        String fileName = System.currentTimeMillis() + "_" + UUID.randomUUID().toString() + extension;
        String filePath = "users/" + userId + "/" + category + "/" + fileName;

        // Upload to Firebase Storage
        Storage storage = StorageOptions.getDefaultInstance().getService();
        BlobId blobId = BlobId.of(storageBucket, filePath);
        BlobInfo blobInfo = BlobInfo.newBuilder(blobId)
                .setContentType(file.getContentType())
                .build();

        storage.create(blobInfo, file.getBytes());

        // Generate download URL
        String fileUrl = String.format("https://storage.googleapis.com/%s/%s", storageBucket, filePath);

        // Save metadata to database
        FileMetadata metadata = new FileMetadata();
        metadata.setUserId(userId);
        metadata.setFileName(originalFilename);
        metadata.setFileUrl(fileUrl);
        metadata.setFilePath(filePath);
        metadata.setFileType(file.getContentType());
        metadata.setCategory(category);
        metadata.setSize(file.getSize());
        metadata.setUploadDate(LocalDateTime.now());

        return fileMetadataRepository.save(metadata);
    }

    /**
     * Get file metadata by ID
     */
    public FileMetadata getFileMetadata(Long fileId) {
        return fileMetadataRepository.findById(fileId)
                .orElseThrow(() -> new RuntimeException("File not found"));
    }

    /**
     * List all files for a user
     */
    public List<FileMetadata> listUserFiles(Long userId) {
        return fileMetadataRepository.findByUserId(userId);
    }

    /**
     * List files by category
     */
    public List<FileMetadata> listFilesByCategory(Long userId, String category) {
        return fileMetadataRepository.findByUserIdAndCategory(userId, category);
    }

    /**
     * Delete file from storage and database
     */
    public void deleteFile(Long fileId) {
        FileMetadata metadata = getFileMetadata(fileId);

        // Delete from Firebase Storage
        try {
            Storage storage = StorageOptions.getDefaultInstance().getService();
            BlobId blobId = BlobId.of(storageBucket, metadata.getFilePath());
            storage.delete(blobId);
        } catch (Exception e) {
            System.err.println("Failed to delete file from storage: " + e.getMessage());
        }

        // Delete metadata from database
        fileMetadataRepository.delete(metadata);
    }

    /**
     * Get download URL for a file
     */
    public String getDownloadUrl(Long fileId) {
        FileMetadata metadata = getFileMetadata(fileId);
        return metadata.getFileUrl();
    }
}
