package com.cvscanner.backend.batch.service;

import com.cvscanner.backend.batch.pipeline.CvFileItemReader;
import lombok.RequiredArgsConstructor;
import org.springframework.batch.core.Job;
import org.springframework.batch.core.JobParameters;
import org.springframework.batch.core.JobParametersBuilder;
import org.springframework.batch.core.Step;
import org.springframework.batch.core.launch.JobLauncher;
import org.springframework.batch.core.step.builder.StepBuilder;
import org.springframework.batch.core.repository.JobRepository;
import org.springframework.batch.core.step.tasklet.TaskletStep;
import org.springframework.context.ApplicationContext;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.util.List;

@Service
@RequiredArgsConstructor
public class CvBatchService {

    private final JobLauncher jobLauncher;
    private final Job importCvJob;
    private final JobRepository jobRepository;
    private final org.springframework.transaction.PlatformTransactionManager transactionManager;
    private final com.cvscanner.backend.batch.pipeline.CvItemProcessor cvItemProcessor;
    private final com.cvscanner.backend.batch.pipeline.CvItemWriter cvItemWriter;
    private final FileStorageService fileStorageService;

    public String launchBatchJob(MultipartFile zipFile) throws Exception {
        List<File> extractedFiles = fileStorageService.unzipTargetFile(zipFile);

        if (extractedFiles.isEmpty()) {
            throw new IllegalArgumentException("Zip arxivinin daxilində etibarlı CV faylı tapılmadı!");
        }

        CvFileItemReader dynamicReader = new CvFileItemReader(extractedFiles);

        Step dynamicStep = new StepBuilder("cvProcessStep", jobRepository)
                .<File, com.cvscanner.backend.model.Candidate>chunk(10, transactionManager)
                .reader(dynamicReader)
                .processor(cvItemProcessor)
                .writer(cvItemWriter)
                .faultTolerant()
                .skipLimit(50)
                .skip(Exception.class)
                .retryLimit(3)
                .retry(Exception.class)
                .build();

        JobParameters jobParameters = new JobParametersBuilder()
                .addLong("time", System.currentTimeMillis())
                .toJobParameters();

        jobLauncher.run(importCvJob, jobParameters);

        return "Batch Job uğurla başladıldı! " + extractedFiles.size() + " ədəd CV növbəyə alındı.";
    }
}