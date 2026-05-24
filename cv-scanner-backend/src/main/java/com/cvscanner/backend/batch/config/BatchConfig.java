package com.cvscanner.backend.batch.config;

import com.cvscanner.backend.batch.pipeline.CvItemProcessor;
import com.cvscanner.backend.batch.pipeline.CvItemWriter;
import com.cvscanner.backend.model.Candidate;
import org.springframework.batch.core.Job;
import org.springframework.batch.core.JobExecution;
import org.springframework.batch.core.JobExecutionListener;
import org.springframework.batch.core.Step;
import org.springframework.batch.core.configuration.annotation.StepScope;
import org.springframework.batch.core.job.builder.JobBuilder;
import org.springframework.batch.core.repository.JobRepository;
import org.springframework.batch.core.step.builder.StepBuilder;
import org.springframework.batch.item.ItemReader;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.mail.javamail.JavaMailSender;
import java.io.File;
import java.util.ArrayList;
import java.util.List;

@Configuration
public class BatchConfig {

    private final JobRepository jobRepository;
    private final PlatformTransactionManager transactionManager;
    private final CvItemProcessor cvItemProcessor;
    private final CvItemWriter cvItemWriter;
    private final JavaMailSender mailSender;

    public BatchConfig(JobRepository jobRepository,
                       PlatformTransactionManager transactionManager,
                       CvItemProcessor cvItemProcessor,
                       CvItemWriter cvItemWriter,
                       JavaMailSender mailSender) {
        this.jobRepository = jobRepository;
        this.transactionManager = transactionManager;
        this.cvItemProcessor = cvItemProcessor;
        this.cvItemWriter = cvItemWriter;
        this.mailSender = mailSender;
    }

    @Bean
    @StepScope
    public ItemReader<File> defaultCvFileItemReader() {
        File dir = new File("target/extracted_cvs");
        List<File> fileList = new ArrayList<>();

        if (dir.exists() && dir.isDirectory()) {
            File[] files = dir.listFiles();
            if (files != null) {
                for (File f : files) {
                    String name = f.getName().toLowerCase();
                    if (name.endsWith(".pdf") || name.endsWith(".docx") || name.endsWith(".doc")) {
                        fileList.add(f);
                    }
                }
            }
        }

        System.out.println(">>> [BATCH READER] Qovluq skan olundu. Oxunacaq real CV sayı: " + fileList.size());
        return new com.cvscanner.backend.batch.pipeline.CvFileItemReader(fileList);
    }

    @Bean
    public JobExecutionListener cvJobExecutionListener() {
        return new JobExecutionListener() {
            @Override
            public void beforeJob(JobExecution jobExecution) {
                System.out.println(">>> [SPRING BATCH] CV Emalı Prosesi Başladı! Status: " + jobExecution.getStatus());
            }

            @Override
            public void afterJob(JobExecution jobExecution) {
                System.out.println("=================================================");
                System.out.println(">>> [SPRING BATCH] CV Emalı Prosesi Bitdi!");
                System.out.println(">>> Yekun Status: " + jobExecution.getStatus());
                System.out.println("=================================================");

                if (jobExecution.getStatus().isUnsuccessful()) {
                    System.out.println(">>> [XƏTA] Batch Job uğursuz oldu! Səbəblər: " + jobExecution.getAllFailureExceptions());
                }

                try {
                    String dynamicEmail = jobExecution.getJobParameters().getString("targetEmail");

                    if (dynamicEmail == null || dynamicEmail.trim().isEmpty()) {
                        System.out.println(">>> [BİLDİRİŞ] İnterfeysdən mail daxil edilmədiyi üçün hesabat ötürüldü.");
                        return;
                    }

                    SimpleMailMessage message = new SimpleMailMessage();
                    message.setFrom("cvscanner.system@gmail.com");
                    message.setTo(dynamicEmail);
                    message.setSubject("📋 CVScanner: Toplu CV Analizi Tamamlandı!");

                    String emailBody = String.format(
                            "Salam, Hörmətli HR Menecer / İstifadəçi,\n\n" +
                                    "Sistemə yüklədiyiniz toplu CV arxivi tamamilə avtomatik şəkildə emal olundu və yekunlaşdı.\n\n" +
                                    "📊 İŞİN STATİSTİKASI:\n" +
                                    "-----------------------------------\n" +
                                    "🔹 Yekun Status: %s\n" +
                                    "🔹 Başlama Tarixi: %s\n" +
                                    "🔹 Bitmə Tarixi: %s\n" +
                                    "-----------------------------------\n" +
                                    "Çıxarılan məlumatlar PostgreSQL bazasına strukturlaşdırılmış formada yazılmışdır. " +
                                    "Hesabatı təmiz Excel (CSV) formatında endirə bilərsiniz.\n\n" +
                                    "Hörmətlə,\nCVScanner Avtomatlaşdırılmış Sistem",
                            jobExecution.getStatus(),
                            jobExecution.getCreateTime(),
                            jobExecution.getEndTime()
                    );

                    message.setText(emailBody);
                    mailSender.send(message);
                    System.out.println(">>> [EMAIL SERVISİ] Hesabat məktubu uğurla " + dynamicEmail + " ünvanına göndərildi!");

                } catch (Exception e) {
                    System.err.println(">>> [EMAIL XƏTASI] Mail göndərilərkən xəta baş verdi: " + e.getMessage());
                }
            }
        };
    }

    @Bean
    public Job importCvJob(Step cvProcessStep, JobExecutionListener cvJobExecutionListener) {
        return new JobBuilder("importCvJob", jobRepository)
                .listener(cvJobExecutionListener)
                .start(cvProcessStep)
                .build();
    }

    @Bean
    public Step cvProcessStep(ItemReader<File> defaultCvFileItemReader) {
        return new StepBuilder("cvProcessStep", jobRepository)
                .<File, Candidate>chunk(10, transactionManager)
                .reader(defaultCvFileItemReader)
                .processor(cvItemProcessor)
                .writer(cvItemWriter)
                .faultTolerant()
                .skipLimit(50)
                .skip(Exception.class)
                .retryLimit(3)
                .retry(org.springframework.dao.DeadlockLoserDataAccessException.class)
                .retry(org.springframework.transaction.TransactionException.class)
                .listener(new org.springframework.batch.core.SkipListener<File, Candidate>() {
                    @Override
                    public void onSkipInRead(Throwable t) {
                        System.err.println(">>> [SKIP] Sənəd oxunarkən xəta: " + t.getMessage());
                    }

                    @Override
                    public void onSkipInProcess(File item, Throwable t) {
                        System.err.println(">>> [SKIP] Apache Tika parsing xətası! Fayl: " + item.getName() + " | Səbəb: " + t.getMessage());
                    }

                    @Override
                    public void onSkipInWrite(Candidate item, Throwable t) {
                        System.err.println(">>> [SKIP] PostgreSQL-ə yazılma xətası! Namizəd: " + item.getFullName() + " | Səbəb: " + t.getMessage());
                    }
                })
                .build();
    }
}