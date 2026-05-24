package com.cvscanner.backend.batch.service;

import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

@Service
public class FileStorageService {

    private final Path tempDir = Paths.get("target/extracted_cvs");

    public List<File> unzipTargetFile(MultipartFile zipFile) throws IOException {
        if (Files.exists(tempDir)) {
            clearDirectory(tempDir.toFile());
        } else {
            Files.createDirectories(tempDir);
        }

        List<File> extractedFiles = new ArrayList<>();

        try (ZipInputStream zis = new ZipInputStream(zipFile.getInputStream())) {
            ZipEntry zipEntry = zis.getNextEntry();
            while (zipEntry != null) {
                if (!zipEntry.isDirectory() && !zipEntry.getName().startsWith("__MACOSX")) {
                    File newFile = newFile(tempDir.toFile(), zipEntry);
                    try (FileOutputStream fos = new FileOutputStream(newFile)) {
                        byte[] buffer = new byte[1024];
                        int len;
                        while ((len = zis.read(buffer)) > 0) {
                            fos.write(buffer, 0, len);
                        }
                    }
                    extractedFiles.add(newFile);
                }
                zipEntry = zis.getNextEntry();
            }
            zis.closeEntry();
        }
        return extractedFiles;
    }

    private File newFile(File destinationDir, ZipEntry zipEntry) throws IOException {
        File destFile = new File(destinationDir, zipEntry.getName());
        String destDirPath = destinationDir.getCanonicalPath();
        String destFilePath = destFile.getCanonicalPath();

        if (!destFilePath.startsWith(destDirPath + File.separator)) {
            throw new IOException("Arxiv daxilində şübhəli fayl yolu təsbit edildi: " + zipEntry.getName());
        }
        return destFile;
    }

    private void clearDirectory(File directory) {
        File[] files = directory.listFiles();
        if (files != null) {
            for (File file : files) {
                if (file.isDirectory()) {
                    clearDirectory(file);
                }
                file.delete();
            }
        }
    }
}