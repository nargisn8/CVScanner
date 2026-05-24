package com.cvscanner.backend.batch.pipeline;

import com.cvscanner.backend.model.Candidate;
import org.apache.tika.metadata.Metadata;
import org.apache.tika.parser.AutoDetectParser;
import org.apache.tika.sax.BodyContentHandler;
import org.springframework.batch.item.ItemProcessor;
import org.springframework.stereotype.Component;

import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Component
public class CvItemProcessor implements ItemProcessor<File, Candidate> {

    @Override
    public Candidate process(File file) throws Exception {
        BodyContentHandler handler = new BodyContentHandler(-1);
        Metadata metadata = new Metadata();
        AutoDetectParser parser = new AutoDetectParser();

        try (InputStream stream = new FileInputStream(file)) {
            parser.parse(stream, handler, metadata);
        }

        String cvText = handler.toString().replaceAll("\\s+", " ").trim();

        String fileName = file.getName()
                .replaceAll("(?i)\\.(pdf|docx|doc)", "")
                .replaceAll("(?i)[_-]cv", "")
                .replaceAll("(?i)cv", "")
                .replace("_", " ")
                .replace("-", " ")
                .trim();

        String fullName = "";
        if (!fileName.isEmpty()) {
            String[] words = fileName.split("\\s+");
            StringBuilder sb = new StringBuilder();
            for (String w : words) {
                if (w.length() > 0) {
                    sb.append(Character.toUpperCase(w.charAt(0))).append(w.substring(1).toLowerCase()).append(" ");
                }
            }
            fullName = sb.toString().trim();
        } else {
            fullName = "Namizəd";
        }

        String experienceDisplay = "Yoxdur";

        Pattern expPattern = Pattern.compile("(\\d+)\\s*(?:years?|il|təcrübə)", Pattern.CASE_INSENSITIVE);
        Matcher expMatcher = expPattern.matcher(cvText);

        if (expMatcher.find()) {
            int years = Integer.parseInt(expMatcher.group(1).trim());
            if (years > 0 && years < 30) {
                experienceDisplay = String.valueOf(years);
            }
        }

        StringBuilder skills = new StringBuilder();
        String[] techList = {"Java", "Spring", "C#", ".NET", "Python", "SQL", "PostgreSQL", "Docker", "JavaScript", "HTML", "CSS"};
        for (String tech : techList) {
            if (cvText.toLowerCase().contains(tech.toLowerCase())) {
                if (skills.length() > 0) skills.append(", ");
                skills.append(tech);
            }
        }

        String cvLower = cvText.toLowerCase();
        String location = "Qeyd olunmayıb";

        if (cvLower.contains("baku") || cvLower.contains("bakı")) {
            location = "Baku, Azerbaijan";
        } else if (cvLower.contains("sumqayit") || cvLower.contains("sumqayıt")) {
            location = "Sumqayit, Azerbaijan";
        } else if (cvLower.contains("ganja") || cvLower.contains("gəncə")) {
            location = "Ganja, Azerbaijan";
        } else if (cvLower.contains("remote") || cvLower.contains("uzaqdan")) {
            location = "Remote";
        }

        String jobType = "Full-time";

        if (cvLower.contains("intern") || cvLower.contains("staj") || cvLower.contains("təcrübəçi")) {
            jobType = "Internship";
        } else if (cvLower.contains("part time") || cvLower.contains("part-time") || cvLower.contains("yarım iş")) {
            jobType = "Part-time";
        } else if (cvLower.contains("remote") || cvLower.contains("uzaqdan")) {
            jobType = "Remote";
        } else if (cvLower.contains("freelance") || cvLower.contains("sərbəst")) {
            jobType = "Freelance";
        }

        Candidate candidate = new Candidate();
        candidate.setFullName(fullName);
        candidate.setYearsOfExperience(experienceDisplay);
        candidate.setSkills(skills.length() > 0 ? skills.toString() : "Məlumat tapılmadı");
        candidate.setLocation(location);
        candidate.setPreferredJobType(jobType);
        candidate.setFileName(file.getName());

        return candidate;
    }
}