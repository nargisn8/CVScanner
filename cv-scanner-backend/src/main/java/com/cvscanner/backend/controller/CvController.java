package com.cvscanner.backend.controller;

import com.cvscanner.backend.batch.service.ExportService;
import com.cvscanner.backend.model.Candidate;
import com.cvscanner.backend.repository.CandidateRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.InputStreamResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.batch.core.launch.JobLauncher;
import org.springframework.batch.core.Job;
import org.springframework.batch.core.JobParameters;
import org.springframework.batch.core.JobParametersBuilder;
import java.io.ByteArrayInputStream;
import java.util.List;
import java.util.stream.Collectors;
import java.io.File;
import java.io.FileOutputStream;

@RestController
@RequestMapping("/api/v1/cv")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class CvController {

    private final CandidateRepository candidateRepository;
    private final JobLauncher jobLauncher;
    private final Job importCvJob;
    private final ExportService exportService;

    @PostMapping(value = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasRole('ROLE_HR')")
    public ResponseEntity<String> uploadCvZip(
            @RequestParam("file") MultipartFile file,
            @RequestParam("email") String email
    ) {
        try {
            String uploadDir = "target/extracted_cvs";
            File dir = new File(uploadDir);

            if (!dir.exists()) {
                dir.mkdirs();
            } else {
                File[] oldFiles = dir.listFiles();
                if (oldFiles != null) {
                    for (File old : oldFiles) {
                        if (!old.isDirectory()) old.delete();
                    }
                }
            }

            try (java.util.zip.ZipInputStream zis = new java.util.zip.ZipInputStream(file.getInputStream())) {
                java.util.zip.ZipEntry entry;
                while ((entry = zis.getNextEntry()) != null) {
                    String entryName = entry.getName();
                    if (entry.isDirectory() || entryName.contains("__MACOSX") || entryName.contains("mvnw")) {
                        zis.closeEntry();
                        continue;
                    }

                    String fileName = new File(entryName).getName();
                    String lowerName = fileName.toLowerCase();

                    if (lowerName.endsWith(".pdf") || lowerName.endsWith(".docx") || lowerName.endsWith(".doc")) {
                        File destFile = new File(dir, fileName);
                        try (FileOutputStream fos = new FileOutputStream(destFile)) {
                            zis.transferTo(fos);
                        }
                    }
                    zis.closeEntry();
                }
            }

            JobParameters jobParameters = new JobParametersBuilder()
                    .addString("fileName", file.getOriginalFilename())
                    .addString("targetEmail", email) // Mail ünvanı bura bağlandı
                    .addLong("time", System.currentTimeMillis())
                    .toJobParameters();

            jobLauncher.run(importCvJob, jobParameters);

            return ResponseEntity.ok("Sənədlər uğurla emal edildi!");

        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body("Xəta baş verdi: " + e.getMessage());
        }
    }

    @GetMapping("/search")
    @PreAuthorize("hasRole('ROLE_HR')")
    public ResponseEntity<List<Candidate>> searchCandidates(
            @RequestParam(required = false) String skill,
            @RequestParam(required = false, defaultValue = "0") Integer minExperience,
            @RequestParam(required = false) String location
    ) {
        List<Candidate> allCandidates = candidateRepository.findAll();

        List<Candidate> filtered = allCandidates.stream()
                .filter(c -> {
                    if (minExperience == null || minExperience == 0) {
                        return true;
                    }
                    if (c.getYearsOfExperience() == null || c.getYearsOfExperience().equalsIgnoreCase("Yoxdur")) {
                        return false;
                    }
                    try {
                        int years = Integer.parseInt(c.getYearsOfExperience().replaceAll("[^0-9]", "").trim());
                        return years >= minExperience;
                    } catch (Exception e) {
                        return false;
                    }
                })
                .filter(c -> skill == null || c.getSkills() == null || c.getSkills().toLowerCase().contains(skill.toLowerCase()))
                .filter(c -> location == null || c.getLocation() == null || c.getLocation().toLowerCase().contains(location.toLowerCase()))
                .collect(Collectors.toList());

        return ResponseEntity.ok(filtered);
    }

    @GetMapping("/export")
    @PreAuthorize("hasRole('ROLE_HR')")
    public ResponseEntity<?> downloadCsv() {
        try {
            String filename = "candidates_report.csv";
            ByteArrayInputStream fileStream = exportService.exportCandidatesToCsv();

            if (fileStream == null) {
                return ResponseEntity.status(HttpStatus.NO_CONTENT).body("Hesabat datası boşdur.");
            }

            InputStreamResource fileResource = new InputStreamResource(fileStream);

            return ResponseEntity.ok()
                    .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=" + filename)
                    .contentType(MediaType.parseMediaType("text/csv; charset=UTF-8"))
                    .body(fileResource);
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body("Excel yaradılarkən daxili servis xətası: " + e.getMessage());
        }
    }
}