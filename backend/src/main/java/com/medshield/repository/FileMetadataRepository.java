package com.medshield.repository;

import com.medshield.model.FileMetadata;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface FileMetadataRepository extends JpaRepository<FileMetadata, Long> {

    List<FileMetadata> findByUserId(Long userId);

    List<FileMetadata> findByUserIdAndCategory(Long userId, String category);

    void deleteByFilePath(String filePath);
}
