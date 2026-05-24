package com.cvscanner.backend.batch.service;

import com.cvscanner.backend.model.Candidate;
import com.cvscanner.backend.repository.CandidateRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ExportService {

    private final CandidateRepository candidateRepository;

    public ByteArrayInputStream exportCandidatesToCsv() {
        List<Candidate> candidates = candidateRepository.findAll();

        ByteArrayOutputStream out = new ByteArrayOutputStream();

        try {
            out.write(0xEF);
            out.write(0xBB);
            out.write(0xBF);

            try (PrintWriter writer = new PrintWriter(out, false, StandardCharsets.UTF_8)) {
                writer.println("ID,Ad Soyad,İş Təcrübəsi (İl),Bacarıqlar,Məkan,İş Modeli,Fayl Adı");

                for (Candidate c : candidates) {
                    String fullName = c.getFullName() != null ? c.getFullName().replace("\"", "\"\"") : "";


                    String experience = c.getYearsOfExperience() != null ? c.getYearsOfExperience().replace("\"", "\"\"") : "Yoxdur";

                    String skills = c.getSkills() != null ? c.getSkills().replace("\"", "\"\"") : "";
                    String location = c.getLocation() != null ? c.getLocation().replace("\"", "\"\"") : "";
                    String jobType = c.getPreferredJobType() != null ? c.getPreferredJobType().replace("\"", "\"\"") : "";
                    String fileName = c.getFileName() != null ? c.getFileName().replace("\"", "\"\"") : "";

                    writer.println(String.format("%d,\"%s\",\"%s\",\"%s\",\"%s\",\"%s\",\"%s\"",
                            c.getId(),
                            fullName,
                            experience,
                            skills,
                            location,
                            jobType,
                            fileName
                    ));
                }
                writer.flush();
            }
        } catch (Exception e) {
            throw new RuntimeException("CSV yaradılarkən xəta baş verdi: " + e.getMessage(), e);
        }

        return new ByteArrayInputStream(out.toByteArray());
    }
}